#!/bin/sh
set -eu

if [ -n "${RAILWAY_ENVIRONMENT_ID:-}" ] && [ -z "${RAILWAY_VOLUME_MOUNT_PATH:-}" ]; then
    printf '%s\n' 'Monta un volumen persistente para iniciar SmartVolt en Railway.' >&2
    exit 1
fi

if [ -z "${SMARTVOLT_DB:-}" ]; then
    directorio="${RAILWAY_VOLUME_MOUNT_PATH:-/app/data}"
    mkdir -p "$directorio"
    export SMARTVOLT_DB="jdbc:h2:file:$directorio/smartvolt"
fi

exec java -XX:MaxRAMPercentage=55 -jar app.jar
