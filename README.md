# WHITE DECK — Android build 0.2

This is the next native Android milestone for WHITE DECK. It is a source project, **not a prebuilt APK**. The project has not yet been compiled or validated on the Nokia G310 5G, so treat this as a device-test build.

## What's included
- Native Kotlin Android app (minimum Android 8.0 / API 26)
- Android document picker for audio files on phone storage or a mounted USB drive
- Native playback using Android `MediaPlayer`
- Play/pause, seek, one cue point, four hot cues, whole-track loop, and playback speed control
- Minimal white WHITE DECK interface
- GitHub Actions workflow to build a debug APK in the cloud

## Build the APK from a phone
1. Create a private or public repository on GitHub.
2. Extract this ZIP on your phone.
3. Upload the *contents* of the extracted `WHITE_DECK_Android_0_2` folder to the repository (keep the folder structure; `settings.gradle.kts` should be at repository root).
4. Open the repository's **Actions** tab. Enable Actions if GitHub asks.
5. Run **Build WHITE DECK debug APK** from the Actions workflow, or push a commit to start it.
6. When the workflow finishes, open the run and download the `WHITE-DECK-debug-APK` artifact.
7. Extract the artifact and install `app-debug.apk` on the Nokia G310. Android may ask you to allow installation from that browser/file manager.

## Build with Android Studio
Open this folder as an existing Gradle project and run the `app` configuration, or use **Build > Build Bundle(s) / APK(s) > Build APK(s)**. Android Studio will download the required Gradle and Android SDK components.

## First device test
1. Install the APK.
2. Tap **LOAD AUDIO** and choose a known-good MP3 or WAV.
3. Test play, pause, seek, cue, hot cues, loop and speed.
4. Connect your USB-C audio adapter/interface and repeat playback.
5. Confirm that Android routes audio to the intended USB output. The app currently uses Android's normal system audio routing; it does not yet provide a dedicated output selector or guarantee professional low-latency performance.

## Important limitations
- This is an early native playback test, not a finished DJ-grade audio engine.
- Android `MediaPlayer` format support depends on the device and Android version.
- Pitch control changes playback speed and pitch together; it is not key-locked time-stretch.
- Loop currently repeats the whole track, not a user-defined beat loop.
- Hot cues are held in memory and reset when a different track is loaded or the app is closed.
- The jog wheel is currently a visual placeholder. No scratching or jog-wheel gesture handling is implemented.
- No waveform generation, BPM detection, beat grid, library database, or dual-deck sync yet.
- USB audio routing depends on the phone, adapter/interface, and Android's USB audio support.

## Technical baseline
- Kotlin 2.0.20
- Android Gradle Plugin 8.6.1
- Gradle 8.7
- compileSdk / targetSdk 35
- minSdk 26
