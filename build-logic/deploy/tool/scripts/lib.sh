#!/bin/sh
set -eu
# The tool runs these with bash: a failing command inside a pipe stops the run too.
# shellcheck disable=SC3040
if (set -o pipefail) 2>/dev/null; then set -o pipefail; fi

BASE=${TRELLIS_DEPLOY_HOME:-$HOME/trellis-deploy}
STACK=${TRELLIS_STACK_HOME:-$HOME/trellis}
REPOS=$BASE/repos
BUILDER=trellis-builder
STACK_PATH=build-logic/deploy
export COMPOSE_ANSI=never COMPOSE_PROGRESS=plain BUILDKIT_PROGRESS=plain
# BUILD_ONLY=1: build <tag>-check images and stop before anything is deployed.
# shellcheck disable=SC2034
SUFFIX=${BUILD_ONLY:+-check}

die() { echo "LỖI: $*" >&2; exit 1; }
say() { echo "==> $*"; }
# .env holds what a person writes, versions.env the running tags; the later file wins.
compose() (
  cd "$STACK" || exit
  [ ! -f versions.env ] || set -- --env-file versions.env "$@"
  docker compose --env-file .env "$@"
)
setting() { sed -n "s/^$1=//p" "$STACK/.env" | tail -1; }
version() { [ ! -f "$STACK/versions.env" ] || sed -n "s/^$1=//p" "$STACK/versions.env" | tail -1; }
set_version() {
  tmp=$(mktemp "$STACK/.versions.XXXXXX")
  { grep -v "^$1=" "$STACK/versions.env" 2>/dev/null || true; echo "$1=$2"; } >"$tmp"
  chmod 600 "$tmp"
  mv "$tmp" "$STACK/versions.env"
}
have_image() { docker image inspect "$1" >/dev/null 2>&1; }
# TRELLIS_PREBUILT (remote.sh): the images come from GitHub, so a deploy never builds.
no_build() { [ -z "${TRELLIS_PREBUILT:-}" ] || die "thiếu image $1 trên server"; }

manifest() {
  compose --profile '*' config --format json | python3 -I -c '
import json, sys

what, part = sys.argv[1:3]
found = [(n, s) for n, s in json.load(sys.stdin)["services"].items()
         if (s.get("labels") or {}).get("trellis.part") == part]
print(*sorted({n if what == "services" else s["image"] for n, s in found}), sep="\n")
' "$1" "$2"
}
services() { manifest services "$1"; }

images() {
  case $1 in
    backend) TRELLIS_VERSION=$2 manifest images backend && TRELLIS_VERSION=$2 manifest images backup ;;
    ai) TRELLIS_AI_VERSION=$2 manifest images ai ;;
    web) TRELLIS_WEB_VERSION=$2 manifest images web ;;
  esac
}
have_images() {
  list=$(images "$1" "$2") && [ -n "$list" ] || return 1
  for i in $list; do have_image "$i" || return 1; done
}

# A stack without part labels predates this tool and cannot be driven by it.
has_layout() {
  git -C "$REPOS/trellis-backend" show "$1:$STACK_PATH/compose.prod.yml" 2>/dev/null | grep 'trellis\.part' >/dev/null
}

install_stack() {
  has_layout "$1" || die "commit $1 chưa có stack kiểu mới: hãy triển khai backend trước"
  src=$(mktemp -d "$BASE/work/XXXXXX")
  git -C "$REPOS/trellis-backend" archive "$1:$STACK_PATH" | tar -x --exclude=tool -C "$src"
  mkdir -p "$STACK"
  # cp keeps the inode of an existing file, which running containers have mounted.
  cp -R "$src/." "$STACK/"
  discard "$src"
}
# Only ever a directory this tool made under its own work folder.
discard() {
  case $1 in "$BASE"/work/?*) find "$1" -depth -delete ;; esac
}
snapshot_stack() {
  tar -C "$STACK" --exclude='./.env*' --exclude=./versions.env --exclude='*.log' \
    -czf "$BASE/state/deploy-files.prev.tar.gz" .
}
restore_stack() { tar -C "$STACK" -xzf "$BASE/state/deploy-files.prev.tar.gz"; }

# MiB a JVM needs beside its heap: direct memory, code cache, metaspace, threads.
BACKEND_NON_HEAP=512
SETUP_NON_HEAP=256
KAFKA_NON_HEAP=256
check_sizes() {
  config=$(compose config --format json) || return 1
  printf '%s' "$config" | python3 -I -c '
import json, re, sys

allowance = dict(zip(("backend", "setup", "kafka"), map(int, sys.argv[1:4])))
services = json.load(sys.stdin)["services"]
failed = False
for name, extra in allowance.items():
    service = services[name]
    env = service["environment"]
    number, unit = re.findall(r"-Xmx(\d+)([kmg])", env.get("JAVA_TOOL_OPTIONS") or env.get("KAFKA_HEAP_OPTS"), re.I)[-1]
    heap = int(number) * {"k": 1, "m": 1024, "g": 1024 * 1024}[unit.lower()] // 1024
    limit = int(service.get("mem_limit") or 0) >> 20
    ok = heap + extra <= limit
    failed |= not ok
    print("ok  " if ok else "FAIL", f"{name}: heap {heap} + {extra} = {heap + extra} MiB, limit {limit} MiB")
sys.exit(1 if failed else 0)
' "$BACKEND_NON_HEAP" "$SETUP_NON_HEAP" "$KAFKA_NON_HEAP"
}

# A part that switches without downtime is a pair of services, <part>-blue and <part>-green, behind
# Caddy. versions.env says which colour runs.
pair() { services "$1" | grep -x "$1-blue" >/dev/null; }
profile_on() { case ,$(setting COMPOSE_PROFILES), in *",$1,"*) return 0 ;; *) return 1 ;; esac; }
containers() {
  project=$(setting TRELLIS_COMPOSE_PROJECT)
  docker ps -aq --filter "label=com.docker.compose.project=${project:-trellis-prod}" \
    --filter "label=com.docker.compose.service=$1"
}
replicas() { echo "TRELLIS_$(echo "$1" | tr 'a-z-' 'A-Z_')"; }
active_colour() {
  if [ "$(version "$(replicas "$1-green")")" = 1 ]; then echo green; else echo blue; fi
}

# A config Caddy cannot load would take the site down once it restarts.
check_edge() {
  out=$(compose run --rm --no-deps -T --entrypoint caddy caddy \
    validate --config /etc/caddy/Caddyfile --adapter caddyfile 2>&1) && return 0
  echo "LỖI: cấu hình Caddy không hợp lệ: $out" >&2
  return 1
}

# Starts Caddy as the stack files describe it and has it read its config again.
load_edge() {
  compose up -d --no-deps --no-build caddy || return 1
  # A Caddy that has just started does not take a reload yet.
  for _ in 1 2 3 4 5 6 7 8 9; do
    compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile >/dev/null 2>&1 && return 0
    sleep 1
  done
  compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
}
edge() { check_edge && load_edge; }

# A second copy needs its whole memory limit free on the host.
room_for() {
  config=$(compose --profile '*' config --format json) || return 1
  printf '%s' "$config" | python3 -I -c '
import json, sys

service = sys.argv[1]
need = int(json.load(sys.stdin)["services"][service].get("mem_limit") or 0) >> 20
free = next(int(l.split()[1]) for l in open("/proc/meminfo") if l.startswith("MemAvailable:")) >> 10
ok = need <= free
print("ok  " if ok else "FAIL", f"{service}: second copy {need} MiB, host has {free} MiB free")
sys.exit(0 if ok else 1)
' "$1"
}

SWITCH_WAIT=${SWITCH_WAIT:-120}
# Caddy checks its upstreams every second; give it a few before the old copy drains.
SWITCH_SETTLE=${SWITCH_SETTLE:-3}

# Runs version $3 of part $1 (version key $2) beside the running copy, then stops that one. A copy
# that does not become healthy is removed and the running one keeps serving.
roll() {
  from=$(active_colour "$1")
  to=green
  [ "$from" = blue ] || to=blue
  # A single service from before the pair still holds the published port.
  legacy=$(containers "$1")
  # Nothing of the pair runs yet: fill the active colour.
  if [ -z "$(containers "$1-$from")" ]; then to=$from; fi
  if [ -n "$legacy" ]; then check_edge || return 1; else edge || return 1; fi
  room_for "$1-$to" || return 1
  say "Khởi động $1-$to bản $3 cạnh bản đang chạy"
  if ! (
    export "$2=$3" "$(replicas "$1-$to")=1"
    compose up -d --wait --wait-timeout "$SWITCH_WAIT" --no-deps --no-build "$1-$to"
  ); then
    echo "LỖI: $1-$to không khoẻ sau ${SWITCH_WAIT}s; bản cũ vẫn phục vụ" >&2
    [ -n "${TRELLIS_PREBUILT:-}" ] || compose logs --no-color --tail 40 "$1-$to" >&2 || true
    compose rm -sf "$1-$to" >/dev/null || true
    return 1
  fi
  sleep "$SWITCH_SETTLE"
  if [ -n "$legacy" ]; then
    # Kept until Caddy has the port, so that it can be started again.
    # shellcheck disable=SC2086
    docker stop $legacy >/dev/null || return 1
    # Checked above; checking again here would lengthen the gap.
    if ! load_edge; then
      compose rm -sf "$1-$to" >/dev/null || true
      return 1
    fi
    # shellcheck disable=SC2086
    docker rm $legacy >/dev/null || true
  fi
  set_version "$2" "$3"
  set_version "$(replicas "$1-blue")" "$([ "$to" = blue ] && echo 1 || echo 0)"
  set_version "$(replicas "$1-green")" "$([ "$to" = green ] && echo 1 || echo 0)"
  if [ "$from" != "$to" ]; then
    say "Dừng $1-$from (chờ request đang chạy xong)"
    compose rm -sf "$1-$from" >/dev/null || return 1
  fi
}

# Moves a running stack between the single web service and the pair, whichever the stack files name.
handover() {
  profile_on web || return 0
  if pair web; then
    [ -z "$(containers web)" ] || roll web TRELLIS_WEB_VERSION "$(version TRELLIS_WEB_VERSION)"
  else
    # Older files: Caddy gives the port back before the single service takes it.
    edge || return 1
    colours="$(containers web-blue) $(containers web-green)"
    # shellcheck disable=SC2086
    [ "$colours" = " " ] || docker rm -f $colours >/dev/null
  fi
}

apply() {
  before=$(compose ps -a --format '{{.Service}} {{.ID}}' | sort)
  result=0
  handover && compose up -d --wait --no-build || result=$?
  # A changed Caddyfile is only read on reload.
  [ "$result" != 0 ] || edge || result=$?
  changed=$(compose ps -a --format '{{.Service}} {{.ID}}' | sort |
    BEFORE=$before awk 'BEGIN { split(ENVIRON["BEFORE"], l, "\n"); for (i in l) old[l[i]] = 1 }
      !($0 in old) { printf "%s ", $1 }')
  say "Container được tạo lại: ${changed:-không có}"
  return $result
}

lock() {
  # Called from rollback.sh, which holds the lock on fd 9 already.
  [ -z "${TRELLIS_LOCKED:-}" ] || return 0
  exec 9>"$BASE/deploy.lock"
  flock -n 9 || { say "Đang có lần build/deploy khác, chờ…"; flock 9; }
}

# Fetches repo $1 and prints the commit of ref $2 (branch, tag or SHA), cut to $3 characters.
resolve() {
  case $2 in -* | *[!A-Za-z0-9._/-]*) die "ref không hợp lệ: $2" ;; esac
  git -C "$REPOS/$1" fetch -q --prune --tags origin >&2
  if git -C "$REPOS/$1" rev-parse -q --verify "origin/$2^{commit}" >/dev/null; then ref=origin/$2; else ref=$2; fi
  git -C "$REPOS/$1" rev-parse -q --verify --short="$3" "$ref^{commit}" || die "không tìm thấy $2 trong $1"
}

workdir() {
  WORK=$(mktemp -d "$BASE/work/XXXXXX")
  trap 'release_builder; docker rm -f "trellis-gradle-$$" >/dev/null 2>&1 || true; rm -rf "$WORK"' EXIT
  trap 'exit 129' HUP INT TERM
}
export_commit() {
  mkdir -p "$WORK/$1"
  git -C "$REPOS/$1" archive "$2" | tar -x -C "$WORK/$1"
}

use_builder() {
  docker buildx inspect "$BUILDER" >/dev/null 2>&1 || docker buildx create --name "$BUILDER" \
    --driver docker-container --driver-opt default-load=true \
    --driver-opt cpu-period=100000 --driver-opt cpu-quota=800000 --driver-opt cpu-shares=512 \
    --driver-opt memory=16g >/dev/null
  BUILDER_USED=1
  docker buildx inspect --bootstrap "$BUILDER" >/dev/null # starts it again after release_builder
  export BUILDX_BUILDER="$BUILDER"
}

# $1 cache name, then docker build arguments. The cache only keeps the latest successful build.
cached_build() {
  dir=$BASE/cache/buildx/$1
  shift
  mkdir -p "$BASE/cache/buildx"
  rm -rf "$dir.new"
  [ ! -f "$dir/index.json" ] || set -- --cache-from "type=local,src=$dir" "$@"
  nice -n 10 docker build --cache-to "type=local,mode=max,dest=$dir.new" "$@"
  rm -rf "$dir"
  mv "$dir.new" "$dir"
}

# An idle builder holds gigabytes of RAM. Pruned only with the lock, never under another build.
release_builder() {
  [ -n "${BUILDER_USED:-}" ] || return 0
  BUILDER_USED=
  flock -n 9 2>/dev/null || return 0
  docker buildx prune --builder "$BUILDER" --all -f >/dev/null 2>&1 || true
  docker buildx stop "$BUILDER" >/dev/null 2>&1 || true
  say "Đã xoá cache trong builder và dừng $BUILDER" || true
}

# Own session: closing the tool's terminal must not cut a version switch in half.
protected() {
  log=$BASE/state/last-switch.log
  setsid bash -c '. "$1"; shift; "$@"' bash "$BASE/scripts/lib.sh" "$@" >"$log" 2>&1 </dev/null &
  pid=$!
  tail -n +1 -f --pid="$pid" "$log"
  wait "$pid"
}

backup() { say "Backup database"; compose exec -T backup trellis-backup run; }

# A deploy started from GitHub prints into a public log, and setup names account addresses.
run_setup() {
  set -- compose up --no-deps --no-build --exit-code-from setup setup
  if [ -z "${TRELLIS_PREBUILT:-}" ]; then "$@"; return; fi
  say "Log setup chỉ ghi trên server: $BASE/state/last-setup.log"
  "$@" >"$BASE/state/last-setup.log" 2>&1
}

# A switch that did not come up goes back by itself, files and version. $1 version key, $2 old tag.
revert() {
  echo "LỖI: bản mới không chạy được, trả về $2" >&2
  restore_stack
  set_version "$1" "$2"
  if apply; then
    echo "Đã chạy lại bản $2. Lần triển khai này THẤT BẠI." >&2
  else
    echo "KHÔNG chạy lại được bản $2: xem log ngay" >&2
  fi
  exit 1
}

# Exit code of "the new version is running, only smoke.sh failed"; the tool shows it as a warning.
SMOKE_FAILED=42

prometheus() { compose exec -T prometheus wget -q -O - "http://127.0.0.1:9090/api/v1/$1" 2>/dev/null; }

# A restart raises short-lived alerts that smoke.sh would count. $1 part, $2 switch end (epoch).
wait_monitoring() {
  limit=${MONITOR_WAIT:-180}
  end=$(($(date +%s) + limit))
  say "Chờ giám sát ổn định sau khi khởi động lại (tối đa ${limit}s)"
  until why=$({ prometheus 'targets?state=active' && echo && prometheus 'rules?type=alert'; } |
    python3 -I "$BASE/scripts/monitor-ready.py" "$1" "$2"); do
    if [ "$(date +%s)" -ge "$end" ]; then
      echo "warn: hết ${limit}s, còn: ${why:-Prometheus không trả lời}. Vẫn chạy smoke.sh"
      return 0
    fi
    say "còn chờ ($((end - $(date +%s)))s): ${why:-Prometheus không trả lời}"
    sleep "${MONITOR_POLL:-5}"
  done
  say "Giám sát đã ổn"
}

# A rollback to one of these needs no pull and no build.
KEEP_VERSIONS=3
# $1 part, $2 old tag, $3 new tag: the last deployed tags, newest first.
remember() {
  file=$BASE/state/$1.history
  { printf '%s\n' "$3" "$2"; cat "$file" 2>/dev/null || true; } |
    awk -v n="$KEEP_VERSIONS" 'NF && !seen[$0]++ && ++count <= n' >"$file.tmp"
  mv "$file.tmp" "$file"
}

prune_images() {
  case $1 in
    backend) key=TRELLIS_VERSION titles=trellis-backend ;;
    web) key=TRELLIS_WEB_VERSION titles=trellis-web ;;
    ai) key=TRELLIS_AI_VERSION titles= ;;
  esac
  keep=$(version "$key")
  [ -n "$keep" ] || return 0
  kept=" $keep $(cat "$BASE/state/$1.history" 2>/dev/null | tr '\n' ' ') "
  for img in $(images "$1" "$keep"); do
    repo=${img%:*}
    [ "$1" != ai ] || titles="$titles trellis-${repo##*/}"
    docker images --filter "reference=$repo" --format '{{.Repository}}:{{.Tag}}' | while read -r old; do
      case $kept in *" ${old##*:} "*) continue ;; esac
      case $old in *":<none>") continue ;; esac
      # A finished one-off container (setup) would hold its old image.
      for c in $(docker ps -aq --filter status=exited --filter label=com.docker.compose.project=trellis --filter "ancestor=$old"); do
        docker rm "$c" >/dev/null || true
      done
      docker rmi "$old" >/dev/null && say "Đã xoá image cũ $old" || echo "warn: không xoá được $old"
    done
  done
  for t in $titles; do
    docker image prune -f --filter "label=org.opencontainers.image.title=$t" >/dev/null || true
  done
}

# $1 part, $2 old tag, $3 new tag. Runs only once the new containers are up, so old images can go.
finish() {
  switched=$(date +%s)
  [ "$2" = "$3" ] || echo "$2" >"$BASE/state/$1.prev"
  remember "$1" "$2" "$3" || echo "warn: không ghi được lịch sử bản của $1"
  say "$1: $2 -> $3"
  say "Quay lại: project 'Rollback - $1' (ô để trống), hoặc: bash $BASE/scripts/rollback.sh $1 $2"
  prune_images "$1" || echo "warn: chưa dọn được image cũ của $1"
  wait_monitoring "$1" "$switched"
  say "smoke.sh"
  "$STACK/smoke.sh" || { echo "LỖI: $1 ĐÃ chuyển sang $3 nhưng smoke.sh báo lỗi: đọc các dòng FAIL ở trên." >&2; exit "$SMOKE_FAILED"; }
}

switch_backend() {
  new=$1
  old=$(version TRELLIS_VERSION)
  repo=$REPOS/trellis-backend
  backup
  say "Cài file stack của $new vào $STACK"
  snapshot_stack
  install_stack "$new"
  set_version TRELLIS_VERSION "$new"
  if ! compose config -q || ! check_sizes; then
    restore_stack
    set_version TRELLIS_VERSION "$old"
    die "cấu hình của $new không hợp lệ trên server; chưa đổi gì"
  fi
  # Unknown running commit: take the migration path, which is safe either way.
  if git -C "$repo" cat-file -e "$old^{commit}" 2>/dev/null &&
    git -C "$repo" diff --quiet "$old" "$new" -- ':(glob)**/src/main/resources/db/changelog/**'; then
    say "Không đổi migration"
  else
    say "Có migration: dừng backend, chạy setup, bật lại"
    compose stop backend
    if ! run_setup; then
      echo "CẢNH BÁO: setup lỗi giữa chừng, database có thể đã nhận một phần migration (delivery.md, \"Rollback\")" >&2
      revert TRELLIS_VERSION "$old"
    fi
  fi
  if ! apply; then
    if [ -z "${TRELLIS_PREBUILT:-}" ]; then
      compose logs --no-color --tail 80 backend || true
    else
      compose logs --no-color --tail 80 backend >"$BASE/state/last-backend.log" 2>&1 || true
      echo "Log backend chỉ ghi trên server: $BASE/state/last-backend.log" >&2
    fi
    revert TRELLIS_VERSION "$old"
  fi
  finish backend "$old" "$new"
}

# AI and web use the running backend commit's stack files. $1 part, $2 version key, $3 tag.
switch_part() {
  old=$(version "$2")
  backup
  snapshot_stack
  install_stack "$(version TRELLIS_VERSION)"
  set_version "$2" "$3"
  { check_sizes && apply; } || revert "$2" "$old"
  finish "$1" "$old" "$3"
}
switch_ai() { switch_part ai TRELLIS_AI_VERSION "$1"; }
# The web app switches with no downtime. Stack files older than the pair: like the other parts.
switch_web() {
  old=$(version TRELLIS_WEB_VERSION)
  backup
  snapshot_stack
  install_stack "$(version TRELLIS_VERSION)"
  if ! { profile_on web && pair web; }; then
    set_version TRELLIS_WEB_VERSION "$1"
    { check_sizes && apply; } || revert TRELLIS_WEB_VERSION "$old"
  elif ! { check_sizes && roll web TRELLIS_WEB_VERSION "$1"; }; then
    restore_stack
    legacy=$(containers web)
    # shellcheck disable=SC2086
    [ -z "$legacy" ] || { edge && docker start $legacy >/dev/null; } || echo "KHÔNG chạy lại được web: xem log ngay" >&2
    die "web $1 không chạy được, vẫn là $old. Lần triển khai này THẤT BẠI."
  fi
  finish web "$old" "$1"
}

switch_back() {
  case $1 in
    backend)
      old=$(version TRELLIS_VERSION)
      echo "CẢNH BÁO: migration KHÔNG được hoàn tác (delivery.md, \"Rollback\")."
      snapshot_stack
      if has_layout "$2"; then
        install_stack "$2"
      else
        echo "warn: $2 có trước bố cục stack hiện tại: giữ nguyên file stack đang có"
      fi
      set_version TRELLIS_VERSION "$2"
      compose stop backend
      compose up --no-deps --no-build --exit-code-from setup setup || die "setup của $2 lỗi, backend đang DỪNG"
      apply || die "backend $2 không lên"
      ;;
    web)
      old=$(version TRELLIS_WEB_VERSION)
      if profile_on web && pair web; then
        roll web TRELLIS_WEB_VERSION "$2" || die "web $2 không lên, vẫn là $old"
      else
        set_version TRELLIS_WEB_VERSION "$2"
        apply || die "web $2 không lên"
      fi
      ;;
    ai)
      old=$(version TRELLIS_AI_VERSION)
      set_version TRELLIS_AI_VERSION "$2"
      apply || die "ai $2 không lên"
      ;;
  esac
  finish "$1" "$old" "$2"
}
