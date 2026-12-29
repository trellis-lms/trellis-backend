#!/usr/bin/env bash
# Checks both modes of the production stack without starting it: the compose files, that the shared
# host publishes on the loopback address only, the Caddyfile in each mode and the nginx example, whose
# redirects are also tried: they keep the path and write it to no log.
# Needs Docker and openssl.
set -euo pipefail

deploy="$(cd "$(dirname "$0")/../../deploy" && pwd)"
work=$(mktemp -d)
nginx=trellis-deploy-check-$$
trap 'docker rm -f "$nginx" >/dev/null 2>&1 || true; rm -rf "$work"' EXIT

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
docker run -d --name "$nginx" \
  -v "$deploy/nginx/trellis.conf.example:/etc/nginx/conf.d/trellis.conf:ro" \
  -v "$work:/etc/letsencrypt/live/trellis:ro" \
  nginx:1.18-alpine@sha256:93baf2ec1bfefd04d29eb070900dd5d79b0f79863653453397e55a5b663a6cb1 >/dev/null
docker exec "$nginx" nginx -t

# Status and target of a request to the throwaway server, by host name.
answer() {
  docker exec "$nginx" curl -sk -o /dev/null -w '%{http_code} %{redirect_url}' \
    --resolve "$2:80:127.0.0.1" --resolve "$2:443:127.0.0.1" "$1://$2/e/private-code?token=private"
}
redirects() {
  got=$(answer "$1" "$2")
  if [ "$got" != "301 https://$3/e/private-code?token=private" ]; then
    echo "nginx: $1://$2 answered '$got', expected a redirect to $3" >&2
    exit 1
  fi
}
sleep 1
redirects http www.app.example.test app.example.test
redirects https www.app.example.test app.example.test
redirects http app.example.test app.example.test
redirects http api.example.test api.example.test
# Nothing listens upstream here: the failed request must not be logged either.
answer https app.example.test >/dev/null
answer https api.example.test >/dev/null
if { docker logs "$nginx" 2>&1; docker exec "$nginx" cat /var/log/nginx/trellis.error.log; } |
  grep -q private; then
  echo "nginx wrote a request path to a log" >&2
  exit 1
fi
