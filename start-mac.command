#!/bin/bash
# Sajjilha — local start on macOS (double-click in Finder) or Linux (./start-mac.command).
cd "$(dirname "$0")" || exit 1
echo "==== Sajjilha - local start ===="
if ! command -v docker >/dev/null 2>&1; then
  echo "[X] Docker is not installed. Install Docker Desktop first: https://www.docker.com/products/docker-desktop/"
  read -r -p "Press Enter to close"; exit 1
fi
if ! docker info >/dev/null 2>&1; then
  echo "[X] Docker Desktop is not running. Open it, wait for \"Engine running\", then run this file again."
  read -r -p "Press Enter to close"; exit 1
fi
if [ ! -f .env ]; then
  echo "Creating .env with new random secrets for this computer only..."
  rnd() { LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c "$1"; }
  sed -e "s|^SAJJILHA_DB_PASSWORD=.*|SAJJILHA_DB_PASSWORD=$(rnd 40)|" \
      -e "s|^SAJJILHA_JWT_SECRET=.*|SAJJILHA_JWT_SECRET=$(rnd 64)|" \
      -e "s|^SAJJILHA_COOKIE_SECURE=.*|SAJJILHA_COOKIE_SECURE=false|" \
      -e "s|^SAJJILHA_PUBLIC_URL=.*|SAJJILHA_PUBLIC_URL=http://localhost:8080|" .env.example > .env
  chmod 600 .env
fi
echo "Building and starting (the first time takes several minutes)..."
echo "When you see \"Started SajjilhaApplication\", open: http://localhost:8080   (stop: Ctrl+C)"
( for _ in $(seq 1 600); do
    if curl -fsS http://localhost:8080/actuator/health >/dev/null 2>&1; then
      (open http://localhost:8080 2>/dev/null || xdg-open http://localhost:8080 2>/dev/null) ; break
    fi; sleep 3; done ) &
docker compose up --build
