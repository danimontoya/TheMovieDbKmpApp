#!/usr/bin/env bash
# Hook PreToolUse (Bash) de Claude Code.
# Bloquea `git commit` y `git push` si la rama actual no es `claude/*`.
# Las reglas deny de settings.json filtran por patrón de texto; esto mira la rama real.
set -uo pipefail
input="$(cat)"
cmd="$(printf '%s' "$input" | jq -r '.tool_input.command // ""')"
cwd="$(printf '%s' "$input" | jq -r '.cwd // ""')"

# ¿Invoca git commit/push (también con -C, -c, en cadenas con && o ;)?
if ! printf '%s' "$cmd" | grep -Eq '(^|[;&|(` ])git( +-[^ ]+( +[^- ][^ ]*)?)* +(commit|push)\b'; then
  exit 0
fi

branch="$(git -C "${cwd:-${CLAUDE_PROJECT_DIR:-.}}" branch --show-current 2>/dev/null || true)"
if [[ "$branch" == claude/* ]]; then
  exit 0
fi

jq -n --arg b "${branch:-<detached o desconocida>}" '{
  hookSpecificOutput: {
    hookEventName: "PreToolUse",
    permissionDecision: "deny",
    permissionDecisionReason: ("Commit y push solo en ramas claude/*. Rama actual: " + $b + ". Crea una con git switch -c claude/<descripción>.")
  }
}'
exit 0
