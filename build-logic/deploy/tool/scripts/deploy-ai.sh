#!/bin/sh
# deploy-ai.sh [ref of trellis-ai]
. "$(dirname "$0")/lib.sh"
lock
SHA=$(resolve trellis-ai "${DEPLOY_REF:-${1:-main}}" 7)
check_sizes
if have_images ai "$SHA$SUFFIX"; then
  say "Image worker $SHA$SUFFIX đã có trên server, dùng lại"
else
  no_build "$SHA"
  workdir
  export_commit trellis-ai "$SHA"
  BACKEND=$(version TRELLIS_VERSION)
  has_layout "$BACKEND" || die "backend đang chạy ($BACKEND) chưa có stack kiểu mới: triển khai backend trước"
  mkdir -p "$WORK/stack"
  git -C "$REPOS/trellis-backend" archive "$BACKEND:$STACK_PATH" | tar -x -C "$WORK/stack"
  use_builder
  say "Build image worker $SHA$SUFFIX (tối đa 8 CPU)"
  # scripts/bin/docker gives each "docker build" call the per-image cache.
  # REAL_PATH is meant to be the PATH before the prefix.
  # shellcheck disable=SC2097,SC2098
  REAL_PATH=$PATH TRELLIS_LIB=$BASE/scripts/lib.sh PATH=$BASE/scripts/bin:$PATH \
    nice -n 10 sh "$WORK/stack/build-workers.sh" "$WORK/trellis-ai" "$SHA$SUFFIX"
  release_builder
fi
[ -z "${NO_DEPLOY:-}" ] || exit 0 # rollback.sh only wanted the image
[ -z "${BUILD_ONLY:-}" ] || { say "BUILD_ONLY: worker $SHA$SUFFIX, không deploy"; exit 0; }
protected switch_ai "$SHA"
