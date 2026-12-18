# Hearth

A quiet launcher for retro games on Android 15 and newer. Controller first, 16:9 first, any aspect ratio works.
Hearth starts your emulators and keeps your library tidy. It contains no games, firmware or keys.

**Status: first draft that has never been compiled.** It was written without access to the Android build
tools. Expect the first GitHub Actions run to show a few compile errors. Fix them, or send the log to Claude.

## Get it building

1. Create a GitHub repository and push this folder to it (the branch must be `main`).
2. Open the **Actions** tab. The *Build* workflow runs on every push and uploads a debug APK.
   If it fails, open the log. The first red line is usually the real error.

## Signing (needed once, for releases)

Android only installs an update when it is signed with the same key as the installed app.
Create one key, keep it safe, and never commit it.

```bash
keytool -genkeypair -v -keystore hearth.jks -alias hearth \
  -keyalg RSA -keysize 4096 -validity 36500
base64 -w0 hearth.jks > hearth.jks.base64      # on macOS: base64 -i hearth.jks
```

In the repository go to **Settings, Secrets and variables, Actions** and add four secrets:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | contents of `hearth.jks.base64` |
| `KEYSTORE_PASSWORD` | the keystore password |
| `KEY_ALIAS` | `hearth` |
| `KEY_PASSWORD` | the key password |

Back up `hearth.jks` somewhere private. If you lose it, nobody can update an installed Hearth.

## Publishing a release

```bash
git tag v0.1.0
git push origin v0.1.0
```

The *Release* workflow builds a signed APK and publishes `Hearth-v0.1.0.apk` and
`Hearth-v0.1.0.apk.sha256` on the GitHub Releases page. A tag with a dash (`v0.2.0-beta.1`) becomes a pre-release.
Hearth is distributed only through GitHub. The in-app updater downloads the APK and compares its SHA-256 with the
published one before it offers to install.

## First start on the device

1. Install the APK (allow installs from your browser or file manager when Android asks).
2. Follow the four setup steps. Grant **All files access** so Hearth can read your ROM folders.
3. Pick your ROM folder. Hearth adds every platform folder it recognises (`snes`, `psx`, `switch` and so on).
4. In Settings, Artwork, add an API key for SteamGridDB or TheGamesDB.
5. Optional: Settings, Controls, Home app, to start Hearth when you press Home. Shortcut based launching
   (Peanuts Native, DroidDeck, Winlator) only works when Hearth is the home app.

## What is solid and what is not

| Area | State |
| --- | --- |
| RetroArch launch | The command form comes from the Pegasus documentation. Most likely to work. |
| Every other emulator | Written from memory and **not verified**. They are marked "not verified" in the app. |
| Azahar Plus, Azahar RF, Eden | Found by app name, started through an intent that Android resolves at launch time. |
| Peanuts Native | No documented external launch. Hearth tries a home screen shortcut that matches the game title, then a shortcut you teach it once per game, then just opens the app. |
| GameNative | Games come from GameNative's frontend export: set the export folder as the PC platform's folder and scan. Files are read as `<Title>.<store>` with the game id inside. The launch action and `game_source` come from GameNative's source. The `app_id` extra name and the exact file content are not verified. Games can also be added by hand. |
| DroidDeck, Winlator | Shortcut based. Hearth must be the home app. |
| ScreenScraper | Not set up. It needs developer credentials. SteamGridDB and TheGamesDB work with a key. |
| RetroArch cores and BIOS | Hearth cannot see RetroArch's private folder, so it cannot warn about a missing core. |

When a game does not start: Settings, Updates and info, **Copy launch log**. The log shows the exact intent that Hearth
sent, which is what you need to fix a launch command in the platform's *Launch command* editor.

## Safety choices

- Launch commands are parsed into an Android intent. Nothing is ever run through a shell.
- Launch profiles from the internet are never applied silently. Hearth shows what each one starts and asks first.
- API keys stay in the app's private storage and are left out of backups unless you turn that on.
- Releases are signed with your key and published with a SHA-256 that the app checks.

## Project layout

```
app/src/main/kotlin/app/hearth/home/
  Models.kt  Catalog.kt  Store.kt      data, platform and emulator lists, saving
  LaunchEngine.kt                      intents, command parser, shortcuts
  Scanner.kt  Scrapers.kt  Importers.kt  Backup.kt  Updater.kt  Net.kt
  MainActivity.kt  PinShortcutActivity.kt  InputBus.kt  AppViewModel.kt
  ui/  UiKit.kt  Common.kt  ScreensMain.kt  ScreensSettings.kt  Dialogs.kt  AppRoot.kt
.github/workflows/build.yml  release.yml
```

Gradle 8.10.2 is installed by the workflow, so the repository has no Gradle wrapper.
To build locally, install Android Studio and open the folder.
