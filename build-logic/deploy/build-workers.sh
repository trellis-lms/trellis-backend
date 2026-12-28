#!/bin/sh
# Builds the worker images compose.prod.yml runs, from a trellis-ai checkout. Run on the build
# machine, then `docker save` them to the server like the backend image.
#
#   build-logic/deploy/build-workers.sh <trellis-ai directory> <tag> [platform, default linux/amd64]
set -eu

[ $# -ge 2 ] || { echo "usage: $0 <trellis-ai directory> <tag> [platform]" >&2; exit 2; }
AI=$1
TAG=$2
PLATFORM=${3:-linux/amd64}

build() {
  # $1 worker package, $2 extras
  docker build --platform "$PLATFORM" \
    --build-arg WORKER_PACKAGE="trellis-$1" --build-arg WORKER_NAME="$1" \
    --build-arg WORKER_EXTRAS="$2" --build-arg VERSION="$TAG" \
    -t "trellis/worker-$1:$TAG" "$AI"
}

build video-transcript "kafka punctuation" # also runs video-translation
build transcript-readings "kafka"
build video-public-sort "kafka model"
build word-topics "kafka model"
