#!/bin/sh
# rollback.sh <backend|ai|web> [tag]   (no tag: the one that ran before the last switch)
. "$(dirname "$0")/lib.sh"
part=${1:?backend|ai|web}
case $part in backend | ai | web) ;; *) die "phần không hợp lệ: $part" ;; esac
lock
tag=${DEPLOY_REF:-${2:-$(cat "$BASE/state/$part.prev" 2>/dev/null || true)}}
[ -n "$tag" ] || die "chưa ghi bản trước của $part: nhập tag vào ô (xem 'docker images' trong README)"
case $tag in *[!A-Za-z0-9._-]*) die "tag không hợp lệ: $tag" ;; esac
# Only the running version keeps its images, so an older one is normally built again first.
if ! have_images "$part" "$tag"; then
  say "Image của $part $tag không còn trên server: build lại (vài phút)"
  TRELLIS_LOCKED=1 NO_DEPLOY=1 BUILD_ONLY='' DEPLOY_REF=$tag bash "$BASE/scripts/deploy-$part.sh"
  have_images "$part" "$tag" || die "build xong vẫn thiếu image của $part $tag (tag phải là mã commit)"
fi
protected switch_back "$part" "$tag"
