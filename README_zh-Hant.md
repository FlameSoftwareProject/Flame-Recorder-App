<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*一款使用 Material 3 Expressive 建置的開源 Android 錄音應用程式 — 前景服務錄音、資料夾分組與拖拽排序、彈性儲存，以及自備金鑰的 AI 轉寫。*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

[English](./README.md) | [简体中文](./README_zh-Hans.md) | **繁體中文** | [日本語](./README_ja.md) | [한국어](./README_ko.md) | [Español](./README_es.md) | [Русский](./README_ru.md)

</div>


> 翻譯版本與應用程式支援的 7 種語言保持一致。

---

## 功能預覽

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-zh_hant.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-zh_hant.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## 功能特性

| 功能 | 說明 |
| --- | --- |
| **錄音**<br>前景服務錄音，支援暫停/繼續、5 種輸入來源、5 檔品質（錄音頁滑桿調節）與即時目前電平波形。格式：M4A、MP3（轉碼，系統無編碼器時回退 M4A）、WAV。 | **資料庫與資料夾**<br>資料夾置頂可折疊，支援 A-Z/Z-A 排序；拖拽排序附虛線落點預覽；播放、重新命名、分享，30 天回收站可還原。 |
| **彈性儲存**<br>預設存入 MediaStore 的 `Music/FlameRecorder`，也可透過系統選擇器指定任意資料夾，檔案只待在你選定的位置。 | **批次操作**<br>多選後可批次移動、打包成單一 zip 分享（`FlameRecorderBatch_yyyymmdd_hhmmss.zip`），或一鍵刪除。 |
| **AI 轉寫（BYOK）**<br>忠實轉寫（含括號內標註環境聲音）加簡短摘要，使用你自己的 API Key 呼叫 Google Gemini、OpenAI、通義千問、OpenRouter 或任意 OpenAI 相容端點，金鑰僅存本機。 | **Material 3 Expressive 主題**<br>基於 HCT 動態取色，支援精選種子色或自訂十六進位、四種調色風格（柔和/保真/表達/鮮豔）、全站形狀形變與彈簧動畫，淺色/深色/純黑模式。 |
| **應用程式內檢查更新**<br>在「關於 → 檢查更新」中直接查詢 GitHub Releases，不經過任何外部服務。 | **七種語言**<br>英語、简体中文、繁體中文、日本語、한국어、Español、Русский。 |

## 下載

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

安裝與裝置架構相符的 APK（大多數手機選 arm64-v8a）；每個版本都提供 arm64-v8a、armeabi-v7a、x86、x86_64 四個架構。

想先在瀏覽器裡體驗？官方 **[網頁版](https://flameproject.app/recorder)** 免安裝即可使用 — 短連結：**[flpr.dev/rec](https://flpr.dev/rec)**。

## 從原始碼建置

環境要求：Android Studio（較新版本均可）、JDK 17、Android SDK 37。

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

正式簽名建置：把 `keystore.properties.example` 複製為 `keystore.properties` 並填入你自己的簽名檔案路徑（兩者均已 gitignore，切勿提交）。不填寫時 release 包不簽名。

**最低支援版本：** Android 12L（API 32）

**技術堆疊:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## 預設儲存與 AI 提供商

| 用途 | 預設值 |
| --- | --- |
| 錄音儲存 | `Music/FlameRecorder`（MediaStore），也可指定任意資料夾 |
| 回收站 | `Music/FlameRecorder/RecycleBin`（保留 30 天） |
| AI 提供商（BYOK） | Google Gemini · OpenAI · 通義千問 · OpenRouter · 自訂 OpenAI 相容端點 |

錄音不會離開你所選的儲存位置，除非你主動分享或明確要求 AI 分析。

## 隱私權

焰火錄音只在本機保存錄音與中繼資料。只有當你使用自己的 API Key 主動發起分析時，音訊才會傳送到你設定的 AI 提供商。不整合統計、不追蹤、無廣告、無帳號系統。

## 授權條款

本專案使用 [Apache License 2.0](./LICENSE) 開源。
