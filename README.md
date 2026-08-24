# Jarvis

Android voice bridge for ChatGPT — speech-to-text, ChatGPT app automation, response compression and text-to-speech.

## Status

The Android bootstrap is in place with Kotlin, Jetpack Compose, a single interaction screen and module boundaries for the MVP.

Push-to-talk transcription is functional using Android's speech recognition service. The app requests microphone permission at runtime, shows partial and final transcription, and supports stopping, cancelling, discarding and retrying after readable timeout or recognition errors. Wake-word detection and continuous listening are intentionally out of scope.

ChatGPT automation, response compression and text-to-speech are not implemented yet.

## Requirements

- Android Studio with JDK 17 or newer
- Android SDK Platform 36
- An Android device or emulator running Android 8.0 (API 26) or newer
- USB debugging enabled when installing on a physical device

## Local setup

1. Clone the repository and open it in Android Studio.
2. Copy `local.properties.example` to `local.properties`.
3. Set `sdk.dir` in `local.properties` to your Android SDK path. Use forward slashes on Windows.
4. Keep compressor URLs and credentials only in the untracked `local.properties` file. The sample values are placeholders and are not used by this bootstrap.
5. Build the debug APK:

   ```powershell
   .\gradlew.bat assembleDebug
   ```

6. With a device connected, install the debug build:

   ```powershell
   .\gradlew.bat installDebug
   ```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Modules

- `app`: Android entry point and application manifest
- `ui`: Compose screen and interaction state model
- `voice`: push-to-talk and speech recognition boundary
- `chatgptbridge`: isolated boundary for ChatGPT Android accessibility automation
- `compressor`: stateless response compression boundary
- `tts`: spoken output boundary

## Interaction states

The UI models the complete MVP pipeline:

`idle → listening → transcribing → sending → waiting → compressing → speaking → idle`

Any stage may transition to `error`; the error presentation provides a clear retry action.

## Speech providers

The current Android integration uses the system `SpeechRecognizer` so the push-to-talk flow works without storing a third-party API credential in the app.

Gemini is planned as an optional high-quality transcription and text-to-speech provider. Its API key must live in a secure backend or serverless proxy and must never be embedded in the APK, source code, Gradle properties or `local.properties`. The Android client will send only the audio needed for the active request to that proxy.

## Public repository safety

Do not commit tokens, API keys, signing keys, personal data, conversation dumps, `local.properties`, `.env` files or `google-services.json`. Use only placeholders in tracked example files.
