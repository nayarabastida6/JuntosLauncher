# JuntosLauncher

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Alto%20Contraste-0061A4?style=for-the-badge&logo=materialdesign&logoColor=white)
![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Versión](https://img.shields.io/badge/Versión-v0.5.0-2E7D32?style=for-the-badge)
![Licencia MIT](https://img.shields.io/badge/Licencia-MIT-F59E0B?style=for-the-badge)

**JuntosLauncher** es una aplicación lanzadora (*Home Launcher*) para Android diseñada específicamente para **personas mayores**, con interfaz de alto contraste, botones grandes, arquitectura **100 % local** (sin nube, sin cuentas externas y sin IA externa) y un panel de administración protegido por PIN para familiares o cuidadores.

---

## Motivación e idea del proyecto

Nació para ayudar a una persona mayor cercana a videollamar a los suyos y jugar a sus juegos de siempre.

Los lanzadores convencionales de Android suelen estar llenos de iconos pequeños, carpetas, notificaciones y gestos complejos que generan frustración o errores accidentales en los mayores.

**JuntosLauncher** sustituye la pantalla de inicio del sistema por un entorno predecible, legible y tranquilo, pensado especialmente para funcionar en una tablet **RUSHAR M623-EEA (10.6", Android 16, 4G LTE, Wi-Fi y Google Play)** y adaptable también a teléfonos Android en orientación vertical u horizontal.

La idea y las decisiones son mías; el código se ha generado con ayuda de Google AI Studio. Lo comparto por si le sirve a alguien en una situación parecida.

---

## Características principales

- **Pantalla de inicio del sistema (`HOME`) e icono adaptable:**
  - Configurada mediante `intent-filter` (`MAIN`, `HOME`, `DEFAULT`) y `launchMode="singleTask"`.
  - Bloqueo del botón físico/gestual *Atrás* en la pantalla principal (`BackHandler`) para evitar salidas accidentales del lanzador.
  - Diseño **100 % adaptativo** (`BoxWithConstraints`): cuadrícula de `2x3` en vertical y distribución dividida con cuadrícula `3x2` en horizontal/tablet, sin scroll accidental.
  - **Icono adaptable (`ic_launcher`):** capas separadas (logo transparente en *foreground* sobre fondo azul degradado continuo en *background*).
- **Cabecera informativa en tiempo real:**
  - Reloj grande, fecha completa en español y franja horaria automática (*POR LA MAÑANA / POR LA TARDE / POR LA NOCHE*).
  - Nivel de batería y estado de carga en tiempo real escuchando `Intent.ACTION_BATTERY_CHANGED` con limpieza segura mediante `DisposableEffect`.
- **Contactos sincronizados con la agenda del dispositivo, favoritos y foto opcional:**
  - Actúa como una interfaz limpia sobre la agenda real de Android (`ContactsContract` mediante `READ_CONTACTS`), reflejando en tiempo real (`ContentObserver`) cualquier contacto añadido, editado o eliminado desde la app nativa de Contactos del sistema.
  - Si falta el permiso `READ_CONTACTS`, muestra un aviso claro con acceso directo a Ajustes y mantiene contactos locales de ejemplo como respaldo.
  - **Nota sobre contactos de la SIM:** si la tablet no expone directamente los contactos guardados en la tarjeta SIM, basta con importarlos primero desde la app nativa de *Contactos* del sistema; a partir de ese momento aparecerán sincronizados en JuntosLauncher.
  - Permite elegir en Administración hasta **3 contactos favoritos** para la pantalla principal y asignar opcionalmente una **foto por contacto** (leyendo la del sistema si tiene o guardando una imagen elegida localmente en `filesDir`), manteniendo la **inicial** como respaldo.
- **Llamadas de voz y videollamadas directas:**
  - **Llamada normal directa:** inicia la llamada directamente mediante `Intent.ACTION_CALL` (con gestión segura del permiso `CALL_PHONE` y respaldo automático al marcador `ACTION_DIAL` si falta permiso o la tablet no soporta llamada directa).
  - **Videollamada directa:** prioriza **WhatsApp** (intentando videollamada directa mediante `ContactsContract.Data` y abriendo el chat directo `+34` como respaldo) y ofrece acceso a **Google Meet** si está instalado en la tablet, con avisos amigables si falta alguna app o el contacto no figura en el servicio.
- **Sección `PREGUNTAR` (100 % local, sin IA externa):**
  - Reconocimiento de voz nativo en español (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) + botones de acceso rápido.
  - Motor local por palabras clave (hora actual, fecha, nivel de batería de la tablet, apertura directa de `RADIO`, `FOTOS` o `CÁMARA`, consulta de próximas medicinas si están activadas y acceso directo a llamar/videollamar a contactos).
  - Lectura automática de las respuestas en voz alta mediante `TextToSpeech` en español (`es-ES`), con acceso directo a permisos/ajustes si falla el micrófono.
- **Sección `FOTOS` (carga automática de toda la galería):**
  - Carga automáticamente todas las imágenes locales del dispositivo mediante `MediaStore` ordenadas **de más recientes a más antiguas**, con miniaturas cargadas de forma asíncrona para no bloquear la interfaz, tira de vista rápida, vista en cuadrícula y visor grande con botones **ANTERIOR** y **SIGUIENTE**.
  - Gestiona los permisos de lectura según la versión de Android (`READ_MEDIA_IMAGES` y `READ_MEDIA_VISUAL_USER_SELECTED` en API 33+, `READ_EXTERNAL_STORAGE` en anteriores), mostrando un aviso amigable con acceso a Ajustes si se deniega o un mensaje tranquilo si no hay fotos.
- **Sección `RADIO`:**
  - Emisoras españolas conocidas precargadas por defecto (RNE Nacional, RNE Radio Clásica, RNE Radio 5, Cadena SER, Cadena Dial, Radiolé y COPE), editables desde Administración.
  - Controles grandes (**PLAY · ESCUCHAR** / **STOP · DETENER** y volumen **BAJAR -** / **SUBIR +**), mensajes claros sin internet y liberación segura de `MediaPlayer`.
- **Sección `MÁS COSAS` (aplicaciones y juegos aprobados):**
  - El administrador marca qué aplicaciones o juegos instalados aparecen en `MÁS COSAS`, mostrándose con su icono real y nombre en botones grandes.
- **`CÁMARA` y Recordatorios de Medicinas (opcional):**
  - Acceso a cámara del sistema con guía a Ajustes si falta permiso y control de linterna LED (`CameraManager.setTorchMode`).
  - Módulo opcional de medicinas (`medicinesEnabled = false` por defecto) con `AlarmManager`, pantalla de alerta con `TextToSpeech` y aviso tranquilo recordando que no sustituye supervisión sanitaria.
- **Seguridad del PIN, accesibilidad visual y control (sin *Device Owner*):**
  - PIN cifrado localmente con **SHA-256 + *salt* aleatorio** (con migración automática y aviso si sigue `1234`).
  - Selector de **tamaño de texto** (`Normal`, `Grande`, `Muy grande`) y **modo alto contraste** en tiempo real.
  - Acceso directo a ajustes de batería, Ajustes del sistema y barra superior de notificaciones mantenida por defecto.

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
- **Persistencia y seguridad local:** `SharedPreferences` + `org.json` + almacenamiento de fotos en `filesDir` + `SHA-256` (`MessageDigest` + `SecureRandom`), sin servidores ni librerías de red externas.
- **APIs nativas Android:** `RoleManager`, `ContactsContract`, `MediaStore`, `ImageDecoder`, `MediaPlayer`, `AudioManager`, `ConnectivityManager`, `PowerManager`, `AlarmManager`, `BroadcastReceiver`, `TextToSpeech`, `RecognizerIntent`, `CameraManager`, `PackageManager`.

Estructura real de archivos en `app/src/main/`:

    app/src/main/
    ├── AndroidManifest.xml
    ├── res/
    │   ├── drawable/
    │   ├── mipmap-anydpi-v26/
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
            ├── ContactAvatar.kt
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
- [x] **Fase 2:** Llamadas y videollamadas por WhatsApp, gestor local de contactos, `PREGUNTAR` local por voz, `CÁMARA` + linterna, `FOTOS` y recordatorios opcionales de medicinas.
- [x] **Fase 3:** Emisoras locales en `RADIO`, sección `MÁS COSAS` con apps/juegos aprobados y ajustes sin *Device Owner*.
- [x] **Fase 4:** Seguridad del PIN (SHA-256 + *salt*), fiabilidad de alarmas/batería, manejo amigable de permisos, accesibilidad visual e icono adaptable.
- [x] **Mejoras de campo (`v0.5.0`):** Agenda sincronizada con `ContactsContract` (y guía de SIM), foto opcional en contactos (`filesDir`/sistema), galería automática (`MediaStore`), comandos locales ampliados en `PREGUNTAR` y llamada/videollamada directa (`ACTION_CALL`, WhatsApp y Google Meet).

---

## Descarga directa (APK)

Puedes descargar el archivo `.apk` listo para instalar en Android desde la sección de [**Releases**](../../releases/latest) de este repositorio.

> En la tablet deberás permitir la instalación de aplicaciones desde orígenes desconocidos la primera vez que instales el `.apk`.

---

## Cómo compilar y probar en Android Studio

1. **Clonar o abrir el proyecto:** abre la carpeta raíz en Android Studio y pulsa **Sync Now**.
2. **Ejecutar:** conecta tu tablet (por ejemplo, RUSHAR M623-EEA) o inicia un emulador y pulsa **Run**.
3. **Configurar en Administración:** mantén pulsada la hora **3 segundos** (o toca el candado discreto arriba a la derecha), entra con **`1234`** (cámbialo por uno propio), concede contactos/fotos/llamadas cuando se solicite y establece **JuntosLauncher** como lanzador predeterminado.

### Notas importantes al probar
- **Contactos de la SIM:** si la tablet guarda contactos únicamente en la tarjeta SIM y no aparecen en la agenda del sistema, impórtalos primero desde la app nativa de *Contactos* de Android.
- **Llamada directa y WhatsApp / Meet:** `ACTION_CALL` requiere el permiso `CALL_PHONE` y línea telefónica activa; si faltan, la app usa automáticamente `ACTION_DIAL`. Para videollamada directa en WhatsApp o Meet, el contacto debe estar sincronizado en la app correspondiente.
- **Galería en `FOTOS`:** concede acceso completo a *Fotos y vídeos* para que cargue automáticamente toda la galería ordenada por fecha reciente.

---

## Licencia

Este proyecto se distribuye bajo la licencia **MIT**. Consulta el archivo `LICENSE` para más detalles.
