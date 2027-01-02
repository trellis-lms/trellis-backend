#!/bin/sh
# Read only. Ends successfully even when smoke.sh fails: the report says so.
. "$(dirname "$0")/lib.sh"
say "Tag trong $STACK/versions.env"
for k in TRELLIS_VERSION TRELLIS_AI_VERSION TRELLIS_WEB_VERSION; do echo "$k=$(version $k)"; done
say "docker compose ps"
compose ps --format 'table {{.Service}}\t{{.Image}}\t{{.Status}}'
say "CPU/RAM"
# shellcheck disable=SC2046
docker stats --no-stream --format 'table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}\t{{.MemPerc}}' $(docker ps --filter name=^trellis --format '{{.Names}}')
say "smoke.sh"
"$STACK/smoke.sh" || echo "SMOKE: CÓ LỖI (các dòng FAIL ở trên)"
