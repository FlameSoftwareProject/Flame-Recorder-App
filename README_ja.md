<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*Material 3 Expressiveで構築されたオープンソースのAndroidボイスレコーダー — フォアグラウンドサービス録音、フォルダ整理とドラッグ並べ替え、柔軟なストレージ、BYOK AI文字起こし。*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

[English](./README.md) | [简体中文](./README_zh-Hans.md) | [繁體中文](./README_zh-Hant.md) | **日本語** | [한국어](./README_ko.md) | [Español](./README_es.md) | [Русский](./README_ru.md)

</div>


> 翻訳はアプリがサポートする7言語と一致しています。

---

## 機能プレビュー

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-ja.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-ja.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## 機能

| 機能 | 詳細 |
| --- | --- |
| **録音**<br>フォアグラウンドサービスの録音（停止/再開対応）、5種類の入力ソース、スライダーで切り替え可能な5段階の品質、現在の入力レベル波形。形式：M4A、MP3（トランスコード、システムエンコーダがない場合はM4Aへフォールバック）、WAV。 | **ライブラリとフォルダ**<br>折りたたみ可能なフォルダを最上部に固定しA-Z/Z-Aソート、破線のドロッププレビュー付きドラッグ並べ替え、再生・名前変更・共有、30日間のゴミ箱からの復元。 |
| **柔軟なストレージ**<br>デフォルトではMediaStoreの `Music/FlameRecorder` に保存され、システムピッカーで任意のフォルダも選択可能。ファイルは選んだ場所に留まります。 | **一括操作**<br>複数選択してフォルダ間移動、単一zipでの共有（`FlameRecorderBatch_yyyymmdd_hhmmss.zip`）、まとめて削除。 |
| **AI文字起こし（BYOK）**<br>環境音の注釈を含む忠実なトランスクリプトと短い要約を、ご自身のAPIキーでGoogle Gemini、OpenAI、通義千問、OpenRouter、または任意のOpenAI互換エンドポイントで生成。キーは端末上のみに保存されます。 | **Material 3 Expressiveテーマ**<br>厳選シードまたは独自の16進数からのHCTダイナミックカラー、4つのパレットスタイル（Tonal Spot、Fidelity、Expressive、Vibrant）、全体を通じた形状モーフィングとスプリングモーション、ライト/ダーク/AMOLEDブラックモード。 |
| **アプリ内アップデート確認**<br>「情報 → アップデートを確認」でGitHub Releasesを直接照会。外部サービスは介しません。 | **7言語**<br>English、简体中文、繁體中文、日本語、한국어、Español、Русский。 |

## ダウンロード

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

デバイスのアーキテクチャに合ったAPKをインストールしてください（ほとんどのスマートフォンはarm64-v8a）。各リリースではarm64-v8a、armeabi-v7a、x86、x86_64ビルドを提供します。

ブラウザで先に試したいですか？公式**[Web版](https://flameproject.app/recorder)**はインストール不要で使えます — 短縮リンク：**[flpr.dev/rec](https://flpr.dev/rec)**。

## ソースからビルド

必要な環境：Android Studio（新しいバージョン）、JDK 17、Android SDK 37。

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

署名付きリリースビルドを行うには、`keystore.properties.example`を`keystore.properties`にコピーし、ご自身のキーストアを指定してください（どちらもgitignore対象です。コミットしないでください）。指定しない場合、リリースビルドは署名されません。

**最低サポートバージョン：** Android 12L（API 32）

**技術スタック:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## 標準ストレージとAIプロバイダー

| 用途 | デフォルト値 |
| --- | --- |
| 録音ストレージ | `Music/FlameRecorder`（MediaStore）、またはお選びの任意フォルダ |
| ゴミ箱 | `Music/FlameRecorder/RecycleBin`（30日間保持） |
| AIプロバイダー（BYOK） | Google Gemini · OpenAI · 通義千問 · OpenRouter · カスタムOpenAI互換エンドポイント |

共有する場合、または明示的にAI分析を依頼する場合を除き、録音が選んだストレージを離れることはありません。

## プライバシー

Flame Recorderは録音とメタデータを端末上のみに保存します。音声がAIプロバイダーに送信されるのは、ご自身のAPIキーで明示的に分析を依頼した場合のみで、設定したプロバイダーに限ります。解析、追跡、広告、アカウント登録はありません。

## ライセンス

このプロジェクトは [Apache License 2.0](./LICENSE) の下で公開されています。
