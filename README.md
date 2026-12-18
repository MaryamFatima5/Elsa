<div align="center">

<img src="docs/elsa-icon.gif" alt="Elsa Voice Assistant Animated Icon" width="140" />

# Elsa Voice Assistant

**Your cute, fast, offline-first bilingual voice friend for Android.**

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Version](https://img.shields.io/badge/Version-1.0.0-FF7DB8?style=flat-square)](https://github.com/MaryamFatima5/Elsa/releases)
[![Bilingual](https://img.shields.io/badge/Languages-English%20%7C%20%D8%A7%D8%B1%D8%AF%D9%88-6C4BD8?style=flat-square)](#supported-voice-commands)

[Download APK from Releases](https://github.com/MaryamFatima5/Elsa/releases)

</div>

---

## Overview

**Elsa** is a lightweight Android voice assistant designed for effortless hands-free device control. Built around Android's native on-device and offline `SpeechRecognizer`, Elsa executes everyday actions—from toggling the flashlight and setting alarms to placing calls and opening apps—whether your internet connection is on or off.

---

## Screenshots

<div align="center">

| App Icon | Main Interface |
| :---: | :---: |
| <img src="docs/elsa-icon.gif" alt="Elsa App Icon" width="180" /> | <img src="docs/elsa-interface.jpg" alt="Elsa Main Interface" width="240" /> |

</div>

---

## Key Features

- **Always-Offline Voice Recognition**: Powered by Android's built-in on-device recognizer (`OnDeviceSpeechRecognizer` on Android 13+ with `EXTRA_PREFER_OFFLINE` fallback), working smoothly regardless of internet availability.
- **One-Tap Control**: Clean, distraction-free **Tap and Speak** interface with real-time status feedback.
- **Interactive Animated Avatar**: Custom `ElsaView` canvas character that blinks, pulses while listening, animates while speaking, and celebrates completed commands.
- **Bilingual Support (English & اردو)**: Switch between English and Urdu with a single tap.
- **Optional Voice Replies**: Toggle spoken `TextToSpeech` responses on or off anytime.

---

## Supported Voice Commands

| Action | English Examples | Urdu Examples |
| :--- | :--- | :--- |
| **Flashlight** | `"Turn on flashlight"`, `"Turn off torch"` | `"ٹارچ آن کرو"`, `"لائٹ بند کرو"` |
| **Alarms** | `"Set alarm for 7 30 am"`, `"Set alarm for seven thirty"` | `"الارم سات بجے لگاؤ"` |
| **Phone Calls** | `"Call Ali"`, `"Dial 03001234567"` | `"امی کو کال کرو"` |
| **Open Apps & Camera** | `"Open WhatsApp"`, `"Open camera"` | `"یوٹیوب کھولو"`, `"کیمرہ کھولو"` |
| **Volume Control** | `"Volume up"`, `"Volume down"`, `"Volume max"`, `"Mute"` | `"آواز بڑھا دو"`, `"آواز کم کرو"` |
| **Time, Date & Battery** | `"What is the time"`, `"What is the date"`, `"Battery level"` | `"وقت کیا ہوا ہے"`, `"بیٹری کتنی ہے"` |
| **Search** | `"Search cats on YouTube"`, `"Search weather"` | `"یوٹیوب پر نعت سرچ کرو"` |

---

## Requirements & Permissions

- **Minimum Android Version**: Android 7.0 (API 24) or higher
- **Target SDK**: Android API 37
- **Device Speech Pack**: Offline speech recognition language data enabled in Android device settings
- **Permissions**:
  - `RECORD_AUDIO` — Required for capturing voice commands
  - `SET_ALARM` — Required for creating alarms
  - `CALL_PHONE` & `READ_CONTACTS` — Optional, used for voice calling by contact name or number

---

## Project Structure

```text
app/src/main/java/com/example/elsa/
├── MainActivity.kt      # Main UI, language/TTS toggles, and offline SpeechRecognizer flow
├── CommandHandler.kt    # Bilingual command parsing and Android action execution
├── Speaker.kt           # TextToSpeech voice reply manager
└── ElsaView.kt          # Custom animated Elsa character view
```

---

## Download

Grab the latest release build directly from the [**Releases**](https://github.com/MaryamFatima5/Elsa/releases) section.
