#!/bin/sh
# Writes the Alertmanager configuration from the environment (.env) and starts it. Secrets go to
# files in memory, not into the configuration. `start-alertmanager.sh render` only writes it.
set -eu
umask 077
OUT="${ALERT_CONFIG_DIR:-/tmp}"
CONFIG="$OUT/alertmanager.yml"

printf '%s' "${TRELLIS_ALERT_HEARTBEAT_URL:-}" >"$OUT/heartbeat-url"
printf '%s' "${TRELLIS_ALERT_WEBHOOK_URL:-}" >"$OUT/webhook-url"
printf '%s' "${TRELLIS_ALERT_SMTP_PASSWORD:-}" >"$OUT/smtp-password"
# A YAML single-quoted scalar: the only character to escape is the quote itself.
quote() { printf "'%s'" "$(printf '%s' "$1" | sed "s/'/''/g")"; }
# Alert email needs an address and a mail server of the alerts' own.
email=""
if [ -n "${TRELLIS_ALERT_EMAIL_TO:-}" ] && [ -n "${TRELLIS_ALERT_SMTP_HOST:-}" ]; then
  email=yes
fi

{
  echo "global:"
  echo "  resolve_timeout: 5m"
  if [ -n "$email" ]; then
    echo "  smtp_smarthost: $(quote "$TRELLIS_ALERT_SMTP_HOST:$TRELLIS_ALERT_SMTP_PORT")"
    echo "  smtp_from: $(quote "$TRELLIS_ALERT_SMTP_FROM")"
    echo "  smtp_auth_username: $(quote "${TRELLIS_ALERT_SMTP_USERNAME:-}")"
    echo "  smtp_auth_password_file: $OUT/smtp-password"
    echo "  smtp_require_tls: ${TRELLIS_ALERT_SMTP_REQUIRE_TLS:-true}"
  fi
  cat <<YAML
route:
  receiver: owner
  group_by: [alertname]
  group_wait: ${ALERT_GROUP_WAIT:-30s}
  group_interval: ${ALERT_GROUP_INTERVAL:-5m}
  repeat_interval: ${ALERT_REPEAT_INTERVAL:-12h}
  routes:
    - receiver: heartbeat
      matchers: ['alertname="Watchdog"']
      group_wait: 0s
      group_interval: 1m
      repeat_interval: 5m
inhibit_rules:
  # One cause, one message.
  - source_matchers: ['alertname="BackendNotReady"']
    target_matchers: ['alertname=~"PublicAddressFailing|ServerErrors|SlowRequests|ReviewSchedulingErrors"']
  - source_matchers: ['alertname="BrokerDown"']
    target_matchers: ['alertname=~"ConsumerMissing|OutboxStuck"']
  - source_matchers: ['alertname="BrokerDown"']
    target_matchers: ['alertname="MonitoringTargetDown"', 'job="kafka-exporter"']
receivers:
  - name: heartbeat
YAML
  if [ -n "${TRELLIS_ALERT_HEARTBEAT_URL:-}" ]; then
    echo "    webhook_configs:"
    echo "      - url_file: $OUT/heartbeat-url"
    echo "        send_resolved: false"
  fi
  echo "  - name: owner"
  if [ -n "${TRELLIS_ALERT_WEBHOOK_URL:-}" ]; then
    echo "    webhook_configs:"
    echo "      - url_file: $OUT/webhook-url"
  fi
  if [ -n "$email" ]; then
    echo "    email_configs:"
    echo "      - to: $(quote "$TRELLIS_ALERT_EMAIL_TO")"
    echo "        send_resolved: true"
  fi
} >"$CONFIG"

[ "${1:-}" = render ] && exit 0
exec /bin/alertmanager --config.file="$CONFIG" --storage.path=/alertmanager --cluster.listen-address=
