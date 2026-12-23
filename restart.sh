#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Restarts the Spot the Difference (launchd daemon net.blantz.spot-the-difference) and waits for its
# health endpoint.
exec "$(dirname "$0")/../cluster-build/ops/restart-service.sh" net.blantz.spot-the-difference \
  http://localhost:8094/actuator/health 'spot-the-difference-.*\.jar'
