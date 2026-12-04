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
- Ejecutar `./scripts/verify.sh` antes de dar una tarea por terminada y mostrar el resultado.
- iOS y Wasm no están cubiertos por el script: avisar si un cambio les afecta.

## Reglas
- Nunca commitear tokens ni claves. El token de TMDB se setea en `local.properties` (clave `tmdb.apiToken`, gitignored) o en la env var `TMDB_API_TOKEN`; una Gradle task en `network/build.gradle.kts` lo inyecta en build time como `TMDB_API_TOKEN` para `network/.../HttpClient.kt`.
- No hacer commit, push ni merge sin que lo pida.
- Cambios pequeños; proponer un plan antes de tocar varios módulos.
