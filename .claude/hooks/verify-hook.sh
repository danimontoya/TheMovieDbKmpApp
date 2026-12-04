#!/usr/bin/env bash
# Hook de verificación de Claude Code.
#   verify-hook.sh start  -> UserPromptSubmit: guarda la huella del repo al empezar el turno.
#   verify-hook.sh stop   -> Stop: si el repo cambió durante el turno (commits incluidos),
#                            ejecuta verify.sh; si falla, exit 2 y Claude sigue trabajando.
# Máximo MAX_ATTEMPTS bloqueos seguidos; después avisa al usuario y deja terminar.
set -uo pipefail
MAX_ATTEMPTS=3
mode="${1:-stop}"
input="$(cat)"
session="$(printf '%s' "$input" | jq -r '.session_id // "default"')"
state="${TMPDIR:-/tmp}/claude-verify-hook/$session"
mkdir -p "$state"
cd "${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel)}"

# Todo salvo documentación y configuración de Claude/GitHub.
pathspec=(. ':(exclude)*.md' ':(exclude).claude' ':(exclude).github')
fingerprint() {
  {
    git rev-parse HEAD
    git diff HEAD -- "${pathspec[@]}"
    git ls-files -o --exclude-standard -z -- "${pathspec[@]}" | xargs -0 shasum 2>/dev/null
  } | shasum | cut -d' ' -f1
}

now="$(fingerprint)"
if [[ "$mode" == "start" ]]; then
  echo "$now" > "$state/fingerprint"
  echo 0 > "$state/attempts"
  exit 0
fi

# Sin cambios relevantes durante el turno: nada que verificar.
if [[ -f "$state/fingerprint" && "$(cat "$state/fingerprint")" == "$now" ]]; then
  echo 0 > "$state/attempts"
  exit 0
fi

if out="$(./scripts/verify.sh 2>&1)"; then
  echo "$now" > "$state/fingerprint"
  echo 0 > "$state/attempts"
  exit 0
fi

attempts=$(( $(cat "$state/attempts" 2>/dev/null || echo 0) + 1 ))
echo "$attempts" > "$state/attempts"
errors="$(echo "$out" | grep -E '^e: |FAILED|What went wrong|Exception|error:' | head -40)"
if (( attempts > MAX_ATTEMPTS )); then
  jq -n --arg m "verify.sh sigue fallando tras $MAX_ATTEMPTS intentos de Claude. Revisa el build." \
    '{systemMessage: $m}'
  exit 0
fi
{
  echo "verify.sh ha fallado (intento $attempts/$MAX_ATTEMPTS). Corrígelo antes de terminar:"
  echo "$errors"
} >&2
exit 2
