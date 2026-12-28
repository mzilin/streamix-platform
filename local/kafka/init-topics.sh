#!/bin/bash

set -e

BOOTSTRAP_SERVER="kafka:29092"

create_topic() {
  local topic=$1
  local partitions=$2
  local retention=$3

  /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --partitions "$partitions" \
    --replication-factor 1 \
    --config "retention.ms=$retention"
}

echo "Creating Kafka topics..."

create_topic "streamix.user.registered" 1 86400000
create_topic "streamix.user.registered.dlt" 1 86400000

create_topic "streamix.user.email.verified" 1 86400000
create_topic "streamix.user.email.verified.dlt" 1 86400000

create_topic "streamix.user.deletion.requested" 1 86400000
create_topic "streamix.user.deletion.requested.dlt" 1 86400000

create_topic "streamix.user.deleted" 1 86400000
create_topic "streamix.user.deleted.dlt" 1 86400000

echo "Kafka initialisation complete."