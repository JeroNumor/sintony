<div align="center">

<img src="docs/logo.svg" alt="" width="112">

# Sintony

Sintony is an unofficial Android app that opens the Spotify web player in its desktop layout and adapts it to a phone screen, so your full library is available.

[![release: v0.1.9](https://img.shields.io/badge/release-v0.1.9-F57C00)](https://github.com/JeroNumor/sintony/releases/tag/v0.1.9) [![license: GPLv3](https://img.shields.io/badge/license-GPLv3-blue)](LICENSE) ![Android: 10+](https://img.shields.io/badge/Android-10%2B-3DDC84) ![CPU: arm64-v8a](https://img.shields.io/badge/CPU-arm64--v8a-blue) [![use of AI: Claude Code](https://img.shields.io/badge/use%20of%20AI-Claude%20Code-D97757)](#use-of-ai)

**[Download Sintony-0.1.9.apk](https://github.com/JeroNumor/sintony/releases/download/v0.1.9/Sintony-0.1.9.apk)**

[Español](README.es.md)

</div>

> Sintony is an independent project. It is not affiliated with, endorsed by or sponsored by Spotify. Spotify is a trademark of its owner.

## Developer's note

Sintony is at a very early stage of development and most likely has many bugs. If you find one, please [report it](https://github.com/JeroNumor/sintony/issues) if you can. Include your phone model, Android version, Sintony version and what you were doing when it failed. If you can, attach the [error log](#error-log).

## Use of AI

Sintony is developed with the help of [Claude Code](https://claude.com/claude-code), Anthropic's AI assistant. It has been used for the code, these guides and the logo. JeroNumor directs the project, makes the decisions and tests the app on a phone.

## Features

- The whole interface adapted to phones, in portrait and landscape, with a bar for Home, Search, Library and Settings.
- Mini player and full-screen player, with lyrics, queue and devices.
- Full library in a grid, with menus that open from the bottom.
- Background playback, with controls in the notification, on the lock screen and on headphones.
- Shuffle and repeat in the system controls.
- Pauses for calls and when headphones are disconnected.
- Optional uBlock Origin, unmodified and downloaded from Mozilla only if you accept.
- Optional error log, off by default and kept only on your phone.
- If the web player changes and the adaptation no longer fits, the original page is shown.

## Before you use it

- **Ads:** Sintony does not promise to remove ads. uBlock Origin runs with its standard lists, and audio ads may still play.
- **Your account:** blocking ads is against Spotify's rules and could lead to your account being restricted. uBlock Origin is optional and can be turned off in Settings.
- **Your data:** you sign in on Spotify's own page. Sintony does not read or store your password. The session is kept by the browser engine on your phone.
- **No downloads:** Sintony does not download music or bypass copy protection.

## Requirements

- A 64-bit ARM phone (arm64-v8a) with Android 10 or later.
- A Spotify account.
- Around 210 MB for the APK, because it includes the Firefox engine.

It has been tested on a Pixel 8 Pro with Android 17.

## Install

1. On your phone, open the [releases page](https://github.com/JeroNumor/sintony/releases) and download the `Sintony-<version>.apk` file from the most recent one.
2. Open the file. Android will ask for permission to install apps from that source.
3. Confirm the installation.

To update, download the newer APK and install it over the current one. Your session is kept. If Android reports a package conflict, the installed copy has a different signature: uninstall it first. That signs you out.

## Use

The app's own menus are in Spanish for now.

1. Open Sintony. Choose whether to install uBlock Origin: **Instalar** (install) or **Ahora no** (not now).
2. Sign in. It has been tested with email and password and with Google. Facebook and Apple have not been tested yet.
3. Use the bottom bar:

| Button | Action |
|---|---|
| Inicio | Home page |
| Buscar | Search |
| Biblioteca | Opens or closes your library |
| Ajustes | Settings for uBlock Origin and the error log |

- **Play a song:** tap it. Its artist and album are under the more options button.
- **Full-screen player:** tap the mini player. Close it with the arrow or with **Back**.
- **Back** closes whatever you opened last. From a playlist, it returns to the library if you opened it there.
- **Shuffle** switches between normal shuffle and off. Smart shuffle cannot be turned on from that button.
- **Library view** can be changed with the selector next to the sort order.
- **Settings** can also be opened by holding the app icon.

## Error log

It helps to investigate an error after it has happened. It is off by default and records nothing while it is off.

1. In **Ajustes** (settings), turn on **Registro de fallos** (error log) and use the app as usual.
2. When something fails, hold the Sintony icon and tap **Marcar fallo** (mark error). There is also a button in the settings.
3. In **Ajustes**, tap **Compartir registro** (share log) and choose the app to send it with. It is a `.txt` file that you can read first and attach to an [issue](https://github.com/JeroNumor/sintony/issues).

- **What it records:** playback, audio downloads, connection, errors and the state of the phone (screen, network, battery, temperature, memory and restarts), with the time. Also the phone model, the Android version and the versions of the app and uBlock Origin.
- **What it does not record:** your account, passwords, cookies, web addresses, searches, playlists, IP or Wi-Fi name. Songs appear as numbers. Their titles and artists are only included if you turn on **Incluir títulos y artistas** (include titles and artists).
- **Where it is kept:** on your phone, 2 MB at most. Anything older than 7 days is deleted when the app opens. It is not sent to anyone unless you share it, and you can delete it in the settings with **Borrar registro**.

## Troubleshooting

| Problem | What to try |
|---|---|
| Playback fails with uBlock Origin on | Turn it off in Settings and try again |
| Music stops with the screen off | Exclude Sintony from battery optimisation |
| The original desktop page appears | The web player may have changed. Open an issue with your app version |
| Slow start | Known issue |

## Development

To build the app you need JDK 17 and the Android SDK with `platform-tools`, `platforms;android-37.2` and `build-tools;37.0.0`. Set `ANDROID_HOME` to the SDK folder. For example, on Linux:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew testDebugUnitTest lintDebug assembleDebug
```

On Windows, use `gradlew.bat`. The APK is created at `app/build/outputs/apk/debug/Sintony-<version>-debug.apk`. It installs as a separate app, **Sintony Dev**, with a blue icon and its own data, so it can sit next to the published one.

- `app/src/main/java/app/sintony`: the Android app, written in Kotlin on top of GeckoView.
- `app/src/main/assets/mobile-ui`: the extension that adapts the page. The elements it looks for are in `selectors.js`. The player is in the `player` files, menus in `menus` and pages in `pages`; `landscape.css` is for landscape.
- The error log can be read over USB with `adb shell content read --uri content://app.sintony.log/log.txt`. In the development version it is `content://app.sintony.dev.log/log.txt`. If the app is in another profile, add `--user <number>`.
- After changing the extension, raise the version in its `manifest.json`. Otherwise the engine keeps the old one.

Pending work is listed in [PENDIENTES.md](PENDIENTES.md), in Spanish.

## License

Sintony is released under the [GNU General Public License v3.0](LICENSE). GeckoView is published by Mozilla under the MPL 2.0. uBlock Origin is a separate GPLv3 project by Raymond Hill and is not included in this repository.
