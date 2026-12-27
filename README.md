<img src="docs/logo.svg" alt="" width="112">

# Sintony

[Español](README.es.md)

Sintony is an unofficial Android app that opens the Spotify web player in its desktop layout and adapts it to a phone screen, so your full library is available.

> Sintony is an independent project. It is not affiliated with, endorsed by or sponsored by Spotify. Spotify is a trademark of its owner.

## Features

- Full library in a two-column grid, with a bottom bar for Home, Search, Library and Settings.
- Background playback, with controls in the notification, on the lock screen and on headphones.
- Shuffle and repeat in the system controls.
- Pauses for calls and when headphones are disconnected.
- Optional uBlock Origin, unmodified and downloaded from Mozilla only if you accept.
- If the web player changes and the adaptation no longer fits, the original page is shown.

## Before you use it

- **Ads:** Sintony does not promise to remove ads. uBlock Origin runs with its standard lists, and audio ads may still play.
- **Your account:** blocking ads is against Spotify's rules and could lead to your account being restricted. uBlock Origin is optional and can be turned off in Settings.
- **Your data:** you sign in on Spotify's own page. Sintony does not read or store your password. The session is kept by the browser engine on your phone.
- **No downloads:** Sintony does not download music or bypass copy protection.

## Requirements

- A 64-bit ARM phone (arm64-v8a) with Android 10 or later.
- A Spotify account.
- Around 210 MB for the debug APK, because it includes the Firefox engine.

It has been tested on a Pixel 8 Pro with Android 17.

## Install

There is no prebuilt APK yet, so you need to build it.

### 1. Prepare your computer

- Install JDK 17.
- Install the Android SDK with `platform-tools`, `platforms;android-37.2` and `build-tools;37.0.0`.
- Set `ANDROID_HOME` to the SDK folder. For example, on Linux:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
```

### 2. Build

Download or clone this repository, open a terminal in its folder and run:

```bash
./gradlew assembleDebug
```

On Windows, use `gradlew.bat assembleDebug`. The APK is created at `app/build/outputs/apk/debug/Sintony-<version>-debug.apk`.

### 3. Install on the phone

1. On the phone, open Settings, then About phone, and tap Build number seven times.
2. In Developer options, turn on USB debugging.
3. Connect the phone by USB and accept the prompt.
4. Run:

```bash
"$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/Sintony-*-debug.apk
```

You can also copy the APK to the phone and open it there. Android will ask for permission to install apps from that source.

To update, get the latest code and repeat steps 2 and 3 on the same computer. Your session is kept. An APK built on another computer has a different signature, so Android will ask you to uninstall the previous one first.

## Use

The app's own menus are in Spanish for now.

1. Open Sintony. Choose whether to install uBlock Origin: **Instalar** (install) or **Ahora no** (not now).
2. Sign in. Email and password is the most reliable option, because some providers reject embedded browsers.
3. Use the bottom bar:

| Button | Action |
|---|---|
| Inicio | Home page |
| Buscar | Search |
| Biblioteca | Opens or closes your library |
| Ajustes | Settings for uBlock Origin |

- **Back** returns from a playlist to the library it was opened from.
- **Shuffle** switches between normal shuffle and off. Smart shuffle cannot be turned on from that button.
- **Library view** can be changed with the selector next to the sort order.
- **Settings** can also be opened by holding the app icon.

## Troubleshooting

| Problem | What to try |
|---|---|
| No sound after installing uBlock Origin | Close the app from recent apps and open it again |
| Playback fails with uBlock Origin on | Turn it off in Settings and try again |
| Music stops with the screen off | Exclude Sintony from battery optimisation |
| The original desktop page appears | The web player may have changed. Open an issue with your app version |
| Slow start | Known issue, more noticeable in debug builds |

## Development

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

- `app/src/main/java/app/sintony`: the Android app, written in Kotlin on top of GeckoView.
- `app/src/main/assets/mobile-ui`: the extension that adapts the page. The elements it looks for are in `selectors.js`, and the styles in `mobile.css`.
- After changing the extension, raise the version in its `manifest.json`. Otherwise the engine keeps the old one.

Pending work is listed in [PENDIENTES.md](PENDIENTES.md), in Spanish.

## License

Sintony is released under the [GNU General Public License v3.0](LICENSE). GeckoView is published by Mozilla under the MPL 2.0. uBlock Origin is a separate GPLv3 project by Raymond Hill and is not included in this repository.
