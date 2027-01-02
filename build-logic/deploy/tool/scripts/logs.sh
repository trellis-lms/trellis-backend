#!/bin/sh
# logs.sh <backend|ai|web|service> [lines]   (from the tool, the box beside Deploy is the line count)
. "$(dirname "$0")/lib.sh"
svc=${1:?service}
[ "$svc" != ai ] || svc=$(services ai)
lines=${DEPLOY_REF:-${2:-200}}
case $lines in *[!0-9]*) die "số dòng không hợp lệ: $lines" ;; esac
# shellcheck disable=SC2086
compose --profile '*' logs --no-color --timestamps --tail "$lines" $svc
