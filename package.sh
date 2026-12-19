#!/usr/bin/env bash
# Из корня проекта: bash package.sh /путь/к/новой/папке
set -eu
: "${1:?Укажите новую папку для установочного комплекта}"
mkdir -- "$1"
out=$(cd -- "$1" && pwd)
cd -- "$(dirname -- "$0")"
(cd backend && ./mvnw -B clean package)
(cd frontend && npm ci --no-fund --no-audit && npm run typecheck && npm run build)
cp backend/target/reservio-1.0.0.jar start.sh compose.yaml README.md "$out/"
cp -R frontend/.next/standalone "$out/web"
cp -R frontend/.next/static "$out/web/.next/static"
