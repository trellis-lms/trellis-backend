"""Fails when contracts/ breaks a client of an earlier commit and docs/how/breaking-changes.md says nothing.

    python contracts/codegen/python/check_breaking.py [--base <commit>]

The base is --base, else TRELLIS_CONTRACTS_BASE, else where this branch left origin/main: the check
runs before a merge, so what main publishes is what deployed clients were built against.

Standard library only. It compares the wire, not names: a renamed component schema is no finding.
"""

from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
from collections.abc import Iterator
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[3]
OPENAPI = "contracts/openapi/openapi.json"
EVENTS = "contracts/events"
NOTES = "docs/how/breaking-changes.md"
BASE_ENV = "TRELLIS_CONTRACTS_BASE"
MAIN = "origin/main"

# Who writes the value: REQUEST is the client, RESPONSE the server, BOTH for events and messages
# that travel either way.
REQUEST, RESPONSE, BOTH = "request", "response", "both"
METHODS = ("get", "put", "post", "delete", "patch", "head", "options")
UPPER_LIMITS = ("maxLength", "maximum", "maxItems")
LOWER_LIMITS = ("minLength", "minimum", "minItems")

Json = dict[str, Any]


class Comparison:
    def __init__(self, old: Json, new: Json) -> None:
        self.old, self.new = old, new
        self.found: list[str] = []
        self.seen: set[tuple[str, str, str]] = set()
        self.reached: set[str] = set()

    def report(self, where: str, what: str) -> None:
        self.found.append(f"{where}: {what}")

    def schema(self, old: Json, new: Json, where: str, direction: str) -> None:
        old_ref, new_ref = old.get("$ref"), new.get("$ref")
        if old_ref or new_ref:
            key = (old_ref or where, new_ref or where, direction)
            if key in self.seen:
                return
            self.seen.add(key)
            if old_ref:
                self.reached.add(old_ref)
                old = resolve(self.old, old_ref)
                where = old_ref.rsplit("/", 1)[-1]
            if new_ref:
                new = resolve(self.new, new_ref)

        for keyword in ("type", "format"):
            if keyword in old and old[keyword] != new.get(keyword):
                self.report(where, f"{keyword} changed from {old[keyword]} to {new.get(keyword)}")
        self.values(old, new, where, direction)
        if direction != RESPONSE:
            self.limits(old, new, where)
        self.properties(old, new, where, direction)
        for keyword in ("items", "additionalProperties"):
            if isinstance(old.get(keyword), dict):
                if isinstance(new.get(keyword), dict):
                    self.schema(old[keyword], new[keyword], f"{where}[]", direction)
                else:
                    self.report(where, f"{keyword} is no longer described")
        self.variants(old, new, where, direction)

    def values(self, old: Json, new: Json, where: str, direction: str) -> None:
        if "enum" in old:
            for value in old["enum"]:
                if value not in new.get("enum", []):
                    self.report(where, f"enum value {value} removed")
        elif "enum" in new and direction != RESPONSE:
            self.report(where, "now limited to an enum")
        if "const" in old and old["const"] != new.get("const"):
            self.report(where, f"constant {old['const']} changed")

    def limits(self, old: Json, new: Json, where: str) -> None:
        for keyword in UPPER_LIMITS:
            if keyword in new and new[keyword] < old.get(keyword, float("inf")):
                self.report(where, f"{keyword} lowered to {new[keyword]}")
        for keyword in LOWER_LIMITS:
            if keyword in new and new[keyword] > old.get(keyword, 0):
                self.report(where, f"{keyword} raised to {new[keyword]}")
        if "pattern" in new and new["pattern"] != old.get("pattern"):
            self.report(where, "pattern added or changed")

    def properties(self, old: Json, new: Json, where: str, direction: str) -> None:
        old_properties, new_properties = old.get("properties", {}), new.get("properties", {})
        old_required, new_required = set(old.get("required", [])), set(new.get("required", []))
        for name, schema in old_properties.items():
            if name in new_properties:
                self.schema(schema, new_properties[name], f"{where}.{name}", direction)
            else:
                self.report(where, f"field {name} removed")
        if direction != RESPONSE:
            for name in sorted(new_required - old_required):
                self.report(where, f"field {name} is now required")
        if direction != REQUEST:
            for name in sorted((old_required - new_required) & set(new_properties)):
                self.report(where, f"field {name} is no longer always present")

    def variants(self, old: Json, new: Json, where: str, direction: str) -> None:
        for keyword in ("allOf", "anyOf", "oneOf"):
            before, after = old.get(keyword, []), new.get(keyword, [])
            after_by_key = {variant_key(variant): variant for variant in after}
            for variant in before:
                match = after_by_key.get(variant_key(variant))
                if match is None:
                    self.report(where, f"{keyword} variant {variant_key(variant)} removed")
                else:
                    self.schema(variant, match, where, direction)


def resolve(document: Json, ref: str) -> Json:
    node: Any = document
    for part in ref.removeprefix("#/").split("/"):
        node = node[part]
    return node


def variant_key(schema: Json) -> str:
    return schema.get("$ref") or str(schema.get("type"))


def operations(document: Json) -> Iterator[tuple[str, str, Json]]:
    """Keyed without path parameter names: renaming one changes nothing on the wire."""
    for path, item in document.get("paths", {}).items():
        shape = "/".join("{}" if part.startswith("{") else part for part in path.split("/"))
        for method in METHODS:
            if method in item:
                yield f"{method.upper()} {shape}", path, item[method]


def content_schemas(node: Json) -> dict[str, Json]:
    return {media: body.get("schema", {}) for media, body in node.get("content", {}).items()}


def compare_openapi(old: Json, new: Json) -> list[str]:
    comparison = Comparison(old, new)
    current = {key: operation for key, _, operation in operations(new)}
    for key, path, before in operations(old):
        after = current.get(key)
        where = f"{key.split()[0]} {path}"
        if after is None:
            comparison.report(where, "operation removed")
            continue
        compare_parameters(comparison, before, after, where)
        compare_body(comparison, before.get("requestBody"), after.get("requestBody"), where)
        compare_responses(comparison, before, after, where)

    # Schemas no operation refers to (WebSocket messages, published names) are part of the contract.
    for name, schema in old.get("components", {}).get("schemas", {}).items():
        ref = f"#/components/schemas/{name}"
        if ref in comparison.reached:
            continue
        if name not in new.get("components", {}).get("schemas", {}):
            comparison.report(name, "schema removed")
        else:
            comparison.schema({"$ref": ref}, {"$ref": ref}, name, BOTH)
    return comparison.found


def compare_parameters(comparison: Comparison, before: Json, after: Json, where: str) -> None:
    def named(operation: Json) -> dict[tuple[str, str], Json]:
        # Path parameters are positional: the shape of the path already covers them.
        return {
            (p["in"], p["name"].lower() if p["in"] == "header" else p["name"]): p
            for p in operation.get("parameters", [])
            if p["in"] != "path"
        }

    old, new = named(before), named(after)
    for key, parameter in old.items():
        if key not in new:
            comparison.report(where, f"{key[0]} parameter {key[1]} removed")
        else:
            comparison.schema(
                parameter.get("schema", {}), new[key].get("schema", {}), f"{where} {key[1]}", REQUEST
            )
    for key, parameter in new.items():
        if parameter.get("required") and not old.get(key, {}).get("required"):
            comparison.report(where, f"{key[0]} parameter {key[1]} is now required")


def compare_body(comparison: Comparison, before: Json | None, after: Json | None, where: str) -> None:
    if after and after.get("required") and not (before and before.get("required")):
        comparison.report(where, "a request body is now required")
    if not before:
        return
    if not after:
        comparison.report(where, "request body removed")
        return
    new = content_schemas(after)
    for media, schema in content_schemas(before).items():
        if media not in new:
            comparison.report(where, f"request no longer takes {media}")
        else:
            comparison.schema(schema, new[media], f"{where} request", REQUEST)


def compare_responses(comparison: Comparison, before: Json, after: Json, where: str) -> None:
    for status, response in before.get("responses", {}).items():
        match = after.get("responses", {}).get(status)
        if match is None:
            comparison.report(where, f"response {status} removed")
            continue
        new = content_schemas(match)
        for media, schema in content_schemas(response).items():
            if media not in new:
                comparison.report(where, f"response {status} no longer sends {media}")
            else:
                comparison.schema(schema, new[media], f"{where} {status}", RESPONSE)


def compare_event(old: Json, new: Json, name: str) -> list[str]:
    comparison = Comparison(old, new)
    comparison.schema(old, new, name, BOTH)
    return comparison.found


def git(*arguments: str) -> str:
    return subprocess.run(
        ("git", *arguments), cwd=ROOT, check=True, capture_output=True, text=True
    ).stdout


def base_commit(requested: str | None) -> str:
    requested = requested or os.environ.get(BASE_ENV)
    try:
        if requested:
            # A first push of a branch reports all zeros as the previous commit.
            requested = "HEAD^" if set(requested) == {"0"} else requested
            return git("rev-parse", "--verify", f"{requested}^{{commit}}").strip()
        return git("merge-base", MAIN, "HEAD").strip()
    except subprocess.CalledProcessError as failure:
        raise SystemExit(
            f"cannot find the commit to compare contracts with ({failure.stderr.strip()}):"
            f" fetch {MAIN} or set {BASE_ENV}"
        ) from failure


def breaking_changes(base: str) -> list[str]:
    found: list[str] = []
    before = json.loads(git("show", f"{base}:{OPENAPI}"))
    found += compare_openapi(before, json.loads((ROOT / OPENAPI).read_text(encoding="utf-8")))
    for path in git("ls-tree", "-r", "--name-only", base, "--", EVENTS).splitlines():
        if not path.endswith(".schema.json"):
            continue
        name = path.removeprefix(f"{EVENTS}/")
        if not (ROOT / path).is_file():
            found.append(f"{name}: event schema removed")
            continue
        found += compare_event(
            json.loads(git("show", f"{base}:{path}")),
            json.loads((ROOT / path).read_text(encoding="utf-8")),
            name,
        )
    return found


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--base")
    base = base_commit(parser.parse_args().base)
    found = breaking_changes(base)
    if not found:
        print(f"contracts are compatible with {base[:8]}")
        return 0
    print(f"breaking contract changes since {base[:8]}:", file=sys.stderr)
    for line in found:
        print(f"  - {line}", file=sys.stderr)
    if git("diff", base, "--", NOTES).strip():
        print(f"accepted: {NOTES} has an entry for this change", file=sys.stderr)
        return 0
    print(f"make the change compatible, or say what breaks in {NOTES}", file=sys.stderr)
    return 1


if __name__ == "__main__":
    sys.exit(main())
