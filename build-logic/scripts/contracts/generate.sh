#!/bin/sh
# Regenerates the published contract packages from contracts/ (decision T22).
#
#   build-logic/scripts/contracts/generate.sh                      regenerate both halves in place
#   build-logic/scripts/contracts/generate.sh --check              fail with a diff when the output is stale
#   build-logic/scripts/contracts/generate.sh --python             only the PyPI package (needs uv)
#   build-logic/scripts/contracts/generate.sh --typescript         only the npm package (needs node + pnpm)
#
# Python half: contracts/packages/python/src/trellis_contracts/{events,api}/ and the packaged copy of
#   contracts/{events,examples,testdata} in contracts/packages/python/src/trellis_contracts/contracts/
# TypeScript half: contracts/packages/npm/src/ and the compiled, committed dist/
#
# Generator versions are pinned here (Python) and in contracts/codegen/typescript/package.json +
# pnpm-lock.yaml (TypeScript), so the same input always produces the same output. The CI jobs in
# .github/workflows/ci.yml run exactly this script; split flags also support single-toolchain checks.
set -eu

ROOT=$(cd "$(dirname "$0")/../../.." && pwd)
MODE=""
WANT_PYTHON=""
WANT_TYPESCRIPT=""
for arg in "$@"; do
  case "$arg" in
    --check) MODE="--check" ;;
    --python) WANT_PYTHON=yes ;;
    --typescript) WANT_TYPESCRIPT=yes ;;
    *) echo "usage: build-logic/scripts/contracts/generate.sh [--check] [--python] [--typescript]" >&2; exit 2 ;;
  esac
done
if [ -z "$WANT_PYTHON$WANT_TYPESCRIPT" ]; then
  WANT_PYTHON=yes
  WANT_TYPESCRIPT=yes
fi

# Pinned exactly: the generated models (and the drift check) depend on this output.
DATAMODEL_CODE_GENERATOR=0.96.0
RUFF=0.14.5
# Type-checks the published package: drift checks alone pass code that only fails when called.
MYPY=2.5.0
PYDANTIC=2.14.4
# A real venv, not `uv run --with`: the generators shell out to `python -m ruff`, which needs the
# ruff binary next to the interpreter. Build output, so it is gitignored and cheap to throw away.
VENV="${TRELLIS_CONTRACTS_VENV:-$ROOT/build/contracts-venv}"

if [ -n "$WANT_PYTHON" ]; then
  echo "== python contracts"
  uv venv --quiet --allow-existing --python 3.12 "$VENV"
  VIRTUAL_ENV="$VENV" uv pip install --quiet \
    "datamodel-code-generator==$DATAMODEL_CODE_GENERATOR" "ruff==$RUFF" \
    "mypy==$MYPY" "pydantic[email]==$PYDANTIC"
  "$VENV/bin/python" -m unittest discover -s "$ROOT/contracts/codegen/python" -p 'test_*.py'
  # Fresh output says nothing about old clients: compare the contract with what main publishes.
  if [ -n "$MODE" ]; then
    "$VENV/bin/python" "$ROOT/contracts/codegen/python/check_breaking.py"
  fi
  "$VENV/bin/python" "$ROOT/contracts/codegen/python/generate.py" $MODE
  "$VENV/bin/python" "$ROOT/contracts/codegen/python/generate_sdk.py" $MODE
  "$VENV/bin/python" "$ROOT/contracts/codegen/python/generate_resources.py" $MODE
  (cd "$ROOT/contracts/packages/python/src" &&
    "$VENV/bin/python" -m mypy --strict --config-file= --cache-dir "$VENV/mypy-cache" -p trellis_contracts)
fi

if [ -n "$WANT_TYPESCRIPT" ]; then
  echo "== typescript contracts"
  cd "$ROOT/contracts/codegen/typescript"
  export COREPACK_ENABLE_DOWNLOAD_PROMPT=0
  corepack enable >/dev/null 2>&1 || true
  pnpm install --frozen-lockfile --prefer-offline
  node generate.mjs $MODE

  # The package exports dist/, so consumers read what was compiled, not src/.
  cd "$ROOT/contracts/packages/npm"
  pnpm install --frozen-lockfile --prefer-offline
  if [ -z "$MODE" ]; then
    pnpm build
  else
    # A sibling of dist/, so the relative paths inside the source maps come out the same.
    SCRATCH=.dist-check
    trap 'rm -rf "$ROOT/contracts/packages/npm/.dist-check"' EXIT
    rm -rf "$SCRATCH"
    pnpm exec tsc -p tsconfig.json --outDir "$SCRATCH"
    diff -ru dist "$SCRATCH" || {
      echo "compiled TypeScript contracts are stale: run build-logic/scripts/contracts/generate.sh" >&2
      exit 1
    }
    echo "compiled TypeScript contracts are up to date"
  fi
fi
