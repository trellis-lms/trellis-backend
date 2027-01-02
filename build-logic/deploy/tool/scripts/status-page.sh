#!/bin/sh
# Read only, for the tool's home and Server pages: status-page.sh <overview|server>.
# Reads ~/trellis/versions.env (never .env) and looks at trellis-* containers only.
# Kafka numbers come from Prometheus (kafka-exporter): the pages poll, and starting Kafka's Java tools
# that often would crowd the broker's memory limit.
prom() { docker exec trellis-prometheus-1 wget -qO- -T 8 "http://localhost:9090/api/v1/query?query=$1" 2>/dev/null; echo; }

echo @@mem
grep -E '^(MemTotal|MemAvailable|SwapTotal|SwapFree):' /proc/meminfo
echo @@disk
df -B1 --output=target,size,used,avail / | tail -n +2
echo @@cpu
nproc; cat /proc/loadavg; cut -d' ' -f1 /proc/uptime

case ${1:-} in
  server)
    echo @@stats
    ids=$(docker ps -q --filter name=^trellis-)
    # shellcheck disable=SC2086
    [ -z "$ids" ] || docker stats --no-stream --format '{{json .}}' $ids
    ;;
  overview)
    echo @@versions
    grep -E '^TRELLIS_(AI_|WEB_)?VERSION=' "$HOME/trellis/versions.env"
    echo @@containers
    docker ps -a --filter name=^trellis- --format '{{.Label "com.docker.compose.service"}}|{{.State}}|{{.Status}}'
    echo @@brokers
    prom 'kafka_brokers'
    echo @@lag
    # sum by (consumergroup) (clamp_min(kafka_consumergroup_lag, 0))
    prom 'sum%20by%20(consumergroup)%20(clamp_min(kafka_consumergroup_lag%2C0))'
    echo @@dlq
    # sum by (topic) (current_offset - oldest_offset), topics ending in .dlq
    prom 'sum%20by%20(topic)%20(kafka_topic_partition_current_offset%7Btopic%3D~%22.%2B%5B.%5Ddlq%22%7D%20-%20kafka_topic_partition_oldest_offset)'
    ;;
esac
