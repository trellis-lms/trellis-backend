#!/bin/sh
# Prometheus configuration cannot read the environment, so the probed public addresses are written here.
set -eu
web="${TRELLIS_ALERT_PROBE_WEB_URL:-}"
printf '[{"targets": ["%s"%s]}]\n' "$TRELLIS_ALERT_PROBE_URL" "${web:+, \"$web\"}" >/tmp/public-target.json
exec /bin/prometheus --config.file=/etc/trellis/prometheus.yml --storage.tsdb.path=/prometheus \
  --storage.tsdb.retention.time=7d --storage.tsdb.retention.size=512MB
