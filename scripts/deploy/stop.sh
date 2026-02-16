#!/usr/bin/env bash
# Stop the Xiangqi application by finding the Java process and sending SIGTERM.

set -e
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$(dirname "$DIR")/xiangqi.jar"
JAR_ABS="$(cd "$(dirname "$JAR")" && pwd)/$(basename "$JAR")"

PID=$(pgrep -f "xiangqi\.jar" 2>/dev/null || true)
if [[ -z "$PID" ]]; then
  echo "No Xiangqi process found."
  exit 0
fi
echo "Stopping Xiangqi (PID $PID)..."
kill "$PID" 2>/dev/null || true
# Wait up to 15 seconds for graceful shutdown
for i in $(seq 1 15); do
  kill -0 "$PID" 2>/dev/null || { echo "Stopped."; exit 0; }
  sleep 1
done
kill -9 "$PID" 2>/dev/null || true
echo "Stopped (forced)."
