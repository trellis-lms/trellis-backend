#!/bin/sh
# Prometheus configuration cannot read the environment, so the probed public address is written here.
set -eu
printf '[{"targets": ["%s"]}]\n' "$TRELLIS_ALERT_PROBE_URL" >/tmp/public-target.json
exec /bin/prometheus --config.file=/etc/trellis/prometheus.yml --storage.tsdb.path=/prometheus \
  --storage.tsdb.retention.time=7d --storage.tsdb.retention.size=512MB
