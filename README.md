# JuntosLauncher

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Alto%20Contraste-0061A4?style=for-the-badge&logo=materialdesign&logoColor=white)
![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Versión](https://img.shields.io/badge/Versión-v0.3.0%20·%20Fase%203%20Completada-2E7D32?style=for-the-badge)
![Licencia MIT](https://img.shields.io/badge/Licencia-MIT-F59E0B?style=for-the-badge)

**JuntosLauncher** es una aplicación lanzadora (*Home Launcher*) para Android diseñada específicamente para **personas mayores**, con interfaz de alto contraste, botones grandes, arquitectura **100 % local** (sin nube, sin cuentas externas y sin IA externa) y un panel de administración protegido por PIN para familiares o cuidadores.

---

## Motivación e idea del proyecto

Los lanzadores convencionales de Android suelen estar llenos de iconos pequeños, carpetas, notificaciones y gestos complejos que generan frustración o errores accidentales en adultos mayores.

**JuntosLauncher** sustituye la pantalla de inicio del sistema por un entorno predecible, legible y tranquilo, pensado especialmente para funcionar en una tablet **RUSHAR M623-EEA (10.6", Android 16, 4G LTE, Wi-Fi y Google Play)** y adaptable también a teléfonos Android en orientación vertical u horizontal.

---

## Características actuales (`v0.3.0`)

- **Pantalla de inicio del sistema (`HOME`):**
  - Configurada mediante `intent-filter` (`MAIN`, `HOME`, `DEFAULT`) y `launchMode="singleTask"`.
  - Bloqueo del botón físico/gestual *Atrás* en la pantalla principal (`BackHandler`) para evitar salidas accidentales del lanzador.
  - Diseño **100 % adaptativo** (`BoxWithConstraints`): cuadrícula de `2x3` en vertical y distribución dividida con cuadrícula `3x2` en horizontal/tablet, sin scroll accidental.
- **Cabecera informativa en tiempo real:**
  - Reloj grande, fecha completa en español y franja horaria automática (*POR LA MAÑANA / POR LA TARDE / POR LA NOCHE*).
  - Nivel de batería y estado de carga en tiempo real escuchando `Intent.ACTION_BATTERY_CHANGED` con limpieza segura mediante `DisposableEffect`.
- **Contactos favoritos editables y llamada dual:**
  - Hasta **3 contactos favoritos** en la parte superior de Inicio (por defecto: **Ana** · *Hija*, **Mirella** · *Hija* y **Enfermero** · *Médico*, editables en cualquier momento desde Administración sin recompilar).
  - Al pulsar cualquier contacto (tanto en Inicio como en `LLAMAR` o por voz en `PREGUNTAR`), se abre un modal grande para elegir entre **Llamada normal** (`ACTION_DIAL`) o **Videollamada / chat por WhatsApp** (con prefijo `+34` y aviso controlado mediante `Toast` si WhatsApp no está instalado).
- **Sección `PREGUNTAR` (100 % local, sin IA externa):**
  - Reconocimiento de voz nativo en español (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) + botones de acceso rápido.
  - Motor local por palabras clave (hora actual, fecha, consulta de próximas medicinas si están activadas y acceso directo a llamar/videollamar a contactos guardados).
  - Lectura automática de las respuestas en voz alta mediante `TextToSpeech` en español (`es-ES`).
- **Sección `RADIO`:**
  - Emisoras españolas conocidas precargadas por defecto (RNE Nacional, RNE Radio Clásica, RNE Radio 5, Cadena SER, Cadena Dial, Radiolé y COPE), totalmente editables desde Administración (añadir, editar, activar/desactivar o eliminar).
  - Controles grandes de reproducción (**PLAY · ESCUCHAR** / **STOP · DETENER**) y volumen (**BAJAR -** / **SUBIR +**), mensajes claros si no hay internet o falla una emisora, y liberación segura de `MediaPlayer` al salir.
- **Sección `MÁS COSAS` (aplicaciones y juegos aprobados):**
  - El administrador puede consultar las aplicaciones instaladas en el dispositivo y aprobar o retirar cuáles aparecen en `MÁS COSAS`.
  - Muestra las apps y juegos aprobados en una cuadrícula grande con su icono real y nombre, o un mensaje tranquilo si todavía no hay ninguno añadido.
- **Módulo de Recordatorios de Medicinas (opcional, desactivado por defecto):**
  - Interruptor maestro en Administración (`medicinesEnabled = false` por defecto); al desactivarlo cancela todas las alarmas programadas.
  - Alta, edición, activación individual y borrado de tomas persistidas en `SharedPreferences` (JSON nativo con `org.json`).
  - Programación con `AlarmManager` (comprobando `canScheduleExactAlarms()` en Android 12–16 con respaldo seguro mediante `setAndAllowWhileIdle`) y reprogramación tras reinicio (`BOOT_COMPLETED`).
  - Alerta a pantalla completa (`MedicineAlertActivity`) con lectura por voz (`TextToSpeech`), botón **"YA ME LA TOMÉ"** y botón **"RECORDAR EN 10 MINUTOS"**.
- **`CÁMARA` y `FOTOS`:**
  - Acceso directo a la cámara del sistema (`MediaStore.ACTION_IMAGE_CAPTURE`) y control de linterna LED (`CameraManager.setTorchMode`) con sincronización por `TorchCallback` y aviso si el dispositivo no tiene flash.
  - Visor sencillo de fotos con botones grandes de **ANTERIOR** y **SIGUIENTE**, álbum de ejemplo local y selector oficial del sistema (*Photo Picker*) para ver imágenes de la tablet sin permisos invasivos.
- **Panel de Administración y control dentro de la app (sin *Device Owner*):**
  - Acceso discreto manteniendo pulsado el reloj durante **3 segundos** o tocando el icono sutil del candado en la esquina superior derecha.
  - Permite cambiar el PIN (por defecto `1234`), verificar/establecer el lanzador predeterminado, usar **"Abrir Ajustes del sistema"**, gestionar contactos/favoritos, emisoras de radio, apps aprobadas y el módulo de medicinas.
  - **Sin *Device Owner*** y manteniendo la **barra superior de notificaciones del sistema por defecto** para no interferir ni provocar conflictos con otras aplicaciones o juegos.

---

## Capturas de pantalla

> Pequeña previsualización de la app en el emulador de Android Studio (perfil de tablet de 11").

### Vista vertical

| Pantalla principal | Diálogo de llamada / WhatsApp | Preguntar (Voz local) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home_portrait.png" alt="Inicio vertical" height="360" /> | <img src="docs/screenshots/contact_dialog.png" alt="Opciones de contacto" height="360" /> | <img src="docs/screenshots/ask_screen.png" alt="Pantalla Preguntar" height="360" /> |

| Radio | Más cosas | Administración (PIN) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/radio_screen.png" alt="Pantalla Radio" height="360" /> | <img src="docs/screenshots/more_apps_screen.png" alt="Pantalla Más cosas" height="360" /> | <img src="docs/screenshots/admin_screen.png" alt="Administración" height="360" /> |

### Vista horizontal

| Horizontal |
| :---: |
| <img src="docs/screenshots/home_landscape.png" alt="Inicio horizontal" width="680" /> |

---

## Tecnologías, arquitectura y estructura del proyecto

- **Lenguaje:** Kotlin
- **UI:** Jetpack Compose + Material 3 + `material-icons-extended`
- **Persistencia:** `SharedPreferences` + `org.json` (`JSONArray` / `JSONObject`), sin bases de datos externas ni librerías de red.
- **APIs nativas Android:** `MediaPlayer`, `AudioManager`, `ConnectivityManager`, `AlarmManager`, `BroadcastReceiver`, `TextToSpeech`, `RecognizerIntent`, `CameraManager`, `ActivityResultContracts.PickMultipleVisualMedia`, `PackageManager`.

Estructura real de archivos en `app/src/main/`:

    app/src/main/
    ├── AndroidManifest.xml
    ├── res/values/
    │   ├── strings.xml
    │   └── themes.xml
    └── java/com/nayarabastida/juntoslauncher/
        ├── MainActivity.kt
        ├── LauncherModels.kt
        ├── LauncherPreferences.kt
        ├── RadioPlayerController.kt
        ├── MedicineAlarmScheduler.kt
        ├── MedicineAlarmReceiver.kt
        ├── MedicineAlertActivity.kt
        └── ui/
            ├── HomeScreen.kt
            ├── ContactActionDialog.kt
            ├── CallsScreen.kt
            ├── AskScreen.kt
            ├── RadioScreen.kt
            ├── CameraScreen.kt
            ├── PhotosScreen.kt
            ├── MoreAppsScreen.kt
            ├── PlaceholderScreen.kt
            ├── PinDialog.kt
            ├── AdminScreen.kt
            └── theme/
                ├── Color.kt
                ├── Type.kt
                └── Theme.kt

---

## Hoja de ruta

- [x] **Fase 1:** Base del lanzador del sistema, diseño adaptativo móvil/tablet, reloj/batería en tiempo real, acceso protegido por PIN y placeholders.
- [x] **Fase 2:** Llamadas y videollamadas por WhatsApp, gestor local editable de contactos/favoritos, `PREGUNTAR` local por voz y reglas, `CÁMARA` + linterna, `FOTOS` y módulo opcional de medicinas con `AlarmManager` + `TextToSpeech`.
- [x] **Fase 3:** Emisoras locales en `RADIO`, sección `MÁS COSAS` con las aplicaciones y juegos aprobados por el administrador.
- [ ] **Fase 4 (opcional):** Herramientas de configuración o sincronización remota asistida para familiares.

---

## Cómo compilar y probar en Android Studio

1. **Clonar o abrir el proyecto:**
   Abre la carpeta raíz en Android Studio (versión compatible con AGP 9+ / Kotlin integrado) y pulsa **Sync Now**.
2. **Ejecutar en emulador o dispositivo real:**
   Conecta tu tablet (por ejemplo, RUSHAR M623-EEA por depuración USB) o inicia un emulador y pulsa **Run**.
3. **Acceder a Administración:**
   Mantén pulsada la hora grande durante **3 segundos** (o toca el candado discreto en la esquina superior derecha de la cabecera) e introduce el PIN por defecto: **`1234`**.
4. **Configurar como pantalla de inicio:**
   Dentro de Administración, pulsa **"Elegir lanzador predeterminado"** y selecciona **JuntosLauncher**.

### Notas importantes al probar
- **Radio por internet:** la sección `RADIO` requiere conexión Wi-Fi o datos móviles para reproducir las emisoras en streaming; si no hay conexión, mostrará un aviso amigable sin cerrarse.
- **Micrófono en `PREGUNTAR`:** algunos emuladores sin Google App o sin micrófono virtual configurado pueden no disponer de `RecognizerIntent`. La app captura la excepción de forma segura y permite usar igualmente los botones rápidos.
- **WhatsApp:** si el dispositivo no tiene WhatsApp instalado (`com.whatsapp`), al pulsar **VIDEOLLAMADA WHATSAPP** se mostrará un `Toast` informativo sin provocar cierres.
- **Permisos en Android 13–16:** al activar el módulo de medicinas en Administración, concede notificaciones y (si deseas precisión al minuto) el ajuste de **alarmas exactas**; si no se concede este último, la app usa respaldo aproximado seguro sin errores.

---

## Licencia

Este proyecto se distribuye bajo la licencia **MIT**. Consulta el archivo `LICENSE` para más detalles.