---
name: network-service
description: Añade o modifica un endpoint de TMDB de punta a punta (modelo de dominio, método en NetworkService, modelo de red con toDomain(), KtorNetworkService) con sus tests con MockEngine y fakes escritos a mano. Usar siempre que se toque NetworkService, KtorNetworkService, network/.../model o sus tests.
---

# Trabajar en los servicios de red

Capas implicadas, de dentro afuera:

| Capa | Fichero |
|---|---|
| Modelo de dominio | `domain/src/commonMain/kotlin/org/danieh/tmdb/domain/model/<Modelo>.kt` |
| Contrato | `domain/src/commonMain/kotlin/org/danieh/tmdb/domain/NetworkService.kt` |
| Fake de dominio | `domain/src/commonTest/kotlin/org/danieh/tmdb/domain/NetworkServiceFake.kt` |
| Modelo de red | `network/src/commonMain/kotlin/org/danieh/tmdb/data/network/model/Network<Modelo>.kt` |
| Implementación | `network/src/commonMain/kotlin/org/danieh/tmdb/data/network/KtorNetworkService.kt` |
| Tests de red | `network/src/desktopTest/kotlin/org/danieh/tmdb/data/network/KtorNetworkService<Metodo>Test.kt` |

Reglas generales: sin comentarios en el código (ver CLAUDE.md), sin librerías nuevas, y nunca
leer ni tocar `local.properties` ni el token. La autenticación la añade el plugin de
`HttpClient.kt`; un endpoint nuevo no necesita cabeceras.

## 1. Dominio

1. Modelo en `domain/model`: `data class` con tipos de dominio (`LocalDate`, no `String`, para fechas).
   Si se usa en tests de otros módulos, añadir una función `any<Modelo>(...)` con valores por defecto,
   como `anyMovie` en `Movie.kt`.
2. Método en `NetworkService`: `suspend fun get<Algo>(<params>): Either<NetworkError, <Modelo>>`.
   No crear tipos de error nuevos salvo que el issue lo pida: `NetworkError.UnknownError` y
   `NetworkError.DeserializationError` cubren los casos actuales.
3. Añadir el override en `NetworkServiceFake` devolviendo `notImplemented()`; cada test sobreescribe
   solo lo que usa.
4. Si cambia la firma de un método existente, buscar todos sus usos (`grep -rn "<metodo>" --include='*.kt'`)
   en casos de uso, ViewModels, `AppDIScope` y `TestDIScope`.

## 2. Modelo de red

- `@Serializable data class Network<Modelo>` con `@SerialName("snake_case")` en **todos** los campos.
- Campos que TMDB puede devolver `null` u omitir → tipo nullable. El `Json` del cliente tiene
  `ignoreUnknownKeys = true`, así que solo se declaran los campos que se usan.
- Mapeo a dominio:
  - si puede fallar (fechas, enums), `fun Network<Modelo>.toDomain(): Either<Throwable, <Modelo>> = either { ... }`
    con `Either.catch { LocalDate.parse(fecha) }.bind()`;
  - si no puede fallar, devolver el modelo directamente;
  - los `toDomain()` de modelos anidados son `internal`.
- Límites o normalizaciones de la API (p. ej. `min(total_pages, 500)`) van en el `toDomain()`,
  como constante `internal const val` con nombre descriptivo.

## 3. KtorNetworkService

Seguir exactamente el patrón existente:

```kotlin
override suspend fun get<Algo>(<params>): Either<NetworkError, <Modelo>> {
    val response = client.safeGet("<ruta>?language=en-US&<params>")

    return when (response.status.value) {
        200 -> response.safeReceive<Network<Modelo>>()
            .flatMap { it.toDomain() }
            .mapLeft { NetworkError.DeserializationError }

        else -> NetworkError.UnknownError.left()
    }
}
```

- La ruta es relativa a `baseUrl` (`https://api.themoviedb.org/3/`), sin `/` inicial.
- Si `toDomain()` no devuelve `Either`, usar `.flatMap { it.toDomain().right() }` como en `getGenres`.
- No activar `expectSuccess`: el `when` sobre el status es el que decide el error.

## 4. Tests de red (`network/src/desktopTest`)

Un fichero por método, `KtorNetworkService<Metodo>Test`, con JUnit 4 (`org.junit.Test`,
`org.junit.Assert.assertEquals`), `runTest` y `@get:Rule val networkTestRule = KtorTestRule()`.
Casos mínimos:

| Caso | Cómo |
|---|---|
| 200 con JSON válido → modelo de dominio esperado | `serverWithResponse(200, json)`; JSON con la forma real de TMDB (copiar un ejemplo de la documentación y recortarlo). Si se repite, `private fun <algo>Json(...)` parametrizada. |
| Petición correcta (ruta y parámetros) | `onRequest = { captured = it.url }` y comprobar `encodedPath` / `parameters["..."]`. |
| Status distinto de 200 → `UnknownError` | `serverWithResponse(401)`. |
| JSON inválido → `DeserializationError` | `serverWithResponse(200, "BOOM!")`. |
| Campo que no se puede mapear (p. ej. fecha mal formada) → `DeserializationError` | Si el `toDomain()` puede fallar. |
| Límites y normalizaciones | Un test por regla (p. ej. `totalPages` acotado a 500). |

Nombres de test en backticks y sin comas ni puntos (los tests de `domain` compilan también a Native,
y se mantiene el mismo estilo en todos los módulos).

## 5. Casos de uso que lo consumen (`domain`)

- Función con `context(networkScope: NetworkScope, databaseScope: DatabaseScope)`, no clase.
- Tests en `domain/src/commonTest` con `NetworkScope(object : NetworkServiceFake() { override ... })`
  y `DatabaseScopeFake()`; limpiar en `@AfterTest`. Cubrir éxito (qué se guarda) y error (no se guarda nada).
- Si un ViewModel lo usa, recibe el caso de uso como lambda; añadirla en `AppDIScope` y `TestDIScope`.

## 6. Verificación

1. `./gradlew :network:desktopTest :domain:desktopTest` mientras se itera.
2. Comprobar que los tests nuevos se ejecutaron:
   `grep -ho 'testsuite name="[^"]*" tests="[0-9]*" skipped="[0-9]*" failures="[0-9]*"' network/build/test-results/desktopTest/*.xml`
3. `./scripts/ci.sh` antes del PR (incluye Wasm e iOS, donde también compila `network`).
4. Si el cambio llega a la UI, usar la skill `run-android`.
