# Elsa Voice Assistant

**Elsa** is a lightweight, bilingual (English and Urdu) Android voice assistant that uses your device's built-in offline speech recognition to perform everyday phone actions quickly without requiring an internet connection.

---

## Features

- **Offline Voice Recognition**: Uses Android's built-in on-device / offline `SpeechRecognizer` (`createOnDeviceSpeechRecognizer` on Android 13+ with `EXTRA_PREFER_OFFLINE` fallback) so voice commands work whether your internet is on or off.
- **One-Tap Voice Control**: Clean, single-button **Tap and Speak** interface with an animated Elsa character (`ElsaView`) that reacts while listening, speaking, and completing commands.
- **Bilingual Support (English & Urdu)**: Switch between **English** and **اردو** directly from the main screen.
- **Optional Spoken Replies**: Toggle voice feedback on or off using Android `TextToSpeech`.
- **Supported Voice Commands**:
  - **Flashlight**: `"Turn on flashlight"`, `"Turn off torch"`, `"ٹارچ آن کرو"`, `"لائٹ بند کرو"`
  - **Alarms**: `"Set alarm for 7 30 am"`, `"Set alarm for seven thirty"`, `"الارم سات بجے لگاؤ"`
  - **Phone Calls**: `"Call Ali"`, `"Dial 03001234567"`
  - **Open Apps & Camera**: `"Open WhatsApp"`, `"Open camera"`, `"یوٹیوب کھولو"`
  - **Volume Control**: `"Volume up"`, `"Volume down"`, `"Volume max"`, `"Mute"`
  - **Time, Date & Battery**: `"What is the time"`, `"What is the date"`, `"Battery level"`
  - **Search**: `"Search cats on YouTube"`, `"Search weather"`

---

## Requirements

- **Android Version**: Android 7.0 (API level 24) or higher (`targetSdk` 37)
- **Device Speech Pack**: An offline speech recognition language pack installed in your device's speech/language settings (for example, `English (US)`).
- **Permissions**:
  - `RECORD_AUDIO` — required for voice input
  - `SET_ALARM` — required for setting alarms
  - `CALL_PHONE` & `READ_CONTACTS` — optional, used only for voice calling by contact name or number

---

## Installation

### Option 1: Install the Release APK
1. Download `Elsa-v1.0.0.apk` from the **Releases** page.
2. Open the APK on your Android device and allow installation from your browser or file manager if prompted.
3. Launch **Elsa**, grant Microphone permission when asked, and tap **Tap and Speak**.

### Option 2: Build from Source
1. Clone the repository:
   ```bash
   git clone https://github.com/<your-username>/Elsa-Voice-Assistant.git
   cd Elsa-Voice-Assistant
   ```
2. Open the project in **Android Studio** (or build via Gradle wrapper):
   ```bash
   ./gradlew assembleDebug
   ```
3. To build a signed release APK, create a local `keystore.properties` file in the project root (excluded from Git):
   ```properties
   storeFile=path/to/your-release-key.jks
   storePassword=your-store-password
   keyAlias=your-key-alias
   keyPassword=your-key-password
   ```
   Then run:
   ```bash
   ./gradlew assembleRelease
   ```

---

## Project Structure

- `app/src/main/java/com/example/elsa/MainActivity.kt` — Main UI and offline `SpeechRecognizer` flow
- `app/src/main/java/com/example/elsa/CommandHandler.kt` — Voice command parsing and Android action execution
- `app/src/main/java/com/example/elsa/Speaker.kt` — `TextToSpeech` voice reply manager
- `app/src/main/java/com/example/elsa/ElsaView.kt` — Custom animated Elsa avatar view
- `app/src/main/res/layout/activity_main.xml` — Main screen layout
