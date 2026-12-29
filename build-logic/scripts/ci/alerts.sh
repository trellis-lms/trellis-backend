#!/usr/bin/env bash
# Checks the production alerting: rule syntax, rule unit tests, the Prometheus configuration and the
# generated Alertmanager configuration. Needs Docker; uses the images compose.prod.yml pins.
set -euo pipefail

deploy="$(cd "$(dirname "$0")/../../deploy" && pwd)"
image() { sed -n "s|^    image: \(prom/$1:[^ ]*\)$|\1|p" "$deploy/compose.prod.yml"; }

docker run --rm -v "$deploy/alerts:/etc/trellis:ro" -w /etc/trellis --entrypoint /bin/sh \
  "$(image prometheus)" -ec '
    printf "[]" >/tmp/public-target.json
    promtool check rules rules.yml
    promtool check config prometheus.yml
    promtool test rules rules.test.yml'

docker run --rm -v "$deploy/alerts:/etc/trellis:ro" --entrypoint /bin/sh \
  -e TRELLIS_ALERT_HEARTBEAT_URL=https://heartbeat.example.test/x \
  -e TRELLIS_ALERT_WEBHOOK_URL=https://alerts.example.test/x \
  -e TRELLIS_ALERT_EMAIL_TO=owner@example.test \
  -e TRELLIS_ALERT_SMTP_HOST=smtp.example.test -e TRELLIS_ALERT_SMTP_PORT=587 \
  -e TRELLIS_ALERT_SMTP_FROM="Trellis's alerts <alerts@example.test>" \
  "$(image alertmanager)" -ec '
    sh /etc/trellis/start-alertmanager.sh render
    amtool check-config /tmp/alertmanager.yml'

# A first start has neither a mail server for alerts nor a heartbeat address.
docker run --rm -v "$deploy/alerts:/etc/trellis:ro" --entrypoint /bin/sh \
  -e TRELLIS_ALERT_EMAIL_TO=owner@example.test \
  "$(image alertmanager)" -ec '
    sh /etc/trellis/start-alertmanager.sh render
    amtool check-config /tmp/alertmanager.yml'
