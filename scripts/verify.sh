#!/usr/bin/env bash
# Verificación rápida antes de dar una tarea por terminada.
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew :domain:desktopTest :network:desktopTest :composeApp:desktopTest :androidApp:assembleDebug :androidApp:assembleRelease :desktopApp:assemble
