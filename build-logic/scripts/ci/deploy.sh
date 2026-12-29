#!/usr/bin/env bash
# Checks both modes of the production stack without starting it: the compose files, that the shared
# host publishes on the loopback address only, the Caddyfile in each mode and the nginx example.
# Needs Docker and openssl.
set -euo pipefail

deploy="$(cd "$(dirname "$0")/../../deploy" && pwd)"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# A value for every setting the compose files demand, and nothing else.
grep -ohE '\$\{TRELLIS_[A-Z0-9_]+:\?' "$deploy"/compose.*.yml | grep -oE 'TRELLIS_[A-Z0-9_]+' |
  sort -u | sed 's/$/=x/' >"$work/env"

config() { (cd "$deploy" && COMPOSE_FILE="$1" docker compose --env-file "$work/env" config "${@:2}"); }

config compose.prod.yml -q
published=$(COMPOSE_PROFILES=models,web config compose.prod.yml:compose.shared-host.yml)
all=$(grep -c 'published:' <<<"$published")
loopback=$(grep -c 'host_ip: 127.0.0.1' <<<"$published")
if [ "$all" != 2 ] || [ "$loopback" != 2 ]; then
  echo "shared host: expected 2 published ports, both on 127.0.0.1; got $all, $loopback on loopback" >&2
  exit 1
fi

caddy=$(sed -n 's|^    image: \(caddy:[^ ]*\)$|\1|p' "$deploy/compose.prod.yml")
validate() {
  docker run --rm -v "$deploy/Caddyfile:/etc/caddy/Caddyfile:ro" "$@" "$caddy" \
    caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile
}
validate -e TRELLIS_SITE_ADDRESS=api.example.test -e 'TRELLIS_ACME_OPTION=email owner@example.test' \
  -e TRELLIS_WEB_PROXY_CIDRS=192.0.2.0/24
validate -e TRELLIS_SITE_ADDRESS=:80 -e 'TRELLIS_WEB_PROXY_CIDRS=172.31.250.1/32 '

openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=example.test \
  -keyout "$work/privkey.pem" -out "$work/fullchain.pem" 2>/dev/null
# The version of the shared host this example is written for.
docker run --rm -v "$deploy/nginx/trellis.conf.example:/etc/nginx/conf.d/trellis.conf:ro" \
  -v "$work:/etc/letsencrypt/live/trellis:ro" \
  nginx:1.18-alpine@sha256:93baf2ec1bfefd04d29eb070900dd5d79b0f79863653453397e55a5b663a6cb1 nginx -t
