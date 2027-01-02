#!/bin/sh
# Builds the worker images of the compose file from a trellis-ai checkout.
#
#   build-logic/deploy/build-workers.sh <trellis-ai directory> <tag> [platform, default linux/amd64]
#
# With TRELLIS_IMAGE_REGISTRY (GitHub Actions) the images are pushed to <registry>/trellis-worker-<name>
# instead of loaded here; TRELLIS_IMAGE_VERSION then names the version label when it is not the tag.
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

# $1 worker name, then the docker build arguments.
build() {
  name=$1
  shift
  if [ -z "${TRELLIS_IMAGE_REGISTRY:-}" ]; then
    docker build -t "trellis/worker-$name:$TAG" "$@"
  else
    docker buildx build --push --provenance=false \
      --cache-from "type=gha,scope=worker-$name" --cache-to "type=gha,mode=max,scope=worker-$name" \
      -t "$TRELLIS_IMAGE_REGISTRY/trellis-worker-$name:$TAG" "$@"
  fi
}

printf '%s\n' "$workers" | while read -r worker extras; do
  build "$worker" --platform "$PLATFORM" \
    --build-arg WORKER_PACKAGE="trellis-$worker" --build-arg WORKER_NAME="$worker" \
    --build-arg WORKER_EXTRAS="$extras" --build-arg VERSION="${TRELLIS_IMAGE_VERSION:-$TAG}" \
    "$AI" </dev/null
done
