"""The rules of check_breaking.py, on documents small enough to read."""

from __future__ import annotations

import copy
import unittest
from typing import Any

from check_breaking import compare_event, compare_openapi

SEND = "#/components/schemas/Send"
VIEW = "#/components/schemas/View"
BODY = {"application/json": {"schema": {"$ref": SEND}}}


def document() -> dict[str, Any]:
    return {
        "paths": {
            "/things/{id}": {
                "post": {
                    "parameters": [{"in": "query", "name": "q", "schema": {"type": "string"}}],
                    "requestBody": {"content": BODY, "required": True},
                    "responses": {
                        "200": {"content": {"application/json": {"schema": {"$ref": VIEW}}}}
                    },
                }
            }
        },
        "components": {
            "schemas": {
                "Send": {
                    "type": "object",
                    "properties": {"name": {"type": "string", "maxLength": 20}},
                    "required": ["name"],
                },
                "View": {
                    "type": "object",
                    "properties": {"state": {"type": "string", "enum": ["OPEN", "SHUT"]}},
                    "required": ["state"],
                },
                "Codes": {"type": "string", "enum": ["A", "B"]},
            }
        },
    }


class CheckBreakingTest(unittest.TestCase):
    def changed(self, change: Any) -> list[str]:
        new = copy.deepcopy(document())
        change(new, new["components"]["schemas"])
        return compare_openapi(document(), new)

    def test_additions_are_compatible(self) -> None:
        def add(new: Any, schemas: Any) -> None:
            schemas["Send"]["properties"]["note"] = {"type": "string"}
            schemas["View"]["properties"]["note"] = {"type": "string"}
            schemas["View"]["required"].append("note")
            schemas["View"]["properties"]["state"]["enum"].append("GONE")
            schemas["Codes"]["enum"].append("C")
            new["paths"]["/more"] = {"get": {"responses": {}}}

        self.assertEqual([], self.changed(add))

    def test_renaming_a_path_parameter_is_compatible(self) -> None:
        def rename(new: Any, _: Any) -> None:
            new["paths"]["/things/{thingId}"] = new["paths"].pop("/things/{id}")

        self.assertEqual([], self.changed(rename))

    def test_removals_and_tighter_requests_break(self) -> None:
        cases = {
            "operation removed": lambda new, s: new["paths"].clear(),
            "field state removed": lambda new, s: s["View"]["properties"].pop("state"),
            "no longer always present": lambda new, s: s["View"].pop("required"),
            "enum value SHUT": lambda new, s: s["View"]["properties"]["state"]["enum"].pop(),
            "enum value B": lambda new, s: s["Codes"]["enum"].pop(),
            "Codes: schema removed": lambda new, s: s.pop("Codes"),
            "field note is now required": lambda new, s: s["Send"]["required"].append("note"),
            "maxLength lowered": lambda new, s: s["Send"]["properties"]["name"].update(maxLength=5),
            "type changed": lambda new, s: s["Send"]["properties"]["name"].update(type="integer"),
            "parameter q removed": lambda new, s: new["paths"]["/things/{id}"]["post"].pop(
                "parameters"
            ),
        }
        for expected, change in cases.items():
            with self.subTest(expected):
                self.assertIn(expected, "\n".join(self.changed(change)))

    def test_events_are_checked_for_reader_and_writer(self) -> None:
        old = {"properties": {"a": {"type": "string"}}, "required": ["a"]}
        new = {"properties": {"a": {"type": "string"}, "b": {}}, "required": ["b"]}
        self.assertEqual(
            ["e: field b is now required", "e: field a is no longer always present"],
            compare_event(old, new, "e"),
        )


if __name__ == "__main__":
    unittest.main()
