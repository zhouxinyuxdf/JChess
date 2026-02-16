#!/usr/bin/env bash
# Build the full application: frontend + backend (single JAR with embedded frontend).
# Run from project root. Requires: Node 18+, npm, Java 21, Maven 3.6+.

set -e
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

echo "== Building frontend (Vue/Vite) =="
cd frontend
npm ci
npm run build
cd "$ROOT"

echo "== Copying frontend dist to backend static =="
STATIC_DIR="$ROOT/backend/src/main/resources/static"
rm -rf "$STATIC_DIR"
mkdir -p "$STATIC_DIR"
cp -r frontend/dist/* "$STATIC_DIR"

echo "== Building backend (Spring Boot) =="
cd backend
mvn -q -DskipTests package
cd "$ROOT"

JAR="$ROOT/backend/target/xiangqi-1.0.0.jar"
if [[ -f "$JAR" ]]; then
  echo "== Build complete: $JAR =="
else
  echo "Build failed: JAR not found" >&2
  exit 1
fi
