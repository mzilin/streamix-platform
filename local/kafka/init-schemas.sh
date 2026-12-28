#!/bin/bash

set -e

SCHEMA_REGISTRY_URL="http://kafka-schema-registry:8081"
SCHEMAS_DIR="/schemas"

register_schema() {
  local subject=$1
  local file=$2

  jq -n --argjson schema "$(cat "$file")" '{"schemaType": "AVRO", "schema": ($schema | tostring)}' | \
    curl -s -f -X POST "${SCHEMA_REGISTRY_URL}/subjects/${subject}/versions" \
      -H "Content-Type: application/vnd.schemaregistry.v1+json" \
      -d @-
}

echo "Registering Avro schemas..."

register_schema "streamix.user.registered-value"         "$SCHEMAS_DIR/UserRegistered.avsc"
register_schema "streamix.user.email.verified-value"     "$SCHEMAS_DIR/UserEmailVerified.avsc"
register_schema "streamix.user.deletion.requested-value" "$SCHEMAS_DIR/UserDeletionRequested.avsc"
register_schema "streamix.user.deleted-value"            "$SCHEMAS_DIR/UserDeleted.avsc"

echo "Schema registration complete."
