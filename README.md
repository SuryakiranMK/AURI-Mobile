# AURI for Android

AURI is the Android companion to [AURI PC](https://github.com/SuryakiranMK/AURI). It is an audio-first YouTube Music client with persistent playback state, playlists, downloads, lyrics, and an AURI Rust audio processor.

AURI Mobile began as a fork of [Metrolist](https://github.com/MetrolistGroup/Metrolist). The shared Kotlin Multiplatform code, licenses, and third-party notices remain in this repository. AURI-specific development is maintained by [SuryakiranMK](https://github.com/SuryakiranMK); see the [upstream contributor history](https://github.com/MetrolistGroup/Metrolist/graphs/contributors) for the people whose work is part of the fork.

## Install

Download an Android APK from [AURI Mobile releases](https://github.com/SuryakiranMK/AURI-Mobile/releases). The Android application ID is `com.auri.music`. Keep the same signing key when updating an existing installation so its library and playback state remain available.

## Build

Requirements: JDK, Android SDK and NDK, Rust, and the Android Rust targets configured in [`docs/development.md`](docs/development.md).

```powershell
$env:ANDROID_HOME = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Android\Sdk'
.\gradlew.bat :androidApp:assembleRelease
```

The `androidApp` module packages `libauri_core.so` from the checked-in `auri-core` crate. `shared` contains the multiplatform UI and data code; `listenTogetherProto` and `opusDecoder` provide synchronized playback and Opus decoding. Development checks are in [`docs/checks.md`](docs/checks.md).

## Scope

AURI for Android focuses on audio playback. Podcast discovery is retired; legacy episode records remain for saved queues and backups. Wrapped remains in the fork. The codebase also contains inherited multiplatform and cast paths that are being audited for retirement. Their presence does not imply that AURI PC implements those features.

## Credits and license

AURI Mobile is licensed under [GPL-3.0](LICENSE). It includes work from Metrolist and its contributors. Preserve the copyright headers, third-party licenses, and attribution files when redistributing or modifying the app.
