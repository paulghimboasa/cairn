# Contributing to Hearth

Thanks for helping. The most useful things are real-device reports.

## Reports
- **A game does not start:** Settings, Updates and info, **Copy launch log**, then open an *Emulator launch report*. The log shows the exact intent Hearth sent.
- **A bug:** use the *Bug report* template with your Hearth version, edition (standard or QAM) and device.
- **An idea:** use *Feature request* and say what device and emulator it is for.

## Code
1. Open an issue first, so we agree on the approach before you spend time.
2. Fork, make a branch, keep the change small and focused.
3. Build with Android Studio (Gradle 8.10.2, JDK 17, Android SDK 35). Pull requests are also built by GitHub Actions.
4. Match the existing style: Kotlin, Jetpack Compose, the UI kit in `ui/UiKit.kt`. Keep text short and plain.
5. Launch commands become intents. Never run anything through a shell.
6. Describe what you tested on a device in the pull request.

Contributions are made under the project's [GPL-3.0 license](LICENSE).
