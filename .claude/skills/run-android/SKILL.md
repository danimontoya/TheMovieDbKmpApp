---
name: run-android
description: Compila la app Android, la instala en el emulador Pixel_10_Pro con la Android CLI, la arranca en frío, comprueba crashes y guarda una captura como evidencia. Usar tras cualquier cambio que afecte a la UI o al arranque de la app Android, y antes de abrir un PR con esos cambios.
---

# Ejecutar la app Android en el emulador

Paquete: `org.danieh.tmdb` · Activity: `org.danieh.tmdb.MainActivity` · AVD: `Pixel_10_Pro`.
`adb` no está en el PATH: escribir siempre la ruta completa `~/Library/Android/sdk/platform-tools/adb`
en cada comando (las variables de shell no persisten entre llamadas a Bash, y esa ruta es la que
está permitida en `.claude/settings.json`). `<serial>` es el que imprime el paso 2 (p. ej. `emulator-5554`);
si no, sacarlo de `~/Library/Android/sdk/platform-tools/adb devices`.

## Pasos

1. Compilar:
   ```bash
   ./gradlew :androidApp:assembleDebug
   ```
2. Arrancar el emulador (si ya está arrancado, la CLI lo indica y sigue):
   ```bash
   android emulator start Pixel_10_Pro
   ```
3. Arranque en frío: cerrar la app y limpiar el log de crashes. Sin esto, `android run`
   solo entrega el intent a la instancia ya abierta y no prueba nada.
   ```bash
   ~/Library/Android/sdk/platform-tools/adb -s <serial> shell am force-stop org.danieh.tmdb
   ~/Library/Android/sdk/platform-tools/adb -s <serial> logcat -c
   ```
4. Instalar y lanzar:
   ```bash
   android run --device=<serial> --apks=androidApp/build/outputs/apk/debug/androidApp-debug.apk
   ```
5. Comprobar tras ~6 s que el proceso sigue vivo y no hay crashes:
   ```bash
   ~/Library/Android/sdk/platform-tools/adb -s <serial> shell pidof org.danieh.tmdb   # debe imprimir un PID
   ~/Library/Android/sdk/platform-tools/adb -s <serial> logcat -d -b crash            # debe estar vacío
   ```
6. Captura como evidencia (en `build/`, ignorado por git):
   ```bash
   mkdir -p build/claude-evidence
   android screen capture --device=<serial> -o build/claude-evidence/<rama>-<pantalla>.png
   ```
   Abrir la captura con Read y comprobar que muestra lo esperado (la pantalla
   "Popular Movies" con datos en el arranque). Si el cambio toca otra pantalla,
   navegar hasta ella (`android screen resolve` / `android layout`) y capturarla también.

## Informe

Indicar en el PR: PID obtenido, log de crashes vacío o su contenido, y la ruta de
cada captura. Si algo falla, incluir el log de crashes y no dar la tarea por terminada.
