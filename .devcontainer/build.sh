#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ ${1:-} != --api-only ]]; then
  (cd HealthcareAppFE && npm ci --no-fund --no-audit)
fi
bash mvnw -B -ntp clean verify
# Publish a complete jar only after tests pass. Maven clean cannot delete the running copy.
mkdir -p .clinic-dev
cp target/healthcare-system-*.jar .clinic-dev/next.jar
mv .clinic-dev/{next,api}.jar
