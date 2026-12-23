# JuntosLauncher

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Alto%20Contraste-0061A4?style=for-the-badge&logo=materialdesign&logoColor=white)
![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Versión](https://img.shields.io/badge/Versión-v0.4.0%20·%20Fase%204%20Completada-2E7D32?style=for-the-badge)
![Licencia MIT](https://img.shields.io/badge/Licencia-MIT-F59E0B?style=for-the-badge)

**JuntosLauncher** es una aplicación lanzadora (*Home Launcher*) para Android diseñada específicamente para **personas mayores**, con interfaz de alto contraste, botones grandes, arquitectura **100 % local** (sin nube, sin cuentas externas y sin IA externa) y un panel de administración protegido por PIN para familiares o cuidadores.

---

## Motivación e idea del proyecto

Los lanzadores convencionales de Android suelen estar llenos de iconos pequeños, carpetas, notificaciones y gestos complejos que generan frustración o errores accidentales en adultos mayores.

**JuntosLauncher** sustituye la pantalla de inicio del sistema por un entorno predecible, legible y tranquilo, pensado especialmente para funcionar en una tablet **RUSHAR M623-EEA (10.6", Android 16, 4G LTE, Wi-Fi y Google Play)** y adaptable también a teléfonos Android en orientación vertical u horizontal.

---

## Características actuales (`v0.4.0`)

- **Pantalla de inicio del sistema (`HOME`) e icono adaptable:**
  - Configurada mediante `intent-filter` (`MAIN`, `HOME`, `DEFAULT`) y `launchMode="singleTask"`.
  - Bloqueo del botón físico/gestual *Atrás* en la pantalla principal (`BackHandler`) para evitar salidas accidentales del lanzador.
  - Diseño **100 % adaptativo** (`BoxWithConstraints`): cuadrícula de `2x3` en vertical y distribución dividida con cuadrícula `3x2` en horizontal/tablet, sin scroll accidental.
  - **Icono adaptable (`ic_launcher`):** diseñado en capas separadas (logo transparente en *foreground* sobre fondo azul degradado continuo en *background*) para evitar bordes o recortes extraños en cualquier máscara de Android.
- **Cabecera informativa en tiempo real:**
  - Reloj grande, fecha completa en español y franja horaria automática (*POR LA MAÑANA / POR LA TARDE / POR LA NOCHE*).
  - Nivel de batería y estado de carga en tiempo real escuchando `Intent.ACTION_BATTERY_CHANGED` con limpieza segura mediante `DisposableEffect`.
- **Contactos favoritos editables y llamada dual:**
  - Hasta **3 contactos favoritos** en la parte superior de Inicio (por defecto: **Ana** · *Hija*, **Mirella** · *Hija* y **Enfermero** · *Médico*, editables en cualquier momento desde Administración sin recompilar).
  - Al pulsar cualquier contacto (tanto en Inicio como en `LLAMAR` o por voz en `PREGUNTAR`), se abre un modal grande para elegir entre **Llamada normal** (`ACTION_DIAL`) o **Videollamada / chat por WhatsApp** (con prefijo `+34` y aviso controlado mediante `Toast` si WhatsApp no está instalado).
- **Sección `PREGUNTAR` (100 % local, sin IA externa):**
  - Reconocimiento de voz nativo en español (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) + botones de acceso rápido.
  - Motor local por palabras clave (hora actual, fecha, consulta de próximas medicinas si están activadas y acceso directo a llamar/videollamar a contactos guardados).
  - Lectura automática de las respuestas en voz alta mediante `TextToSpeech` en español (`es-ES`), con acceso directo a permisos/ajustes si el micrófono no está disponible o fue denegado.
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
  - Alerta a pantalla completa (`MedicineAlertActivity`) con lectura por voz (`TextToSpeech`), botón **"YA ME LA TOMÉ"**, botón **"RECORDAR EN 10 MINUTOS"** y aviso tranquilo recordando que es una herramienta de recordatorio personal y no sustituye supervisión sanitaria.
- **`CÁMARA` y `FOTOS`:**
  - Acceso directo a la cámara del sistema (`MediaStore.ACTION_IMAGE_CAPTURE`) con guía amigable a Ajustes si falta el permiso de cámara, y control de linterna LED (`CameraManager.setTorchMode`) con sincronización por `TorchCallback` y aviso si no hay flash.
  - Visor sencillo de fotos con botones grandes de **ANTERIOR** y **SIGUIENTE**, álbum de ejemplo local y selector oficial del sistema (*Photo Picker*) para ver imágenes de la tablet sin permisos invasivos.
- **Seguridad del PIN, accesibilidad visual y control (`v0.4.0`):**
  - Acceso discreto a Administración manteniendo pulsado el reloj **3 segundos** o tocando el candado sutil en la esquina superior derecha.
  - **PIN cifrado con SHA-256 y *salt* aleatorio** (con migración automática desde versiones anteriores sin bloquear el acceso) y advertencia clara en Administración si sigue configurado el PIN por defecto (`1234`).
  - **Accesibilidad visual en tiempo real:** selector persistente de **tamaño de texto** (`Normal`, `Grande`, `Muy grande`) e interruptor de **modo alto contraste** (bordes reforzados y contraste máximo en toda la app).
  - **Fiabilidad y sistema (sin *Device Owner*):** botón **"Ajustes de batería de la app"** con consejo para alarmas en reposo, **"Abrir Ajustes del sistema"**, **"Elegir lanzador predeterminado"** y barra superior de notificaciones del sistema mantenida por defecto.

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

### Vista horizontal (Tablet)

| Tablet (Horizontal) |
| :---: |
| <img src="docs/screenshots/home_landscape.png" alt="Inicio tablet horizontal" width="680" /> |

---

## Tecnologías, arquitectura y estructura del proyecto

- **Lenguaje:** Kotlin
- **UI:** Jetpack Compose + Material 3 + `material-icons-extended`
- **Persistencia y seguridad local:** `SharedPreferences` + `org.json` (`JSONArray` / `JSONObject`) + `MessageDigest` (`SHA-256`) y `SecureRandom` para el PIN, sin bases de datos externas ni librerías de red.
- **APIs nativas Android:** `MediaPlayer`, `AudioManager`, `ConnectivityManager`, `PowerManager`, `AlarmManager`, `BroadcastReceiver`, `TextToSpeech`, `RecognizerIntent`, `CameraManager`, `ActivityResultContracts.PickMultipleVisualMedia`, `PackageManager`.

Estructura real de archivos en `app/src/main/`:

    app/src/main/
    ├── AndroidManifest.xml
    ├── res/
    │   ├── drawable/              # Capas foreground/background del icono adaptable
    │   ├── mipmap-anydpi-v26/     # Definición de ic_launcher e ic_launcher_round
    │   └── values/
    │       ├── strings.xml
    │       └── themes.xml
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
- [x] **Fase 3:** Emisoras locales en `RADIO`, sección `MÁS COSAS` con las aplicaciones y juegos aprobados por el administrador y ajustes/control sin *Device Owner*.
- [x] **Fase 4:** Seguridad del PIN (SHA-256 + *salt* y aviso si es `1234`), fiabilidad de alarmas/batería, aviso no sanitario, manejo amigable de permisos, accesibilidad visual (tamaño de texto y alto contraste) e icono adaptable.
- [ ] **Fase 5 (opcional):** Copias de seguridad locales exportables o sincronización asistida opcional para familiares.

---

## Descarga directa (APK)

Puedes descargar el archivo `.apk` listo para instalar en Android desde la sección de [**Releases**](../../releases/latest) de este repositorio.

> En la tablet deberás permitir la instalación de aplicaciones desde orígenes desconocidos la primera vez que instales el `.apk`.

---

## Cómo compilar y probar en Android Studio

1. **Clonar o abrir el proyecto:**
   Abre la carpeta raíz en Android Studio (versión compatible con AGP 9+ / Kotlin integrado) y pulsa **Sync Now**.
2. **Ejecutar en emulador o dispositivo real:**
   Conecta tu tablet (por ejemplo, RUSHAR M623-EEA por depuración USB) o inicia un emulador y pulsa **Run**.
3. **Acceder a Administración:**
   Mantén pulsada la hora grande durante **3 segundos** (o toca el candado discreto en la esquina superior derecha de la cabecera) e introduce el PIN por defecto: **`1234`** (recomendado cambiarlo tras la primera configuración).
4. **Configurar como pantalla de inicio y batería:**
   Dentro de Administración, pulsa **"Elegir lanzador predeterminado"** para seleccionar **JuntosLauncher**, y si vas a usar recordatorios de medicinas, abre **"Ajustes de batería de la app"** para dejar la app sin restricciones.

### Notas importantes al probar
- **Radio por internet:** la sección `RADIO` requiere conexión Wi-Fi o datos móviles para reproducir las emisoras en streaming; si no hay conexión, mostrará un aviso amigable sin cerrarse.
- **Micrófono en `PREGUNTAR`:** algunos emuladores sin Google App o sin micrófono virtual configurado pueden no disponer de `RecognizerIntent`. La app captura la excepción de forma segura, muestra acceso a permisos y permite usar los botones rápidos.
- **WhatsApp:** si el dispositivo no tiene WhatsApp instalado (`com.whatsapp`), al pulsar **VIDEOLLAMADA WHATSAPP** se mostrará un `Toast` informativo sin provocar cierres.
- **Permisos en Android 13–16:** si se deniegan notificaciones, alarmas exactas o cámara, la app muestra avisos claros con acceso directo a Ajustes sin cierres inesperados.

---

## Licencia

Este proyecto se distribuye bajo la licencia **MIT**. Consulta el archivo `LICENSE` para más detalles.