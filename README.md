<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*An open-source Android voice recorder built with Material 3 Expressive — foreground-service recording, collapsible folders with drag-to-reorder, flexible storage, and BYOK AI transcription.*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

**English** | [简体中文](./README_zh-Hans.md) | [繁體中文](./README_zh-Hant.md) | [日本語](./README_ja.md) | [한국어](./README_ko.md) | [Español](./README_es.md) | [Русский](./README_ru.md)

</div>


> Translations cover the same 7 languages as the app itself.

---

## Screenshots

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-en.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-en.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## Features

| Feature | Details |
| --- | --- |
| **Recording**<br>foreground-service recording with pause/resume, five input sources, five quality presets with a slider on the record page, and a live current-level waveform. Formats: M4A, MP3 (transcoded, falling back to M4A when no system encoder exists) and WAV. | **Library & folders**<br>collapsible folders pinned to the top with A-Z/Z-A sorting, drag-to-reorder with a dashed drop preview, playback, rename, share, and a 30-day recycle bin with restore. |
| **Flexible storage**<br>recordings go to `Music/FlameRecorder` in MediaStore by default, or to any folder you pick with the system picker; files stay where you put them. | **Batch actions**<br>multi-select to move recordings between folders, share them as a single zip (`FlameRecorderBatch_yyyymmdd_hhmmss.zip`), or delete them in one go. |
| **AI transcription (BYOK)**<br>a faithful transcript with inline ambient-sound annotation plus a short summary, using your own API key for Google Gemini, OpenAI, Qwen, OpenRouter or any OpenAI-compatible endpoint. Keys are stored only on device. | **Material 3 Expressive theming**<br>HCT dynamic color from curated seeds or your own hex, four palette styles (Tonal Spot, Fidelity, Expressive, Vibrant), expressive shape morphing and spring motion throughout, light/dark/AMOLED black modes. |
| **In-app updates**<br>check GitHub Releases from About; no external service involved. | **7 languages**<br>English, 简体中文, 繁體中文, 日本語, 한국어, Español, Русский. |

## Download

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

Install the APK that matches your device architecture (arm64-v8a for most phones). Every release publishes arm64-v8a, armeabi-v7a, x86 and x86_64 builds.

Prefer to try recording in the browser first? The official **[web version](https://flameproject.app/recorder)** is a zero-install companion — short link: **[flpr.dev/rec](https://flpr.dev/rec)**.

## Build from Source

Requirements: Android Studio (recent version), JDK 17, Android SDK 37.

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

For a signed release build, copy `keystore.properties.example` to `keystore.properties` and point it at your own keystore (both are gitignored — never commit them). Without it, release builds are simply unsigned.

**Minimum supported version:** Android 12L (API 32)

**Tech stack:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## Storage & AI Providers

| Purpose | Default |
| --- | --- |
| Recording storage | `Music/FlameRecorder` (MediaStore), or any folder you pick |
| Recycle bin | `Music/FlameRecorder/RecycleBin` (30-day retention) |
| AI providers (BYOK) | Google Gemini · OpenAI · Qwen · OpenRouter · custom OpenAI-compatible endpoint |

Recordings never leave your chosen storage unless you share them or explicitly request AI analysis.

## Privacy

Flame Recorder keeps recordings and their metadata only on your device. Audio is sent to an AI provider only when you explicitly request analysis with your own API key, and only to the provider you configured. No analytics, no tracking, no ads, no account.

## License

Licensed under the [Apache License 2.0](./LICENSE).
