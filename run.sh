#!/bin/bash
# Starts the Spot the Difference in the foreground (launchd supervises it:
# deploy/com.lantz.spot-the-difference.plist). Runs the jar next to this script (deployed: ~/ai-env/spot-the-difference)
# or build/libs (dev).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$(ls -1 "$DIR"/spot-the-difference-*.jar "$DIR"/build/libs/spot-the-difference-*.jar 2>/dev/null | head -1 || true)"
[[ -n "$JAR" ]] || { echo "No spot-the-difference jar next to $DIR or in build/libs" >&2; exit 1; }
mkdir -p "$DIR/logs"
[[ -e "$DIR/logs/spot-the-difference.log" ]] && mv "$DIR/logs/spot-the-difference.log" "$DIR/logs/spot-the-difference.log.last"
exec java -jar "$JAR" "$@" >"$DIR/logs/spot-the-difference.log" 2>&1 </dev/null
