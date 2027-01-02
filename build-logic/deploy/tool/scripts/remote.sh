#!/usr/bin/env bash
# Forced command of the GitHub deploy key (delivery.md, "Deploy from GitHub"); also runs by hand:
#   remote.sh deploy <backend|web|ai> <40-hex commit>
#   remote.sh status

request=$*
[ $# -gt 0 ] || request=${SSH_ORIGINAL_COMMAND:-}
# The hex digits are spelled out: a range such as a-f depends on the locale.
pattern='^deploy (backend|web|ai) ([0123456789abcdef]{40})$'
if [ "$request" = status ]; then exec bash "$(dirname "$0")/status.sh"; fi
if ! [[ $request =~ $pattern ]]; then
  echo "only: deploy <backend|web|ai> <40-hex commit> | status" >&2
  exit 2
fi
part=${BASH_REMATCH[1]}
sha=${BASH_REMATCH[2]}

unset BUILD_ONLY NO_DEPLOY DEPLOY_REF
. "$(dirname "$0")/lib.sh"
REGISTRY=ghcr.io/trellis-lms

# $1 local image, $2 the one GitHub published.
fetch_image() {
  # Web build arguments can change for one commit, so there GitHub's image replaces the local one.
  if [ "$part" != web ] && have_image "$1"; then say "Image $1 đã có trên server"; return 0; fi
  say "Tải $2"
  if docker pull -q "$2" >/dev/null; then
    docker tag "$2" "$1"
    docker rmi "$2" >/dev/null || true
  elif have_image "$1"; then
    echo "warn: không tải được, dùng $1 đang có"
  else
    die "không tải được $2"
  fi
}

lock
# The tags have the same length as the ones the deploy scripts give.
case $part in
  backend | web) tag=$(resolve "trellis-$part" "$sha" 8) ;;
  ai) tag=$(resolve trellis-ai "$sha" 7) ;;
esac
case $part in
  backend) names="trellis/backend trellis/backup" ;;
  web) names=trellis/web ;;
  ai) names=$(images ai "$tag" | sed 's/:[^:]*$//') ;;
esac
[ -n "$names" ] || die "stack đang chạy không có image nào của $part"
for name in $names; do
  fetch_image "$name:$tag" "$REGISTRY/trellis-${name#trellis/}:$sha"
done
TRELLIS_LOCKED=1 TRELLIS_PREBUILT=1 DEPLOY_REF=$sha exec bash "$BASE/scripts/deploy-$part.sh"
