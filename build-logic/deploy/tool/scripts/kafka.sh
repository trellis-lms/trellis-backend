#!/bin/sh
# kafka.sh                  topics, consumer group lag, dead letters (read only)
# kafka.sh dlq-ack "<why>"  accept the dead letters there now; smoke.sh then fails only on newer ones
# The small heap keeps the CLI inside the broker's limit.
. "$(dirname "$0")/lib.sh"
k() { tool=$1; shift; compose exec -T -e KAFKA_HEAP_OPTS=-Xmx128m kafka "/opt/kafka/bin/$tool" --bootstrap-server localhost:29092 "$@"; }
if [ "${1:-}" = dlq-ack ]; then
  note=${2:?why these dead letters are accepted}
  ACK=$BASE/state/dlq-ack.json
  ends=$(k kafka-get-offsets.sh --topic '.*\.dlq' --time -1 | tr -d '\r')
  [ -n "$ends" ] || die "không đọc được offset của các topic .dlq"
  printf '%s\n' "$ends" | python3 -I -c '
import datetime, json, sys

offsets = {}
for line in sys.stdin:
    topic, partition, offset = line.strip().split(":")
    offsets[f"{topic}:{partition}"] = int(offset)
now = datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds")
json.dump({"acknowledged_at": now, "note": sys.argv[1], "offsets": offsets}, sys.stdout, indent=1)
' "$note" >"$ACK.tmp"
  mv "$ACK.tmp" "$ACK"
  say "Đã ghi $ACK"
  exit 0
fi
say "Topic"
k kafka-topics.sh --list
say "Consumer group (cột LAG = còn chờ)"
k kafka-consumer-groups.sh --describe --all-groups
say "Dead-letter: số message đang nằm trong từng topic .dlq"
offsets() { k kafka-get-offsets.sh --topic '.*\.dlq' --time "$1" | sed "s/^/$2:/"; }
{ offsets -2 E; offsets -1 L; } |
  awk -F: '{ if ($1 == "E") n[$2] -= $4; else n[$2] += $4 } END { for (t in n) print n[t], t }' | sort -k1,1nr -k2
