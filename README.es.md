<div align="center">

<img src="docs/logo.svg" alt="" width="112">

# Sintony

Sintony es una app no oficial para Android que abre el reproductor web de Spotify en su versión de escritorio y la adapta a la pantalla del móvil, para que tengas tu biblioteca completa.

[![versión: v0.1.9](https://img.shields.io/badge/versi%C3%B3n-v0.1.9-F57C00)](https://github.com/JeroNumor/sintony/releases/tag/v0.1.9) [![licencia: GPLv3](https://img.shields.io/badge/licencia-GPLv3-blue)](LICENSE) ![Android: 10+](https://img.shields.io/badge/Android-10%2B-3DDC84) ![CPU: arm64-v8a](https://img.shields.io/badge/CPU-arm64--v8a-blue) [![uso de IA: Claude Code](https://img.shields.io/badge/uso%20de%20IA-Claude%20Code-D97757)](#uso-de-ia)

**[Descargar Sintony-0.1.9.apk](https://github.com/JeroNumor/sintony/releases/download/v0.1.9/Sintony-0.1.9.apk)**

[English](README.md)

</div>

> Sintony es un proyecto independiente. No está afiliado a Spotify ni cuenta con su respaldo o patrocinio. Spotify es una marca de su propietario.

## Nota del desarrollador

Sintony está en una etapa de desarrollo muy temprana y lo más seguro es que tenga muchos errores. Si encuentras alguno, [repórtalo](https://github.com/JeroNumor/sintony/issues) si puedes. Indica el modelo del móvil, la versión de Android, la de Sintony y qué estabas haciendo cuando falló. Si puedes, adjunta el [registro de fallos](#registro-de-fallos).

## Uso de IA

Sintony se desarrolla con ayuda de [Claude Code](https://claude.com/claude-code), el asistente de IA de Anthropic. Se ha usado para el código, estas guías y el logo. JeroNumor dirige el proyecto, toma las decisiones y prueba la app en un móvil.

## Funciones

- Toda la interfaz adaptada al móvil, en vertical y en horizontal, con una barra para Inicio, Buscar, Biblioteca y Ajustes.
- Mini reproductor y reproductor a pantalla completa, con letra, cola y dispositivos.
- Biblioteca completa en mosaico, con menús que se abren desde abajo.
- Reproducción en segundo plano, con controles en la notificación, la pantalla de bloqueo y los auriculares.
- Aleatorio y bucle en los controles del sistema.
- Se pausa con las llamadas y al desconectar los auriculares.
- uBlock Origin opcional, sin modificar y descargado de Mozilla solo si lo aceptas.
- Registro de fallos opcional, apagado por defecto y guardado solo en tu móvil.
- Si el reproductor web cambia y la adaptación deja de encajar, se muestra la página original.

## Antes de usarla

- **Anuncios:** Sintony no promete eliminarlos. uBlock Origin funciona con sus listas estándar y los anuncios de audio pueden seguir sonando.
- **Tu cuenta:** bloquear anuncios incumple las normas de Spotify y podría suponer restricciones en tu cuenta. uBlock Origin es opcional y se puede desactivar en Ajustes.
- **Tus datos:** inicias sesión en la propia página de Spotify. Sintony no lee ni guarda tu contraseña. La sesión la conserva el motor del navegador en tu móvil.
- **Sin descargas:** Sintony no descarga música ni elude la protección anticopia.

## Requisitos

- Un móvil ARM de 64 bits (arm64-v8a) con Android 10 o posterior.
- Una cuenta de Spotify.
- Unos 210 MB para el APK, porque incluye el motor de Firefox.

Se ha probado en un Pixel 8 Pro con Android 17.

## Instalación

1. En el móvil, abre la [página de versiones](https://github.com/JeroNumor/sintony/releases) y descarga el archivo `Sintony-<versión>.apk` de la más reciente.
2. Abre el archivo. Android te pedirá permiso para instalar apps de ese origen.
3. Confirma la instalación.

Para actualizar, descarga el APK nuevo e instálalo encima del actual. La sesión se conserva. Si Android avisa de un conflicto con el paquete, la copia instalada lleva otra firma: desinstálala antes. Eso cierra tu sesión.

## Uso

1. Abre Sintony y elige si quieres instalar uBlock Origin: **Instalar** o **Ahora no**.
2. Inicia sesión. Se ha probado con correo y contraseña y con Google. Con Facebook y Apple todavía no.
3. Muévete con la barra inferior:

| Botón | Acción |
|---|---|
| Inicio | Página principal |
| Buscar | Búsqueda |
| Biblioteca | Abre o cierra tu biblioteca |
| Ajustes | Opciones de uBlock Origin y registro de fallos |

- **Reproducir una canción:** tócala. Su artista y su álbum están en el botón de más opciones.
- **Reproductor completo:** toca el mini reproductor. Se cierra con la flecha o con **Atrás**.
- **Atrás** cierra lo último que hayas abierto. Desde una lista, vuelve a la biblioteca si la abriste ahí.
- **Aleatorio** alterna entre el modo normal y desactivado. El modo inteligente no se puede activar desde ese botón.
- **La vista de la biblioteca** se cambia con el selector que está junto al orden.
- **Ajustes** también se abre manteniendo pulsado el icono de la app.

## Registro de fallos

Sirve para investigar un error que ya ha pasado. Está apagado por defecto y, mientras lo esté, no anota nada.

1. En **Ajustes**, activa **Registro de fallos** y usa la app con normalidad.
2. Cuando algo falle, mantén pulsado el icono de Sintony y toca **Marcar fallo**. También hay un botón en Ajustes.
3. En **Ajustes**, toca **Compartir registro** y elige la app con la que quieres enviarlo. Es un archivo `.txt` que puedes leer antes y adjuntar a una [incidencia](https://github.com/JeroNumor/sintony/issues).

- **Qué anota:** la reproducción, las descargas de audio, la conexión, los errores y el estado del móvil (pantalla, red, batería, temperatura, memoria y reinicios), con la hora. También el modelo, la versión de Android y las versiones de la app y de uBlock Origin.
- **Qué no anota:** tu cuenta, contraseñas, cookies, direcciones web, búsquedas, listas, IP ni el nombre de tu wifi. Las canciones aparecen numeradas. Sus títulos y artistas solo se incluyen si activas **Incluir títulos y artistas**.
- **Dónde se guarda:** en tu móvil, 2 MB como máximo. Lo que tiene más de 7 días se borra al abrir la app. No se envía a nadie si no lo compartes, y puedes borrarlo en Ajustes.

## Solución de problemas

| Problema | Qué probar |
|---|---|
| La reproducción falla con uBlock Origin activado | Desactívalo en Ajustes y prueba otra vez |
| La música se para con la pantalla apagada | Excluye Sintony de la optimización de batería |
| Aparece la página original de escritorio | Puede que el reproductor web haya cambiado. Abre una incidencia con la versión de la app |
| Arranque lento | Es un problema conocido |

## Desarrollo

Para compilar la app necesitas JDK 17 y el SDK de Android con `platform-tools`, `platforms;android-37.2` y `build-tools;37.0.0`. Define `ANDROID_HOME` con la carpeta del SDK. Por ejemplo, en Linux:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew testDebugUnitTest lintDebug assembleDebug
```

En Windows, usa `gradlew.bat`. El APK se crea en `app/build/outputs/apk/debug/Sintony-<versión>-debug.apk`. Se instala como una app aparte, **Sintony Dev**, con el icono azul y sus propios datos, así que convive con la publicada.

- `app/src/main/java/app/sintony`: la app de Android, escrita en Kotlin sobre GeckoView.
- `app/src/main/assets/mobile-ui`: la extensión que adapta la página. Los elementos que busca están en `selectors.js`. El reproductor está en los archivos `player`, los menús en `menus` y las páginas en `pages`; `landscape.css` es para el horizontal.
- El registro de fallos se puede leer por cable con `adb shell content read --uri content://app.sintony.log/log.txt`. En la versión de desarrollo es `content://app.sintony.dev.log/log.txt`. Si la app está en otro perfil, añade `--user <número>`.
- Después de cambiar la extensión, sube la versión en su `manifest.json`. Si no, el motor conserva la anterior.

El trabajo pendiente está en [PENDIENTES.md](PENDIENTES.md).

## Licencia

Sintony se publica bajo la [Licencia Pública General de GNU v3.0](LICENSE). GeckoView es de Mozilla y usa la MPL 2.0. uBlock Origin es un proyecto GPLv3 independiente, de Raymond Hill, y no se incluye en este repositorio.
