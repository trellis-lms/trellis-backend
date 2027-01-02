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

apply() {
  before=$(compose ps -a --format '{{.Service}} {{.ID}}' | sort)
  result=0
  compose up -d --wait --no-build || result=$?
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
switch_web() { switch_part web TRELLIS_WEB_VERSION "$1"; }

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
    ai | web)
      key=TRELLIS_AI_VERSION
      [ "$1" = ai ] || key=TRELLIS_WEB_VERSION
      old=$(version $key)
      set_version $key "$2"
      apply || die "$1 $2 không lên"
      ;;
  esac
  finish "$1" "$old" "$2"
}
