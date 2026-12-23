#!/usr/bin/env bash
# A throwaway stack for one manual or browser QA run: its own compose project, free host ports and
# the backend built from the current tree. Containers, volumes, the image and whatever the command
# started are removed when it ends, fails or is interrupted.
#
#   build-logic/scripts/dev/qa-stack.sh [--profile app|full] [-- command [args...]]
#
# With a command, the stack lives as long as the command and its exit status is returned. Without
# one, it lives until Ctrl-C. Any TRELLIS_*_PORT already set is used instead of a free port.
set -euo pipefail
set -m # every step gets its own process group, so it can be stopped with its children

here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../../.." && pwd)
profile=app

usage() {
  sed -n '2,/^set /p' "$0" | sed '$d; s/^# \{0,1\}//'
}

while [ $# -gt 0 ]; do
  case "$1" in
    --profile) profile=${2:-}; shift 2 ;;
    --) shift; break ;;
    -h | --help) usage; exit 0 ;;
    *) usage >&2; exit 2 ;;
  esac
done
case "$profile" in
  app | full) ;;
  *) echo "qa-stack: --profile must be app or full" >&2; exit 2 ;;
esac

project="trellis-qa-$(od -An -N4 -tx1 /dev/urandom | tr -d ' \n')"
export TRELLIS_BACKEND_IMAGE=trellis/backend
export TRELLIS_BACKEND_VERSION="$project"
child=""

stop_child() {
  [ -n "$child" ] || return 0
  kill -TERM -- "-$child" 2>/dev/null || return 0
  for _ in 1 2 3 4 5 6 7 8 9 10; do
    kill -0 -- "-$child" 2>/dev/null || return 0
    sleep 1
  done
  kill -KILL -- "-$child" 2>/dev/null || true
}

cleanup() {
  status=$?
  trap '' INT TERM HUP
  set +e
  stop_child
  echo "qa-stack: removing $project"
  "$here/trellis-dev.sh" --project "$project" reset --yes
  docker image rm "$TRELLIS_BACKEND_IMAGE:$TRELLIS_BACKEND_VERSION" >/dev/null 2>&1
  exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM HUP

# Runs one step where a signal can interrupt the wait, then stops anything it left behind.
run() {
  "$@" </dev/null &
  child=$!
  local status=0
  wait "$child" || status=$?
  stop_child
  child=""
  return "$status"
}

# Free ports for every published service, all reserved at once so that none repeats.
ports=$(PYTHONDONTWRITEBYTECODE=1 python3 - "$here" <<'PY'
import os, socket, sys

sys.path.insert(0, sys.argv[1])
from trellis_dev import PORTS

sockets = []
for variable in PORTS:
    port = os.environ.get(variable)
    if not port:
        sockets.append(socket.socket())
        sockets[-1].bind(("127.0.0.1", 0))
        port = sockets[-1].getsockname()[1]
    print(f"export {variable}={port}")
PY
)
eval "$ports"

if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
  JAVA_HOME=$(/usr/libexec/java_home -v 21)
  export JAVA_HOME
fi
echo "qa-stack: project $project"
run "$repo/gradlew" -p "$repo" :trellis-app:bootJar
run "$here/trellis-dev.sh" --project "$project" up --profile "$profile"

export TRELLIS_QA_PROJECT="$project"
export TRELLIS_BACKEND_URL="http://localhost:$TRELLIS_BACKEND_PORT"
export TRELLIS_DATABASE_URL="postgresql://trellis:${TRELLIS_DB_PASSWORD:-trellis}@localhost:$TRELLIS_PG_PORT/trellis"
export TRELLIS_KAFKA_BOOTSTRAP_SERVERS="localhost:$TRELLIS_KAFKA_PORT"

echo
echo "qa-stack: project  $project"
echo "qa-stack: API      $TRELLIS_BACKEND_URL"
echo "qa-stack: actuator http://localhost:$TRELLIS_BACKEND_MGMT_PORT/actuator/health"
echo "qa-stack: database $TRELLIS_DATABASE_URL"
if [ "$profile" = full ]; then
  echo "qa-stack: Kafka    $TRELLIS_KAFKA_BOOTSTRAP_SERVERS"
  echo "qa-stack: Keycloak http://localhost:$TRELLIS_KEYCLOAK_PORT"
  echo "qa-stack: Mailpit  http://localhost:$TRELLIS_MAILPIT_HTTP_PORT"
fi

if [ $# -gt 0 ]; then
  run "$@"
else
  echo "qa-stack: Ctrl-C stops and removes the stack"
  while true; do
    run sleep 3600
  done
fi
