<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*Material 3 Expressive로 구축된 오픈소스 Android 음성 녹음 앱 — 포그라운드 서비스 녹음, 폴더 정리 및 드래그 정렬, 유연한 스토리지, BYOK AI 전사.*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

[English](./README.md) | [简体中文](./README_zh-Hans.md) | [繁體中文](./README_zh-Hant.md) | [日本語](./README_ja.md) | **한국어** | [Español](./README_es.md) | [Русский](./README_ru.md)

</div>


> 번역은 앱이 지원하는 7개 언어와 동일합니다.

---

## 스크린샷

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-ko.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-ko.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## 기능

| 기능 | 상세 |
| --- | --- |
| **녹음**<br>포그라운드 서비스 녹음(일시 정지/재개 지원), 5가지 입력 소스, 슬라이더로 조정 가능한 5단계 품질, 실시간 현재 레벨 파형. 형식: M4A, MP3(트랜스코드, 시스템 인코더가 없으면 M4A로 폴백), WAV. | **라이브러리 및 폴더**<br>상단에 고정되는 접을 수 있는 폴더와 A-Z/Z-A 정렬, 점선 드롭 미리보기와 함께 드래그 정렬, 재생·이름 변경·공유, 30일 휴지통 복원. |
| **유연한 스토리지**<br>기본값은 MediaStore의 `Music/FlameRecorder`이며, 시스템 선택기로 원하는 폴더를 지정할 수도 있습니다. 파일은 선택한 위치에 그대로 있습니다. | **일괄 작업**<br>다중 선택으로 폴더 간 이동, 단일 zip 공유(`FlameRecorderBatch_yyyymmdd_hhmmss.zip`), 한 번에 삭제를 지원합니다. |
| **AI 전사 (BYOK)**<br>환경음 주석을 포함한 충실한 전사와 짧은 요약으로, 본인의 API 키로 Google Gemini, OpenAI, 통의천문, OpenRouter 또는 임의의 OpenAI 호환 엔드포인트를 사용합니다. 키는 기기에만 저장됩니다. | **Material 3 Expressive 테마**<br>엄선된 시드 또는 자체 16진수에서 파생되는 HCT 다이나믹 컬러, 4가지 팔레트 스타일(Tonal Spot, Fidelity, Expressive, Vibrant), 전체적인 형상 모핑과 스프링 모션, 라이트/다크/AMOLED 블랙 모드. |
| **앱 내 업데이트 확인**<br>‘정보 → 업데이트 확인’에서 GitHub Releases를 직접 조회합니다. 외부 서비스는 거치지 않습니다. | **7개 언어**<br>English, 简体中文, 繁體中文, 日本語, 한국어, Español, Русский. |

## 다운로드

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

기기 아키텍처와 일치하는 APK를 설치하세요(대부분의 스마트폰은 arm64-v8a). 각 릴리스마다 arm64-v8a, armeabi-v7a, x86, x86_64 빌드를 제공합니다.

먼저 브라우저에서 사용해 보고 싶다면 공식 **[웹 버전](https://flameproject.app/recorder)**이 설치 없이 제공됩니다 — 단축 링크: **[flpr.dev/rec](https://flpr.dev/rec)**.

## 소스에서 빌드

필요 조건: Android Studio(최신 버전), JDK 17, Android SDK 37.

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

서명된 릴리스 빌드를 만들려면 `keystore.properties.example`을 `keystore.properties`로 복사하고 본인의 키스토어를 지정하세요(둘 다 gitignore 대상입니다. 커밋하지 마세요). 지정하지 않으면 릴리스 빌드는 서명되지 않습니다.

**최소 지원 버전:** Android 12L(API 32)

**기술 스택:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## 기본 스토리지 및 AI 제공업체

| 용도 | 기본값 |
| --- | --- |
| 녹음 스토리지 | `Music/FlameRecorder`(MediaStore) 또는 선택한 폴더 |
| 휴지통 | `Music/FlameRecorder/RecycleBin`(30일 보관) |
| AI 제공업체(BYOK) | Google Gemini · OpenAI · 통의천문 · OpenRouter · 사용자 지정 OpenAI 호환 엔드포인트 |

공유하거나 명시적으로 AI 분석을 요청하지 않는 한, 녹음은 선택한 스토리지를 떠나지 않습니다.

## 개인정보 처리방침

Flame Recorder는 녹음과 메타데이터를 기기에만 저장합니다. 오디오가 AI 제공업체로 전송되는 경우는 본인의 API 키로 명시적으로 분석을 요청할 때뿐이며, 설정한 제공업체로만 전송됩니다. 분석, 추적, 광고, 계정은 없습니다.

## 라이선스

이 프로젝트는 [Apache License 2.0](./LICENSE)에 따라 라이선스가 부여됩니다.
