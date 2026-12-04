# TheMovieDbKmpApp

App KMP + Compose Multiplatform (Android, iOS, Desktop, Wasm) sobre TheMovieDb.

## Módulos
- `domain`: modelos, interfaces de datasource y casos de uso.
- `network`: Ktor.
- `database`: Room (Android/iOS). Desktop y Web usan los datasources en memoria de `domain`.
- `composeApp`: librería KMP con la UI compartida, ViewModels y DI (`AppDIScope`). También genera el framework `ComposeApp` de iOS (`iosMain`/`MainViewController`).
- `androidApp`: app Android (`MainActivity`, `TheMovieDbApp`, manifest y `res/`).
- `desktopApp`: app de escritorio (Kotlin/JVM, `main.kt`, `compose.desktop {}`).
- `webApp`: app Wasm (`main.kt`, `index.html`).
- `iosApp`: proyecto Xcode (no es módulo Gradle).

## Convenciones
- DI con context parameters (estables desde Kotlin 2.4, no necesitan flag). No añadir Hilt ni Koin.
- Casos de uso como funciones con `context(...)`, no clases.
- Los ViewModels reciben lambdas y un `DispatcherProvider`.
- Errores con Arrow `Either`.
- Tests con fakes escritos a mano.

## Verificación
- `./scripts/verify.sh`: tests de desktop + builds Android (debug/release) y desktop. Se ejecuta solo al terminar cada turno si el turno cambió algo que no sea documentación, commits incluidos (hooks `UserPromptSubmit`/`Stop` en `.claude/settings.json`, script `.claude/hooks/verify-hook.sh`; máximo 3 reintentos).
- `./scripts/ci.sh`: `verify.sh` + compilación de Wasm e iOS. Es la "CI local" (no hay CI remota) y la ejecuta el hook `pre-push` (`scripts/git-hooks`, activado con `git config core.hooksPath scripts/git-hooks`).
- Cambios de UI o de arranque en Android: usar la skill `run-android` (emulador `Pixel_10_Pro`, captura como evidencia).
- Mostrar el resultado de la verificación al terminar.

## Flujo de trabajo
1. Tarea (normalmente un issue de GitHub) → rama `claude/<descripción-corta>` desde `main` actualizado (o worktree si hay otra tarea en curso).
2. Cambios pequeños con tests; proponer un plan y esperar OK antes de tocar varios módulos.
3. `./scripts/ci.sh` en verde y `run-android` si aplica.
4. `/code-review` sobre el diff y corregir lo que salga.
5. Commit, push de la rama y PR con `gh pr create` siguiendo `.github/pull_request_template.md`. El usuario revisa y hace el merge.

## Reglas
- Nunca commitear tokens ni claves. El token de TMDB se setea en `local.properties` (clave `tmdb.apiToken`, gitignored) o en la env var `TMDB_API_TOKEN`; una Gradle task en `network/build.gradle.kts` lo inyecta en build time como `TMDB_API_TOKEN` para `network/.../HttpClient.kt`. No leer ni mostrar `local.properties` ni el token.
- Commit y push permitidos solo en ramas `claude/*`, y abrir PR. Nunca commit ni push a `main`, nunca merge, nunca `--force`.
