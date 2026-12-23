#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Starts the Spot the Difference in the foreground (launchd supervises it:
# deploy/net.blantz.spot-the-difference.plist). Runs the jar next to this script (deployed: ~/ai-env/spot-the-difference)
# or build/libs (dev).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$(ls -1 "$DIR"/spot-the-difference-*.jar "$DIR"/build/libs/spot-the-difference-*.jar 2>/dev/null | head -1 || true)"
[[ -n "$JAR" ]] || { echo "No spot-the-difference jar next to $DIR or in build/libs" >&2; exit 1; }
mkdir -p "$DIR/logs"
[[ -e "$DIR/logs/spot-the-difference.log" ]] && mv "$DIR/logs/spot-the-difference.log" "$DIR/logs/spot-the-difference.log.last"
# A ceiling on the heap: without one Java takes a quarter of the machine (30 GB on defiant) as
# its limit, so a leak or a request built to use memory could grow that far beside the models.
# The most used in two weeks was 148 MB (cluster-build#47). At the ceiling the app stops and
# launchd starts it again, rather than carrying on after an OutOfMemoryError in some thread.
exec java -Xmx384m -XX:+ExitOnOutOfMemoryError -jar "$JAR" "$@" >"$DIR/logs/spot-the-difference.log" 2>&1 </dev/null
