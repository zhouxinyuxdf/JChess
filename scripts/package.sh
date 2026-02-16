#!/usr/bin/env bash
# Create distribution archives for Mac and Linux.
# Run after scripts/build.sh. Produces dist/jc-xiangqi-{macos,linux}-<version>.tar.gz

set -e
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="${1:-1.0.0}"
DIST_DIR="$ROOT/dist"
STAGING="$DIST_DIR/staging"
JAR="$ROOT/backend/target/xiangqi-${VERSION}.jar"

if [[ ! -f "$JAR" ]]; then
  echo "Run scripts/build.sh first to build the JAR." >&2
  exit 1
fi

mkdir -p "$DIST_DIR"
rm -rf "$STAGING"
mkdir -p "$STAGING"

echo "== Preparing distribution content =="
cp "$JAR" "$STAGING/xiangqi.jar"
cp -r "$ROOT/scripts/deploy" "$STAGING/"

# DB: schema and migrations under deploy/db/
mkdir -p "$STAGING/deploy/db"
cp "$ROOT/backend/src/main/resources/db/schema.sql" "$STAGING/deploy/db/"
if [[ -d "$ROOT/backend/src/main/resources/db/migration" ]]; then
  mkdir -p "$STAGING/deploy/db/migration"
  cp "$ROOT/backend/src/main/resources/db/migration/"*.sql "$STAGING/deploy/db/migration/" 2>/dev/null || true
fi

# Engine: package backend/engine into deploy/engine (e.g. Pikafish binary)
if [[ -d "$ROOT/backend/engine" ]]; then
  mkdir -p "$STAGING/deploy/engine"
  cp -r "$ROOT/backend/engine/"* "$STAGING/deploy/engine/" 2>/dev/null || true
fi

echo "== Creating macOS archive =="
MAC_NAME="jc-xiangqi-macos-${VERSION}"
rm -rf "$DIST_DIR/$MAC_NAME" "$DIST_DIR/$MAC_NAME.tar.gz"
cp -r "$STAGING" "$DIST_DIR/$MAC_NAME"
cd "$DIST_DIR"
tar czf "$MAC_NAME.tar.gz" "$MAC_NAME"
rm -rf "$MAC_NAME"
echo "  $DIST_DIR/$MAC_NAME.tar.gz"

echo "== Creating Linux archive =="
LINUX_NAME="jc-xiangqi-linux-${VERSION}"
rm -rf "$DIST_DIR/$LINUX_NAME" "$DIST_DIR/$LINUX_NAME.tar.gz"
cp -r "$STAGING" "$DIST_DIR/$LINUX_NAME"
tar czf "$LINUX_NAME.tar.gz" "$LINUX_NAME"
rm -rf "$LINUX_NAME"
echo "  $DIST_DIR/$LINUX_NAME.tar.gz"

rm -rf "$STAGING"
echo "== Done. Upload dist/*.tar.gz to target machines and follow docs/11.deployment.md =="
