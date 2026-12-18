#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Checks and builds the Spot the Difference (Java + frontend), copies run.sh to
# ~/ai-env/spot-the-difference; cluster-build/ops/activate.sh puts the jar there (keeping the previous releases),
# restarts it and smoke-tests it (a failure rolls back). SKIP_CHECKS=1 skips the checks. Any failed step
# stops the script.
set -euo pipefail

# --rollback: the previous release, restarted and smoke-tested; --list: the releases kept.
case "${1:-}" in --rollback | --list) exec "$(dirname "$0")/../cluster-build/ops/activate.sh" spot-the-difference "$1" ;; esac
GIT="$(cd "$(dirname "$0")/.." && pwd)"
APP_HOME="$HOME/ai-env/spot-the-difference"

cd "$GIT/cluster-build"
[[ "${SKIP_CHECKS:-0}" == 1 ]] || ./check-all.sh spot-the-difference
./gradlew :spot-the-difference:clean :spot-the-difference:bootJar
mkdir -p "$APP_HOME"
cp "$GIT/spot-the-difference/run.sh" "$APP_HOME/"
"$GIT/cluster-build/ops/activate.sh" spot-the-difference "$GIT"/spot-the-difference/build/libs/spot-the-difference-*.jar
