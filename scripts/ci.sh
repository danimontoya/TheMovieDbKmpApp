#!/usr/bin/env bash
# "CI local": verify.sh + compilación de Wasm e iOS (no hay CI remota).
# Lo ejecuta el hook pre-push (scripts/git-hooks/pre-push).
set -euo pipefail
cd "$(dirname "$0")/.."
./scripts/verify.sh
./gradlew :composeApp:compileKotlinWasmJs :webApp:compileKotlinWasmJs :composeApp:linkDebugFrameworkIosSimulatorArm64
