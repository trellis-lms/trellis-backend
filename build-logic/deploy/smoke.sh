#!/bin/sh
# After a deploy: health, version, sign-in methods, feature switches, migrations, and the event path
# (broker, the workers behind video study, dead letters), how long learners waited for transcripts
# and translations, the last backup and alerting.
# Run on the server, from anywhere; needs docker compose and curl. Exit 0 = every check passed.
#
#   build-logic/deploy/smoke.sh
#
# Both modes: the compose files are those COMPOSE_FILE names in the env file (compose.prod.yml when it
# names none); with compose.shared-host.yml the loopback ports and, with the `web` profile, the web app
# are checked too.
#
# TRELLIS_ENV_FILE (default: .env beside this script), TRELLIS_SMOKE_URL (default:
# https://$TRELLIS_API_DOMAIN), TRELLIS_SMOKE_CURL_OPTS (extra curl options, for a rehearsal),
# TRELLIS_DLQ_ACK (dead letters already accepted, written by the deploy tool's dlq-ack.sh).
set -u

DIR=$(cd "$(dirname "$0")" && pwd)
ENV_FILE="${TRELLIS_ENV_FILE:-$DIR/.env}"
[ -r "$ENV_FILE" ] || { echo "cannot read $ENV_FILE" >&2; exit 2; }

case "$ENV_FILE" in
  /*) ;;
  *) ENV_FILE="$PWD/$ENV_FILE" ;;
esac
# The deploy tool writes the running versions to versions.env.
VERSIONS="$DIR/versions.env"
[ -r "$VERSIONS" ] || VERSIONS=$ENV_FILE
setting() { cat "$ENV_FILE" "$VERSIONS" | sed -n "s/^$1=//p" | tail -1; }
files=$(setting COMPOSE_FILE)
files=${files:-compose.prod.yml}
# File names in COMPOSE_FILE are relative to this directory.
compose() {
  (cd "$DIR" && COMPOSE_FILE="$files" docker compose --env-file "$ENV_FILE" --env-file "$VERSIONS" "$@")
}
db_user=$(setting TRELLIS_DB_USER)
db_name=$(setting TRELLIS_DB_NAME)
DLQ_ACK="${TRELLIS_DLQ_ACK:-$HOME/trellis-deploy/state/dlq-ack.json}"

URL="${TRELLIS_SMOKE_URL:-https://$(setting TRELLIS_API_DOMAIN)}"
failures=0

ok() { echo "ok    $1"; }
bad() { echo "FAIL  $1"; failures=$((failures + 1)); }
warn() { echo "warn  $1"; }

# shellcheck disable=SC2086
public() { curl --silent --show-error --max-time 8 ${TRELLIS_SMOKE_CURL_OPTS:-} "$@"; }
inside() { compose exec -T backend curl --silent --fail --max-time 8 "http://127.0.0.1:8081$1"; }
sql() { compose exec -T postgres psql -X -At -U "${db_user:-trellis}" -d "${db_name:-trellis}" -c "$1" | tr -d '\r'; }

if inside /actuator/health/readiness | grep -q '"UP"'; then
  ok "backend ready (database reachable)"
else
  bad "backend is not ready"
fi

version=$(inside /actuator/info | sed -n 's/.*"version":"\([^"]*\)".*/\1/p')
container=$(compose ps -q backend)
image=$(docker inspect --format '{{.Config.Image}}' "$container" 2>/dev/null)
if [ -n "$version" ] && [ "${image##*:}" = "$(setting TRELLIS_VERSION)" ]; then
  ok "version $version, image $image"
else
  bad "version '$version', image '$image', expected tag '$(setting TRELLIS_VERSION)'"
fi

config=$(public --fail "$URL/api/app-config")
if [ -z "$config" ]; then
  bad "no answer from $URL/api/app-config through the proxy"
else
  methods=$(printf '%s' "$config" | sed -n 's/.*"authMethods":{\([^}]*\)}.*/\1/p')
  case "$methods" in
    *true*) ok "sign-in methods: $methods" ;;
    *) bad "no usable sign-in method: $methods" ;;
  esac
  for pair in videoTranscripts:TRELLIS_FEATURE_VIDEO_TRANSCRIPTS:false \
    classes:TRELLIS_FEATURE_CLASSES:true exams:TRELLIS_FEATURE_EXAMS:true \
    myLearning:TRELLIS_FEATURE_MY_LEARNING:true; do
    flag=${pair%%:*}
    rest=${pair#*:}
    want=$(setting "${rest%:*}")
    want=${want:-${rest##*:}}
    if printf '%s' "$config" | grep -q "\"$flag\":$want"; then
      ok "switch $flag=$want"
    else
      bad "switch $flag is not $want"
    fi
  done
fi

code=$(public -o /dev/null -w '%{http_code}' "$URL/actuator/health")
case "$code" in
  200) bad "management endpoints are public" ;;
  000) bad "the proxy does not answer" ;;
  *) ok "management endpoints are not public ($code)" ;;
esac

case "$files" in
  *compose.shared-host.yml*)
    # Only nginx of this host may reach the stack: every published port is on the loopback address.
    open=$(for id in $(compose ps -q); do
      docker inspect --format '{{range $port, $on := .NetworkSettings.Ports}}{{range $on}}{{.HostIp}} {{$port}}{{println}}{{end}}{{end}}' "$id"
    done | grep -v -e '^127\.0\.0\.1 ' -e '^$' | sort -u | tr '\n' ' ')
    if [ -z "$open" ]; then
      ok "published ports are on 127.0.0.1 only"
    else
      bad "ports published beyond this host: $open"
    fi
    local_api="http://127.0.0.1:$(setting TRELLIS_LOCAL_API_PORT)"
    [ "$local_api" != "http://127.0.0.1:" ] || local_api=http://127.0.0.1:4100
    if curl --silent --fail --max-time 8 -o /dev/null "$local_api/api/app-config"; then
      ok "API proxy answers on $local_api"
    else
      bad "no answer from the API proxy on $local_api"
    fi
    case ",$(setting COMPOSE_PROFILES)," in
      *,web,*)
        web_port=$(setting TRELLIS_LOCAL_WEB_PORT)
        local_web="http://127.0.0.1:${web_port:-3100}"
        web_image=$(docker inspect --format '{{.Config.Image}}' "$(compose ps -q web-blue web-green | head -1)" 2>/dev/null)
        if [ "${web_image##*:}" = "$(setting TRELLIS_WEB_VERSION)" ] &&
          curl --silent --fail --max-time 8 -o /dev/null "$local_web/api/health"; then
          ok "web app $web_image answers on $local_web"
        else
          bad "web app: image '$web_image', expected tag '$(setting TRELLIS_WEB_VERSION)', or no answer on $local_web"
        fi
        if curl --silent --fail --max-time 8 "$local_web/api/app-config" | grep -q '"authMethods"'; then
          ok "web app reaches the backend"
        else
          bad "web app does not reach the backend"
        fi
        if public --fail -o /dev/null "$(setting TRELLIS_APP_ORIGIN)/api/health"; then
          ok "web app answers at its public address"
        else
          bad "no answer from $(setting TRELLIS_APP_ORIGIN)/api/health"
        fi
        ;;
    esac
    ;;
esac

# Applied changesets against the changesets inside the running image.
expected=$(compose exec -T backend sh -c \
  'cat $(find /app/BOOT-INF/classes/db/changelog/schema -name "*.sql") | grep -c "^--changeset "' \
  | tr -d '\r')
applied=$(sql "select count(*) from databasechangelog")
locked=$(sql "select count(*) from databasechangeloglock where locked")
if [ -n "$expected" ] && [ "${applied:-0}" -ge "$expected" ] && [ "$locked" = 0 ]; then
  ok "migrations: $applied applied, $expected in this image, not locked"
else
  bad "migrations: ${applied:-?} applied, ${expected:-?} in this image, locks ${locked:-?}"
fi

# The event path. Kafka's tools start a JVM inside the broker's memory limit, so give them little.
kafka() {
  tool=$1
  shift
  compose exec -T -e KAFKA_HEAP_OPTS=-Xmx96m kafka "/opt/kafka/bin/$tool" \
    --bootstrap-server kafka:29092 "$@" 2>/dev/null
}

groups=$(kafka kafka-consumer-groups.sh --describe --all-groups --state)
# group, then what users lose while it has no member.
member() {
  count=$(printf '%s\n' "$groups" | awk -v g="$1" '$1 == g { print $NF }')
  if [ "${count:-0}" -gt 0 ] 2>/dev/null; then
    ok "consumer $1"
  else
    bad "consumer $1 has no member: $2"
  fi
}
# A worker too big for the server may be left out, but only by name. The embedding worker holds the
# groups of both its consumers.
model_member() {
  case " $(setting TRELLIS_SMOKE_WORKERS_OFF) " in
    *" embedding "*) echo "warn  $1 is off on purpose: $2" ;;
    *) member "$1" "$2 (add it to COMPOSE_PROFILES)" ;;
  esac
}
if [ -z "$groups" ]; then
  bad "the broker does not answer, or nothing consumes from it: no event is delivered"
else
  ok "broker reachable"
  member trellis.notification-inbox-delivery "notifications never reach an inbox"
  member trellis.learning-content-practice-study-day "practice does not count towards study days"
  if [ "$(setting TRELLIS_FEATURE_VIDEO_TRANSCRIPTS)" = true ]; then
    member video-transcript "every new video waits for its transcript forever"
    member video-translation "translations are never answered"
    member transcript-readings "furigana and pinyin never appear"
    model_member video-public-sort "no video is ever listed publicly"
    model_member word-topics "saved words get no topic"
  fi
fi

# Dead letters from the start (or the acknowledged offset) to the end offset of each partition.
offsets() { kafka kafka-get-offsets.sh --topic '.*\.dlq' --time "$1" | tr -d '\r'; }
latest=$(offsets -1)
earliest=$(offsets -2)
accepted=$(sed -n 's/^ *"\(.*\.dlq\):\([0-9]*\)": *\([0-9]*\),*$/\1:\2:\3/p' "$DLQ_ACK" 2>/dev/null)
if [ -n "$latest" ] && [ -n "$earliest" ]; then
  counted=$({ printf '%s\n' "$earliest"; echo --; printf '%s\n' "$accepted"; echo --
    printf '%s\n' "$latest"; } | awk -F: '
    $0 == "--" { part++; next }
    NF < 3 { next }
    part == 0 { start[$1 ":" $2] = $3; next }
    part == 1 { ack[$1 ":" $2] = $3; next }
    {
      key = $1 ":" $2
      from = start[key] + 0
      # An accepted offset beyond the end means the topic was created again.
      if (key in ack && ack[key] + 0 <= $3 + 0 && ack[key] + 0 > from) { old[$1] += ack[key] - from; from = ack[key] + 0 }
      if ($3 + 0 > from) new[$1] += $3 - from
    }
    END {
      for (t in new) printf "new %s=%d\n", t, new[t]
      for (t in old) printf "old %s=%d\n", t, old[t]
    }')
  dead=$(printf '%s\n' "$counted" | sed -n 's/^new //p' | tr '\n' ' ')
  known=$(printf '%s\n' "$counted" | sed -n 's/^old //p' | tr '\n' ' ')
  [ -z "$known" ] || warn "acknowledged dead letters: $known"
  if [ -z "$dead" ]; then
    ok "no new dead letters"
  else
    bad "dead letters: $dead"
  fi
else
  bad "cannot read the dead-letter topics"
fi
# How long learners wait: a worker that is stuck or slow still reports healthy.
if [ "$(setting TRELLIS_FEATURE_VIDEO_TRANSCRIPTS)" = true ]; then
  for pair in transcript:video_transcript translation:video_translation_request; do
    kind=${pair%%:*}
    table=${pair#*:}
    # Seconds the oldest unanswered request has waited, the slowest of the last five answers of the
    # past day, and how many those are.
    waits=$(sql "select coalesce((select extract(epoch from now() - min(requested_at))::int
          from $table where status = 'PENDING'), 0) || ' ' || coalesce(max(seconds), 0) || ' ' || count(*)
        from (select extract(epoch from completed_at - requested_at)::int as seconds from $table
          where status <> 'PENDING' and completed_at >= requested_at
            and completed_at > now() - interval '24 hours'
          order by completed_at desc limit 5) recent")
    read -r oldest slowest answered <<EOW
$waits
EOW
    if [ -z "$answered" ]; then
      bad "cannot read the $kind requests"
    elif [ "$oldest" -gt 60 ]; then
      warn "a $kind request has been waiting ${oldest}s: is its worker stuck?"
    elif [ "$slowest" -gt 60 ]; then
      warn "a recent $kind request took ${slowest}s (slowest of the last $answered)"
    else
      ok "$kind requests: none waiting long, slowest of the last $answered took ${slowest}s"
    fi
  done
fi
failed=$(sql "select count(*) from outbox_event where status = 'FAILED'")
if [ "$failed" = 0 ]; then
  ok "no outbox row given up on"
else
  bad "outbox rows the broker refused: ${failed:-?}"
fi

if backup=$(compose exec -T backup trellis-backup status 2>&1); then
  ok "backup: $backup"
else
  bad "backup: $backup"
fi

# Account mail is set in the admin screens, so a new server has none yet.
case "$(sql "select count(*) from mail_setting")" in
  1) ok "mail server set" ;;
  0) warn "MAIL NOT SET UP: sign-up by email and password reset are off until an administrator sets it (Admin > Email)" ;;
  *) bad "cannot read the mail setting" ;;
esac

# Alerting: somewhere to send to, the rules loaded, nothing firing.
email_to=$(setting TRELLIS_ALERT_EMAIL_TO)
if [ -n "$email_to" ] && [ -z "$(setting TRELLIS_ALERT_SMTP_HOST)" ]; then
  warn "TRELLIS_ALERT_EMAIL_TO is set without TRELLIS_ALERT_SMTP_HOST: no alert is emailed"
  email_to=""
fi
if [ -n "$(setting TRELLIS_ALERT_WEBHOOK_URL)$email_to" ]; then
  ok "alert channel set"
else
  warn "NO ALERT CHANNEL: nobody hears about a failure; set TRELLIS_ALERT_WEBHOOK_URL, or TRELLIS_ALERT_EMAIL_TO with TRELLIS_ALERT_SMTP_*"
fi
if [ -z "$(setting TRELLIS_ALERT_HEARTBEAT_URL)" ]; then
  warn "no TRELLIS_ALERT_HEARTBEAT_URL: a dead server or broken alerting goes unnoticed"
fi
if [ -z "$(setting TRELLIS_BACKUP_HEARTBEAT_URL)" ]; then
  warn "no TRELLIS_BACKUP_HEARTBEAT_URL: a backup that stops running goes unnoticed"
fi
prometheus() { compose exec -T prometheus wget -q -O - "http://127.0.0.1:9090/api/v1/$1" 2>/dev/null; }
if prometheus 'rules?type=alert' | grep -q '"name":"Watchdog"'; then
  firing=$(prometheus alerts | tr '{' '\n' | sed -n 's/.*"alertname":"\([^"]*\)".*/\1/p' \
    | grep -v '^Watchdog$' | sort -u | tr '\n' ' ')
  if [ -z "$firing" ]; then
    ok "alert rules loaded, none pending or firing"
  else
    bad "alerts pending or firing: $firing"
  fi
else
  bad "Prometheus does not answer or has no alert rules"
fi
if compose exec -T alertmanager wget -q -O /dev/null http://127.0.0.1:9093/-/ready; then
  ok "Alertmanager ready"
else
  bad "Alertmanager does not answer"
fi

if [ "$failures" -eq 0 ]; then
  echo "smoke: passed"
else
  echo "smoke: $failures check(s) FAILED"
  exit 1
fi
