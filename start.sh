#!/usr/bin/env bash
set -eu
cd -- "$(dirname -- "$0")"
: "${DB_PASSWORD:?Укажите DB_PASSWORD для подключения к PostgreSQL}"
java -jar reservio-1.0.0.jar &
api=$!
unset DB_PASSWORD
HOSTNAME=127.0.0.1 PORT=3213 node web/server.js &
ui=$!
stop() {
    kill "$api" "$ui" 2>/dev/null || true
    wait "$api" "$ui" 2>/dev/null || true
}
trap stop EXIT
trap 'exit 130' INT TERM
wait -n "$api" "$ui"
