#!/bin/sh
set -eu
task_root=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
task_build=$(mktemp -d)
trap 'rm -rf "$task_build"' EXIT HUP INT TERM
javac -d "$task_build" \
  "$task_root/src/org/trillionnium/hepta/background/PublicProfileMonitorCadence.java" \
  "$task_root/tests/monitor265/PublicProfileMonitorCadence265Test.java"
java -cp "$task_build" org.trillionnium.hepta.background.PublicProfileMonitorCadence265Test
