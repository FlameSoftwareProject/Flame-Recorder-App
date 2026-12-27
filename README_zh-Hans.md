<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*一款使用 Material 3 Expressive 构建的开源安卓录音应用 — 前台服务录音、文件夹分组与拖拽排序、灵活存储，以及自带密钥的 AI 转写。*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

[English](./README.md) | **简体中文** | [繁體中文](./README_zh-Hant.md) | [日本語](./README_ja.md) | [한국어](./README_ko.md) | [Español](./README_es.md) | [Русский](./README_ru.md)

</div>


> 翻译版本与应用支持的 7 种语言保持一致。

---

## 功能预览

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-zh_hans.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-zh_hans.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## 功能特性

| 功能 | 说明 |
| --- | --- |
| **录音**<br>前台服务录音，支持暂停/继续、5 种输入源、5 档质量（录音页滑杆调节）与实时当前电平波形。格式：M4A、MP3（转码，系统无编码器时回退 M4A）、WAV。 | **资料库与文件夹**<br>文件夹置顶可折叠，支持 A-Z/Z-A 排序；拖拽排序带虚线落点预览；播放、重命名、分享，30 天回收站可恢复。 |
| **灵活存储**<br>默认存入 MediaStore 的 `Music/FlameRecorder`，也可通过系统选择器指定任意文件夹，文件只待在你选定的位置。 | **批量操作**<br>多选后可批量移动、打包成单个 zip 分享（`FlameRecorderBatch_yyyymmdd_hhmmss.zip`），或一键删除。 |
| **AI 转写（BYOK）**<br>忠实转写（含括号内标注环境声音）加简短摘要，使用你自己的 API Key 调用 Google Gemini、OpenAI、通义千问、OpenRouter 或任意 OpenAI 兼容端点，密钥仅存本机。 | **Material 3 Expressive 主题**<br>基于 HCT 动态取色，支持精选种子色或自定义十六进制、四种调色风格（柔和/保真/表达/鲜艳）、全站形状形变与弹簧动画，浅色/深色/纯黑模式。 |
| **应用内检查更新**<br>在“关于 → 检查更新”中直接查询 GitHub Releases，不经过任何外部服务。 | **七种语言**<br>英语、简体中文、繁體中文、日本語、한국어、Español、Русский。 |

## 下载

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

安装与设备架构匹配的 APK（大多数手机选 arm64-v8a）；每个版本都提供 arm64-v8a、armeabi-v7a、x86、x86_64 四个架构。

想先在浏览器里体验？官方 **[网页版](https://flameproject.app/recorder)** 免安装即可使用 — 短链接：**[flpr.dev/rec](https://flpr.dev/rec)**。

## 从源码构建

环境要求：Android Studio（较新版本均可）、JDK 17、Android SDK 37。

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

正式签名构建：把 `keystore.properties.example` 复制为 `keystore.properties` 并填入你自己的签名文件路径（两者均已 gitignore，切勿提交）。不填写时 release 包不签名。

**最低支持版本：** Android 12L（API 32）

**技术栈:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## 存储与 AI 提供商

| 用途 | 默认值 |
| --- | --- |
| 录音存储 | `Music/FlameRecorder`（MediaStore），也可指定任意文件夹 |
| 回收站 | `Music/FlameRecorder/RecycleBin`（保留 30 天） |
| AI 提供商（BYOK） | Google Gemini · OpenAI · 通义千问 · OpenRouter · 自定义 OpenAI 兼容端点 |

录音不会离开你所选的存储位置，除非你主动分享或明确请求 AI 分析。

## 隐私

焰火录音只在本机保存录音与元数据。只有当你使用自己的 API Key 主动发起分析时，音频才会发送到你配置的 AI 提供商。不集成统计、不追踪、无广告、无账号系统。

## 许可证

本项目使用 [Apache License 2.0](./LICENSE) 开源。
