#!/bin/sh
# trellis-backup init | run | loop | status | list | check | restore [snapshot]
# Runbook: docs/architecture/delivery.md, docs/guide/operations.md.
set -eu
set -o pipefail

STATE=/state
METRICS=/metrics
DUMP=trellis.dump
HOST=trellis
INTERVAL="${BACKUP_INTERVAL_SECONDS:-86400}"
RETRY_SECONDS="${BACKUP_RETRY_SECONDS:-900}"

log() { echo "$(date -u +%FT%TZ) $*"; }
fail() { log "ERROR: $*" >&2; exit 1; }

ping_heartbeat() {
  # ping_heartbeat "" | /fail. Never logs the URL, which is a credential.
  [ -n "${BACKUP_HEARTBEAT_URL:-}" ] || return 0
  wget -q -T 15 -O /dev/null "${BACKUP_HEARTBEAT_URL}$1" 2>/dev/null \
    || log "WARNING: the heartbeat could not be sent" >&2
}

# `current` mirrors the bucket; a picture deleted or replaced there moves to `removed/<day>` and is
# dropped after BACKUP_MEDIA_KEEP_REMOVED_DAYS, so erased pictures do not live on for ever.
copy_media() {
  [ -n "${BACKUP_MEDIA_BUCKET:-}" ] || return 0
  export RCLONE_CONFIG_SRC_TYPE=s3 RCLONE_CONFIG_SRC_PROVIDER=Other \
    RCLONE_CONFIG_SRC_ENDPOINT="$MEDIA_ENDPOINT" \
    RCLONE_CONFIG_SRC_ACCESS_KEY_ID="$MEDIA_ACCESS_KEY" \
    RCLONE_CONFIG_SRC_SECRET_ACCESS_KEY="$MEDIA_SECRET_KEY" \
    RCLONE_CONFIG_DST_TYPE=s3 RCLONE_CONFIG_DST_PROVIDER=Other \
    RCLONE_CONFIG_DST_ENDPOINT="$BACKUP_MEDIA_ENDPOINT" \
    RCLONE_CONFIG_DST_ACCESS_KEY_ID="$BACKUP_MEDIA_ACCESS_KEY" \
    RCLONE_CONFIG_DST_SECRET_ACCESS_KEY="$BACKUP_MEDIA_SECRET_KEY"
  copy="dst:$BACKUP_MEDIA_BUCKET"
  # An emptied or wrong source bucket must not empty the copy in one night.
  rclone --config /dev/null sync --s3-no-check-bucket --transfers 4 --max-delete 500 \
    --backup-dir "$copy/removed/$(date -u +%F)" "src:$MEDIA_BUCKET" "$copy/current" || return 1
  drop_removed "$copy/removed" || return 1
  log "media: copy is up to date"
}

drop_removed() {
  oldest=$(date -u -d "@$(($(date -u +%s) - ${BACKUP_MEDIA_KEEP_REMOVED_DAYS:-30} * 86400))" +%F)
  days=$(rclone --config /dev/null lsf --dirs-only "$1") || return 1
  for day in $days; do
    day=${day%/}
    [ "$(printf '%s\n%s\n' "$day" "$oldest" | sort | head -1)" = "$oldest" ] \
      || rclone --config /dev/null purge "$1/$day" || return 1
  done
}

backup_database() {
  # --stdin-from-command: a failed pg_dump makes no snapshot. -Z0 lets restic deduplicate.
  summary=$(restic backup --json --host "$HOST" --tag db --stdin-filename "$DUMP" \
    --stdin-from-command -- pg_dump --format=custom --compress=0 --no-owner) || return 1
  snapshot=$(printf '%s\n' "$summary" | sed -n 's/.*"snapshot_id":"\([0-9a-f]*\)".*/\1/p' | tail -1)
  [ -n "$snapshot" ] || { log "no snapshot id in restic's answer" >&2; return 1; }
  # Reads the dump back from the storage and through pg_restore: what is stored can be restored.
  restic dump "$snapshot" "/$DUMP" | pg_restore --file=/dev/null || return 1
  log "database: snapshot $snapshot stored and read back"
  restic forget --host "$HOST" --tag db --group-by host,tags --prune --quiet \
    --keep-daily "${BACKUP_KEEP_DAILY:-7}" --keep-weekly "${BACKUP_KEEP_WEEKLY:-4}" || return 1
  restic check --quiet || return 1
}

# The age from which the last good backup counts as old: one interval, a quarter of it and an hour.
deadline() { echo $(($1 + INTERVAL + INTERVAL / 4 + 3600)); }

# What the alerts read, through node_exporter. Before the first success the job has an hour.
write_metrics() {
  [ -d "$METRICS" ] || return 0
  [ -f "$STATE/since" ] || date -u +%s >"$STATE/since"
  if [ -f "$STATE/last_success" ]; then
    good=$(cat "$STATE/last_success")
    stale=$(deadline "$good")
  else
    good=0
    stale=$(($(cat "$STATE/since") + 3600))
  fi
  failed=0
  [ ! -f "$STATE/last_failure" ] || failed=1
  printf '%s %s\n' \
    trellis_backup_last_success_timestamp_seconds "$good" \
    trellis_backup_stale_after_timestamp_seconds "$stale" \
    trellis_backup_last_run_failed "$failed" >"$METRICS/backup.tmp"
  mv "$METRICS/backup.tmp" "$METRICS/backup.prom"
}

# Both parts are tried; either failing fails the run.
run_once() {
  exec 9>"$STATE/lock"
  flock -n 9 || fail "another backup is running"
  date -u +%s >"$STATE/last_attempt"
  ok=true
  backup_database || ok=false
  copy_media || ok=false
  flock -u 9
  if [ "$ok" = true ]; then
    date -u +%s >"$STATE/last_success"
    rm -f "$STATE/last_failure"
    write_metrics
    ping_heartbeat ""
    log "backup succeeded"
  else
    date -u +%s >"$STATE/last_failure"
    write_metrics
    ping_heartbeat /fail
    log "ERROR: backup failed" >&2
    return 1
  fi
}

age_of() { if [ -f "$STATE/$1" ]; then echo $(($(date -u +%s) - $(cat "$STATE/$1"))); fi; }

status() {
  age=$(age_of last_success)
  [ -n "$age" ] || fail "no successful backup yet"
  [ ! -f "$STATE/last_failure" ] || fail "the last backup failed; last good one ${age}s ago"
  [ "$age" -le "$(deadline 0)" ] || fail "the last good backup is ${age}s old"
  echo "last good backup ${age}s ago"
}

# Waits on the age of the last good backup, so restarting the container does not move the schedule.
loop() {
  trap 'exit 0' TERM INT
  while true; do
    write_metrics
    age=$(age_of last_success)
    tried=$(age_of last_attempt)
    if { [ -z "$age" ] || [ "$age" -ge "$INTERVAL" ]; } \
      && { [ ! -f "$STATE/last_failure" ] || [ -z "$tried" ] || [ "$tried" -ge "$RETRY_SECONDS" ]; }
    then
      # A child process, so that set -e still applies inside it.
      "$0" run || true
    fi
    sleep 30 &
    wait $!
  done
}

restore() {
  snapshot="${1:-latest}"
  relations=$(psql -X -At -v ON_ERROR_STOP=1 -c "select count(*) from pg_class c
    join pg_namespace n on n.oid = c.relnamespace
    where n.nspname not in ('pg_catalog', 'information_schema', 'pg_toast')") \
    || fail "cannot reach the target database"
  [ "$relations" = 0 ] || fail "the target database is not empty; restore only into a new one"
  file="$STATE/restore.dump"
  trap 'rm -f "$file"' EXIT
  restic dump --host "$HOST" --tag db "$snapshot" "/$DUMP" >"$file" \
    || fail "the snapshot could not be read; nothing was restored"
  # One transaction: the database is either complete or still empty.
  pg_restore --exit-on-error --single-transaction --no-owner --dbname "$PGDATABASE" "$file" \
    || fail "pg_restore failed; nothing was restored"
  psql -X -q -v ON_ERROR_STOP=1 -c 'ANALYZE'
  log "restored snapshot $snapshot"
}

case "${1:-}" in
  init) restic init ;;
  run) run_once ;;
  loop) loop ;;
  status) status ;;
  list) restic snapshots --host "$HOST" --tag db ;;
  check) restic check --read-data ;;
  restore) restore "${2:-latest}" ;;
  *) fail "usage: trellis-backup init | run | loop | status | list | check | restore [snapshot]" ;;
esac
