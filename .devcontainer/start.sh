#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
port=${CLINIC_WEB_PORT:-9095}
api_port=${CLINIC_API_PORT:-9096}
jar=.clinic-dev/api.jar
if [[ ! -f "$jar" || ! -x HealthcareAppFE/node_modules/.bin/vite ]]; then
  bash .devcontainer/build.sh
fi
if [[ -n "${CODESPACE_NAME:-}" ]]; then
  domain=${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:-app.github.dev}
  export CLINIC_WEB_HOST="${CODESPACE_NAME}-${port}.${domain}"
fi
export APP_CORS_ALLOWED_ORIGINS="http://localhost:$port,http://127.0.0.1:$port${CLINIC_WEB_HOST:+,https://$CLINIC_WEB_HOST}"
export CLINIC_API_URL="http://127.0.0.1:$api_port"
export VITE_API_BASE_URL=''
cleanup() {
  if [[ -n ${web:-} ]]; then kill "$web" 2>/dev/null || true; fi
  if [[ -n ${api:-} ]]; then kill "$api" 2>/dev/null || true; fi
}
trap cleanup EXIT
trap 'exit 0' INT TERM
start_api() {
  revision=$(stat -c '%i' "$jar")
  java -jar "$jar" --spring.profiles.active=demo --server.port="$api_port" \
    --server.address=127.0.0.1 --spring.datasource.url=jdbc:h2:mem:clinic_dev \
    --spring.datasource.username=sa --spring.datasource.password= --spring.flyway.enabled=false &
  api=$!
  for _ in {1..120}; do
    kill -0 "$api" || return 1
    if curl -fs "$CLINIC_API_URL/api/health" | grep -q 'Healthcare System Backend is Running'; then
      echo "Clinic API ready"
      return
    fi
    sleep 1
  done
  echo "API startup timed out" >&2
  exit 1
}
start_api
(cd HealthcareAppFE && exec node node_modules/vite/bin/vite.js --host "${CLINIC_BIND:-127.0.0.1}" --port "$port" --strictPort) &
web=$!
while sleep 1; do
  kill -0 "$web" || exit 1
  kill -0 "$api" || exit 1
  if [[ $(stat -c '%i' "$jar") != "$revision" ]]; then
    kill "$api"
    wait "$api" || true
    start_api
  fi
done
