<img src="docs/logo.svg" alt="" width="112">

# Sintony

[English](README.md)

Sintony es una app no oficial para Android que abre el reproductor web de Spotify en su versión de escritorio y la adapta a la pantalla del móvil, para que tengas tu biblioteca completa.

> Sintony es un proyecto independiente. No está afiliado a Spotify ni cuenta con su respaldo o patrocinio. Spotify es una marca de su propietario.

## Funciones

- Biblioteca completa en mosaico de dos columnas, con una barra inferior para Inicio, Buscar, Biblioteca y Ajustes.
- Reproducción en segundo plano, con controles en la notificación, la pantalla de bloqueo y los auriculares.
- Aleatorio y bucle en los controles del sistema.
- Se pausa con las llamadas y al desconectar los auriculares.
- uBlock Origin opcional, sin modificar y descargado de Mozilla solo si lo aceptas.
- Si el reproductor web cambia y la adaptación deja de encajar, se muestra la página original.

## Antes de usarla

- **Anuncios:** Sintony no promete eliminarlos. uBlock Origin funciona con sus listas estándar y los anuncios de audio pueden seguir sonando.
- **Tu cuenta:** bloquear anuncios incumple las normas de Spotify y podría suponer restricciones en tu cuenta. uBlock Origin es opcional y se puede desactivar en Ajustes.
- **Tus datos:** inicias sesión en la propia página de Spotify. Sintony no lee ni guarda tu contraseña. La sesión la conserva el motor del navegador en tu móvil.
- **Sin descargas:** Sintony no descarga música ni elude la protección anticopia.

## Requisitos

- Un móvil ARM de 64 bits (arm64-v8a) con Android 10 o posterior.
- Una cuenta de Spotify.
- Unos 210 MB para el APK de depuración, porque incluye el motor de Firefox.

Se ha probado en un Pixel 8 Pro con Android 17.

## Instalación

Todavía no hay un APK listo para descargar, así que hay que compilarlo.

### 1. Prepara el ordenador

- Instala JDK 17.
- Instala el SDK de Android con `platform-tools`, `platforms;android-37.2` y `build-tools;37.0.0`.
- Define `ANDROID_HOME` con la carpeta del SDK. Por ejemplo, en Linux:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
```

### 2. Compila

Descarga o clona este repositorio, abre una terminal en su carpeta y ejecuta:

```bash
./gradlew assembleDebug
```

En Windows, usa `gradlew.bat assembleDebug`. El APK se crea en `app/build/outputs/apk/debug/Sintony-<versión>-debug.apk`.

### 3. Instálala en el móvil

1. En el móvil, abre Ajustes, entra en Información del teléfono y pulsa siete veces Número de compilación.
2. En Opciones de desarrollador, activa la depuración por USB.
3. Conecta el móvil por USB y acepta el aviso.
4. Ejecuta:

```bash
"$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/Sintony-*-debug.apk
```

También puedes copiar el APK al móvil y abrirlo allí. Android te pedirá permiso para instalar apps de ese origen.

Para actualizar, descarga el código más reciente y repite los pasos 2 y 3 en el mismo ordenador. La sesión se conserva. Un APK compilado en otro ordenador lleva una firma distinta, y Android te pedirá desinstalar antes el anterior.

## Uso

1. Abre Sintony y elige si quieres instalar uBlock Origin: **Instalar** o **Ahora no**.
2. Inicia sesión. Lo más fiable es usar correo y contraseña, porque algunos proveedores rechazan los navegadores integrados.
3. Muévete con la barra inferior:

| Botón | Acción |
|---|---|
| Inicio | Página principal |
| Buscar | Búsqueda |
| Biblioteca | Abre o cierra tu biblioteca |
| Ajustes | Opciones de uBlock Origin |

- **Atrás** vuelve de una lista a la biblioteca desde la que la abriste.
- **Aleatorio** alterna entre el modo normal y desactivado. El modo inteligente no se puede activar desde ese botón.
- **La vista de la biblioteca** se cambia con el selector que está junto al orden.
- **Ajustes** también se abre manteniendo pulsado el icono de la app.

## Solución de problemas

| Problema | Qué probar |
|---|---|
| No suena nada tras instalar uBlock Origin | Cierra la app desde recientes y vuelve a abrirla |
| La reproducción falla con uBlock Origin activado | Desactívalo en Ajustes y prueba otra vez |
| La música se para con la pantalla apagada | Excluye Sintony de la optimización de batería |
| Aparece la página original de escritorio | Puede que el reproductor web haya cambiado. Abre una incidencia con la versión de la app |
| Arranque lento | Es un problema conocido, más notable en la versión de depuración |

## Desarrollo

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

- `app/src/main/java/app/sintony`: la app de Android, escrita en Kotlin sobre GeckoView.
- `app/src/main/assets/mobile-ui`: la extensión que adapta la página. Los elementos que busca están en `selectors.js` y los estilos en `mobile.css`.
- Después de cambiar la extensión, sube la versión en su `manifest.json`. Si no, el motor conserva la anterior.

El trabajo pendiente está en [PENDIENTES.md](PENDIENTES.md).

## Licencia

Sintony se publica bajo la [Licencia Pública General de GNU v3.0](LICENSE). GeckoView es de Mozilla y usa la MPL 2.0. uBlock Origin es un proyecto GPLv3 independiente, de Raymond Hill, y no se incluye en este repositorio.
