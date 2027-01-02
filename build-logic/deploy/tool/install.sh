#!/bin/sh
# Installs the tool and the stack files of one commit; deploys no version (delivery.md, "Deploy tool").
# install.sh [--dry-run] [--ui-src <dir>] [commit, default this checkout's]
set -eu

CLONE_BASE=https://github.com/trellis-lms
PART_REPOS="trellis-backend trellis-ai trellis-web"
VERSION_KEYS="TRELLIS_VERSION TRELLIS_AI_VERSION TRELLIS_WEB_VERSION"
PORT=9810
SITE=/etc/nginx/sites-available/trellis-deploy.conf

HERE=$(cd "$(dirname "$0")" && pwd)
DRY=
UI_SRC=
REF=
while [ $# -gt 0 ]; do
  case $1 in
    --dry-run) DRY=1 ;;
    --ui-src) UI_SRC=${2:?--ui-src needs a directory}; shift ;;
    -*) echo "unknown option $1" >&2; exit 2 ;;
    *) REF=$1 ;;
  esac
  shift
done
[ -n "$REF" ] || REF=$(git -C "$HERE" rev-parse HEAD 2>/dev/null) ||
  { echo "not in a git checkout: name the commit" >&2; exit 2; }

. "$HERE/scripts/lib.sh"

would() { echo "would $*"; }
plan() {
  (cd "$1" && find . -type f | sort) | while read -r f; do
    f=${f#./}
    if [ ! -f "$2/$f" ]; then would "add    $2/$f"; elif ! cmp -s "$1/$f" "$2/$f"; then would "change $2/$f"; fi
  done
}
# One-time; build.env is left for a person to delete.
merge_build_env() {
  [ -f "$BASE/build.env" ] && ! grep -q '^TRELLIS_PUBLIC_ORIGIN=' "$BASE/.env" 2>/dev/null || return 0
  if [ -n "$DRY" ]; then would "append $BASE/build.env to $BASE/.env"; return 0; fi
  { echo; cat "$BASE/build.env"; } >>"$BASE/.env"
}
env_value() { sed -n "s/^$1=//p" "$BASE/.env" 2>/dev/null | tail -1; }

move_versions() {
  [ ! -f "$STACK/versions.env" ] && [ -f "$STACK/.env" ] || return 0
  if [ -n "$DRY" ]; then would "move $VERSION_KEYS from $STACK/.env to $STACK/versions.env"; return 0; fi
  pattern="^($(echo "$VERSION_KEYS" | tr ' ' '|'))="
  (
    umask 077
    cp "$STACK/.env" "$BASE/state/env.before-versions"
    for k in $VERSION_KEYS; do grep "^$k=" "$STACK/.env" | tail -1 || true; done >"$STACK/versions.env.tmp"
    grep -v -E "$pattern" "$STACK/.env" >"$STACK/.env.tmp"
  )
  mv "$STACK/versions.env.tmp" "$STACK/versions.env"
  mv "$STACK/.env.tmp" "$STACK/.env"
}

prepare() {
  mkdir -p "$BASE/data/server-keys" "$BASE/pgdata" "$BASE/repos" "$BASE/state" "$BASE/work" "$BASE/cache"
  chmod 700 "$BASE"
  [ -f "$BASE/.env" ] || (umask 077; echo "PGPASSWORD=$(openssl rand -hex 24)" >"$BASE/.env")
  key=$BASE/data/server-keys/srv-trellis-vps.key
  [ -f "$key" ] || ssh-keygen -q -t ed25519 -N '' -C trellis-deploy-tool -f "$key"
  grep -qF "$(cut -d' ' -f2 "$key.pub")" "$HOME/.ssh/authorized_keys" 2>/dev/null ||
    echo "from=\"127.0.0.1,::1\" $(cat "$key.pub")" >>"$HOME/.ssh/authorized_keys"
  for r in $PART_REPOS; do
    [ -d "$REPOS/$r/.git" ] || git clone -q "$CLONE_BASE/$r.git" "$REPOS/$r"
  done
}

# The PIN never reaches the server, only its hash.
admin() {
  [ ! -f "$BASE/data/users.json" ] && [ ! -f "$BASE/data/users.json.migrated" ] || return 0
  : "${TRELLIS_DEPLOY_ADMIN_PIN_HASH:?first install: set TRELLIS_DEPLOY_ADMIN_PIN_HASH (delivery.md)}"
  (umask 077; printf '[{"name":"admin","role":"ADMIN","pinHash":"%s"}]\n' "$TRELLIS_DEPLOY_ADMIN_PIN_HASH" >"$BASE/data/users.json")
}

tool_answers() {
  for _ in $(seq 1 30); do
    [ "$(curl -s -m 3 -o /dev/null -w '%{http_code}' "http://127.0.0.1:$PORT/")" = 200 ] && return 0
    sleep 2
  done
  docker logs --tail 30 trellis-deploy
  return 1
}
tool_compose() { (cd "$BASE" && docker compose --progress plain "$@"); }
start_tool() {
  if [ -n "$UI_SRC" ]; then
    use_builder
    cached_build tool --load -t trellis-deploy:latest --label com.docker.compose.project=trellis-deploy "$UI_SRC"
    release_builder
  fi
  have_image trellis-deploy:latest || die "chưa có image của tool: chạy với --ui-src"
  tool_compose up -d --no-build
  tool_answers
  docker exec -i trellis-deploy-db psql -q -v ON_ERROR_STOP=1 -U buildtool -d buildtool \
    -v user="$(id -un)" -v home="$HOME" <"$BASE/register.sql"
  # Rows are cached in memory.
  docker restart trellis-deploy >/dev/null
  tool_answers
}

put_site() {
  had=
  [ ! -f "$SITE" ] || { had=1; cp "$SITE" "$BASE/state/nginx.prev"; }
  sudo install -m 644 "$1" "$SITE"
  sudo ln -sfn "$SITE" /etc/nginx/sites-enabled/trellis-deploy.conf
  if ! sudo nginx -t; then
    if [ -n "$had" ]; then sudo install -m 644 "$BASE/state/nginx.prev" "$SITE"; else sudo unlink /etc/nginx/sites-enabled/trellis-deploy.conf; fi
    die "nginx -t lỗi: đã trả lại cấu hình cũ"
  fi
  sudo systemctl reload nginx
}
site() {
  domain=$(env_value TRELLIS_DEPLOY_DOMAIN)
  [ -n "$domain" ] || { say "TRELLIS_DEPLOY_DOMAIN trống: giữ nguyên nginx"; return 0; }
  sed "s/deploy\.example\.test/$domain/g" "$STACK/nginx/trellis-deploy.conf.example" >"$BASE/state/nginx.https"
  if ! sudo test -f /etc/letsencrypt/live/trellis-deploy/fullchain.pem; then
    sed '/^# --- https ---/,$d' "$BASE/state/nginx.https" >"$BASE/state/nginx.http"
    put_site "$BASE/state/nginx.http"
    sudo certbot certonly --non-interactive --webroot -w /var/www/html --cert-name trellis-deploy \
      --deploy-hook "systemctl reload nginx" -d "$domain"
  fi
  put_site "$BASE/state/nginx.https"
}

if [ -n "$DRY" ]; then
  repo=$REPOS/trellis-backend
  [ -d "$repo/.git" ] || repo=$(git -C "$HERE" rev-parse --show-toplevel)
  tmp=$(mktemp -d)
  mkdir "$tmp/stack" "$tmp/tool"
  git -C "$repo" archive "$REF:$STACK_PATH" | tar -x --exclude=tool -C "$tmp/stack"
  git -C "$repo" archive "$REF:$STACK_PATH/tool" | tar -x -C "$tmp/tool"
  say "Commit $(git -C "$repo" rev-parse "$REF^{commit}")"
  plan "$tmp/tool/scripts" "$BASE/scripts"
  for f in compose.yml register.sql; do
    cmp -s "$tmp/tool/$f" "$BASE/$f" || would "write  $BASE/$f"
  done
  merge_build_env
  move_versions
  plan "$tmp/stack" "$STACK"
  if [ -n "$UI_SRC" ]; then would "build the tool image from $UI_SRC"; else would "keep the tool image"; fi
  exit 0
fi

prepare
lock
trap release_builder EXIT
git -C "$REPOS/trellis-backend" fetch -q --prune origin
COMMIT=$(git -C "$REPOS/trellis-backend" rev-parse --verify "$REF^{commit}")
has_layout "$COMMIT" || die "commit $COMMIT chưa có stack kiểu mới"

src=$(mktemp -d "$BASE/work/XXXXXX")
git -C "$REPOS/trellis-backend" archive "$COMMIT:$STACK_PATH/tool" | tar -x -C "$src"
[ ! -d "$BASE/scripts" ] || mv "$BASE/scripts" "$src/scripts.old"
mv "$src/scripts" "$BASE/scripts"
cp "$src/compose.yml" "$src/register.sql" "$BASE/"
discard "$src"

merge_build_env
move_versions
install_stack "$COMMIT"
# The stack names a backup image by backend tag; a deploy that reverts needs it for the running one.
running=$(version TRELLIS_VERSION)
if [ -n "$running" ] && ! have_image "trellis/backup:$running"; then
  use_builder
  cached_build backup --load -t "trellis/backup:$running" "$STACK/backup"
  release_builder
fi
[ ! -f "$STACK/.env" ] || check_sizes
admin
start_tool
site
echo "$COMMIT" >"$BASE/state/deploy-commit"
say "Đã cài tool và stack của $COMMIT"
say "Deploy từ GitHub: tự thêm dòng sau vào ~/.ssh/authorized_keys (delivery.md, \"Deploy from GitHub\")"
echo "restrict,command=\"$BASE/scripts/remote.sh\" <public key of the GitHub deploy key>"
