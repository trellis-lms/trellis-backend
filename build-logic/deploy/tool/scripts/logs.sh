#!/bin/sh
# logs.sh <backend|ai|web|service> [lines]   (from the tool, the box beside Deploy is the line count)
. "$(dirname "$0")/lib.sh"
svc=${1:?service}
case $svc in ai | web) svc=$(services "$svc") ;; esac
lines=${DEPLOY_REF:-${2:-200}}
case $lines in *[!0-9]*) die "số dòng không hợp lệ: $lines" ;; esac
# shellcheck disable=SC2086
compose --profile '*' logs --no-color --timestamps --tail "$lines" $svc
