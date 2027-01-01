#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${CODESPACE_NAME:-}" ]]; then
  domain=${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:-app.github.dev}
  export APP_CORS_ALLOWED_ORIGINS="https://${CODESPACE_NAME}-9095.${domain}"
fi
exec java -jar target/clinic-preview.jar "$@"
