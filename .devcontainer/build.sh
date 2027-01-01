#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
(
  cd HealthcareAppFE
  npm ci
  VITE_API_BASE_URL='' npm run build
)
bash mvnw -B -ntp -Ppreview clean package -DskipTests
