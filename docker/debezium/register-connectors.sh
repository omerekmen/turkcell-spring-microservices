#!/usr/bin/env bash
# Registers (or updates) the Debezium outbox connectors on Kafka Connect.
# Run AFTER `docker compose up` and after the services have created their outbox_events tables.
#   ./register-connectors.sh
set -euo pipefail

CONNECT_URL="${CONNECT_URL:-http://localhost:8083}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "Waiting for Kafka Connect at ${CONNECT_URL} ..."
until curl -sf "${CONNECT_URL}/" >/dev/null; do
  sleep 2
done
echo "Kafka Connect is up."

for connector in order product payment; do
  file="${SCRIPT_DIR}/${connector}-outbox-connector.json"
  name="$(python3 -c "import json,sys;print(json.load(open('${file}'))['name'])")"
  echo "Registering ${name} ..."
  # PUT is idempotent: creates or updates the connector config.
  curl -sf -X PUT \
    -H "Content-Type: application/json" \
    --data "$(python3 -c "import json;print(json.dumps(json.load(open('${file}'))['config']))")" \
    "${CONNECT_URL}/connectors/${name}/config" >/dev/null
  echo "  -> ${name} registered."
done

echo
echo "Connector status:"
curl -sf "${CONNECT_URL}/connectors?expand=status" | python3 -m json.tool || true
