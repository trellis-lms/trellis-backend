#!/bin/sh
# deploy-web.sh [ref]   (build arguments: ~/trellis-deploy/.env)
. "$(dirname "$0")/lib.sh"
lock
SHA=$(resolve trellis-web "${DEPLOY_REF:-${1:-main}}" 8)
IMAGE=trellis/web:$SHA$SUFFIX
check_sizes
ENVSUM=$(sha256sum "$BASE/.env" | cut -c1-16)
label=$(docker image inspect -f '{{index .Config.Labels "trellis.buildenv"}}' "$IMAGE" 2>/dev/null || true)
# Reuse, unless this tool built it with other build arguments.
if have_image "$IMAGE" && { [ -n "${TRELLIS_PREBUILT:-}" ] || [ -z "$label" ] || [ "$label" = "$ENVSUM" ]; }; then
  say "Image $IMAGE đã có trên server, dùng lại"
else
  no_build "$SHA"
  workdir
  export_commit trellis-web "$SHA"
  use_builder
  set -a
  . "$BASE/.env"
  set +a
  say "Build image $IMAGE (tối đa 8 CPU)"
  cached_build web --platform linux/amd64 --load -t "$IMAGE" --label "trellis.buildenv=$ENVSUM" \
    --build-arg TRELLIS_RELEASE_BUILD --build-arg TRELLIS_LIVE_ORIGINS --build-arg TRELLIS_MEDIA_ORIGINS \
    --build-arg TRELLIS_PUBLIC_ORIGIN --build-arg NEXT_PUBLIC_OPERATOR_NAME --build-arg NEXT_PUBLIC_CONTACT_EMAIL \
    "$WORK/trellis-web"
  release_builder
fi
[ -z "${NO_DEPLOY:-}" ] || exit 0 # rollback.sh only wanted the image
[ -z "${BUILD_ONLY:-}" ] || { say "BUILD_ONLY: $IMAGE, không deploy"; exit 0; }
protected switch_web "$SHA"
