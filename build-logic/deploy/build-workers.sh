#!/bin/sh
# Builds the worker images of the compose file from a trellis-ai checkout.
#
#   build-logic/deploy/build-workers.sh <trellis-ai directory> <tag> [platform, default linux/amd64]
set -eu

[ $# -ge 2 ] || { echo "usage: $0 <trellis-ai directory> <tag> [platform]" >&2; exit 2; }
AI=$1
TAG=$2
PLATFORM=${3:-linux/amd64}
DIR=$(cd "$(dirname "$0")" && pwd)

# Uninterpolated: a build machine has no settings.
config=$(cd "$DIR" && docker compose -f compose.prod.yml --profile '*' config --no-interpolate --format json)
# One line per image: package name, then its extras.
workers=$(printf '%s' "$config" | python3 -I -c '
import json, sys

images = {}
for name, service in json.load(sys.stdin)["services"].items():
    labels = service.get("labels") or {}
    if labels.get("trellis.part") != "ai":
        continue
    image = service["image"].split(":", 1)[0]
    images[image] = images.get(image) or labels.get("trellis.build.extras")
for image, extras in images.items():
    if not extras:
        sys.exit(f"{image}: no service with a trellis.build.extras label")
    print(image.split("/worker-", 1)[1], extras)
')

printf '%s\n' "$workers" | while read -r worker extras; do
  docker build --platform "$PLATFORM" \
    --build-arg WORKER_PACKAGE="trellis-$worker" --build-arg WORKER_NAME="$worker" \
    --build-arg WORKER_EXTRAS="$extras" --build-arg VERSION="$TAG" \
    -t "trellis/worker-$worker:$TAG" "$AI" </dev/null
done
