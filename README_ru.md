<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*Открытый аудиоре рекордер для Android на Material 3 Expressive — запись через фоновую службу, папки со сворачиванием и перетаскиванием для сортировки, гибкое хранилище и транскрипция ИИ по вашему ключу (BYOK).*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

[English](./README.md) | [简体中文](./README_zh-Hans.md) | [繁體中文](./README_zh-Hant.md) | [日本語](./README_ja.md) | [한국어](./README_ko.md) | [Español](./README_es.md) | **Русский**

</div>


> Переводы охватывают те же 7 языков, что и само приложение.

---

## Скриншоты

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-ru.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-ru.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## Возможности

| Возможность | Подробнее |
| --- | --- |
| **Запись**<br>запись через фоновую службу с паузой/возобновлением, пять источников входа, пять уровней качества с ползунком на странице записи и живой волновой формой текущего уровня. Форматы: M4A, MP3 (перекодирование с откатом к M4A, если в системе нет кодера) и WAV. | **Медиатека и папки**<br>сворачиваемые папки вверху списка с сортировкой А-Я/Z-A, перетаскивание для изменения порядка с пунктирным предпросмотром места, воспроизведение, переименование, общий доступ и корзина на 30 дней с восстановлением. |
| **Гибкое хранилище**<br>по умолчанию записи сохраняются в MediaStore в `Music/FlameRecorder` или в любую папку, выбранную через системный picker; файлы остаются там, куда вы их положили. | **Пакетные действия**<br>множественный выбор для перемещения между папками, отправки одним zip-архивом (`FlameRecorderBatch_yyyymmdd_hhmmss.zip`) или удаления одним действием. |
| **Транскрипция ИИ (BYOK)**<br>точная расшифровка с inline-аннотациями окружающих звуков и краткое резюме с вашим собственным API-ключом для Google Gemini, OpenAI, Qwen, OpenRouter или любого совместимого с OpenAI endpoint. Ключи хранятся только на устройстве. | **Темы Material 3 Expressive**<br>динамический цвет HCT из готовых семян или вашего собственного hex, четыре стиля палитры (Tonal Spot, Fidelity, Expressive, Vibrant), морфинг форм и пружинная анимация по всему интерфейсу, светлая/тёмная/AMOLED-чёрная темы. |
| **Обновления в приложении**<br>проверка GitHub Releases из раздела «О приложении»; внешние сервисы не задействуются. | **7 языков**<br>English, 简体中文, 繁體中文, 日本語, 한국어, Español, Русский. |

## Скачать

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

Установите APK, соответствующий архитектуре вашего устройства (arm64-v8a для большинства телефонов). Каждый релиз публикует сборки arm64-v8a, armeabi-v7a, x86 и x86_64.

Хотите сначала попробовать запись в браузере? Официальная **[веб-версия](https://flameproject.app/recorder)** не требует установки — короткая ссылка: **[flpr.dev/rec](https://flpr.dev/rec)**.

## Сборка из исходного кода

Требования: Android Studio (свежая версия), JDK 17, Android SDK 37.

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Для подписанной релизной сборки скопируйте `keystore.properties.example` в `keystore.properties` и укажите свой ключ (оба файла в .gitignore — не коммитьте их). Без этого релизные сборки остаются неподписанными.

**Минимальная поддерживаемая версия:** Android 12L (API 32)

**Технологический стек:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## Хранилище и ИИ-провайдеры по умолчанию

| Назначение | По умолчанию |
| --- | --- |
| Хранилище записей | `Music/FlameRecorder` (MediaStore) или любая выбранная вами папка |
| Корзина | `Music/FlameRecorder/RecycleBin` (хранение 30 дней) |
| ИИ-провайдеры (BYOK) | Google Gemini · OpenAI · Qwen · OpenRouter · пользовательский endpoint, совместимый с OpenAI |

Записи никогда не покидают выбранное хранилище, пока вы сами не поделитесь ими или явно не запросите анализ ИИ.

## Конфиденциальность

Flame Recorder хранит записи и метаданные только на вашем устройстве. Аудио отправляется ИИ-провайдеру только по вашему явному запросу анализа собственным API-ключом и только настроенному провайдеру. Без аналитики, без отслеживания, без рекламы, без аккаунта.

## Лицензия

Лицензировано по [Apache License 2.0](./LICENSE).
