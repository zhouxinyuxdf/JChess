#!/usr/bin/env bash
# Start the Xiangqi application (single JAR, embedded frontend).
# Uses application-production profile. Configure via application.properties or env.

set -e
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR"
JAR="$(dirname "$DIR")/xiangqi.jar"

if [[ ! -f "$JAR" ]]; then
  echo "Not found: $JAR. Run from the extracted distribution directory." >&2
  exit 1
fi

# Optional: use custom config file next to this script
CONFIG="$DIR/application.properties"
JAVA_OPTS="${JAVA_OPTS:--Xms256m -Xmx512m}"

if [[ -f "$CONFIG" ]]; then
  exec java $JAVA_OPTS -Dspring.config.additional-location="file:$CONFIG" -jar "$JAR" --spring.profiles.active=production
else
  exec java $JAVA_OPTS -jar "$JAR" --spring.profiles.active=production
fi
