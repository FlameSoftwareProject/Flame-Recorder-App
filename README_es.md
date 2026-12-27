<div align="center">

<img src="./docs/images/banner.png" width="100%" alt="Flame Recorder">

</div>

<h1 align="center">Flame Recorder</h1>

<div align="center">

*Una grabadora de voz de Android de código abierto creada con Material 3 Expressive: grabación con servicio en primer plano, carpetas plegables con reordenación por arrastre, almacenamiento flexible y transcripción con IA BYOK.*

</div>


<div align="center">

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android_12L%2B-green)
![Language](https://img.shields.io/badge/Language-Kotlin-orange)

</div>

<div align="center">

[English](./README.md) | [简体中文](./README_zh-Hans.md) | [繁體中文](./README_zh-Hant.md) | [日本語](./README_ja.md) | [한국어](./README_ko.md) | **Español** | [Русский](./README_ru.md)

</div>


> Las traducciones cubren los mismos 7 idiomas que la propia aplicación.

---

## Capturas de pantalla

<div align="center">
<table>
<tr>
<td><img src="./docs/images/record-es.jpg" width="210" alt="Recording"></td>
<td><img src="./docs/images/library-es.jpg" width="210" alt="Library"></td>
</tr>
</table>
</div>

## Características

| Característica | Detalles |
| --- | --- |
| **Grabación**<br>grabación con servicio en primer plano con pausa/reanudación, cinco fuentes de entrada, cinco niveles de calidad ajustables con un control deslizante en la página de grabación y una forma de onda del nivel actual en vivo. Formatos: M4A, MP3 (transcodificado, con retroceso a M4A si no existe un codificador en el sistema) y WAV. | **Biblioteca y carpetas**<br>carpetas plegables fijadas en la parte superior con ordenación A-Z/Z-A, reordenación por arrastre con vista previa punteada del destino, reproducción, renombrar, compartir y papelera de reciclaje de 30 días con restauración. |
| **Almacenamiento flexible**<br>las grabaciones van a `Music/FlameRecorder` en MediaStore por defecto, o a cualquier carpeta que elijas con el selector del sistema; los archivos permanecen donde los pones. | **Acciones por lotes**<br>selección múltiple para mover entre carpetas, compartir como un único zip (`FlameRecorderBatch_yyyymmdd_hhmmss.zip`) o eliminar de una vez. |
| **Transcripción con IA (BYOK)**<br>transcripción fiel con anotación de sonidos ambientales en línea y un resumen breve, usando tu propia clave de API para Google Gemini, OpenAI, Qwen, OpenRouter o cualquier endpoint compatible con OpenAI. Las claves se guardan solo en el dispositivo. | **Temas Material 3 Expressive**<br>color dinámico HCT desde semillas seleccionadas o tu propio hexadecimal, cuatro estilos de paleta (Tonal Spot, Fidelity, Expressive, Vibrant), morphing de formas y movimiento con resortes en toda la interfaz, modos claro/oscuro/AMOLED negro. |
| **Actualizaciones dentro de la app**<br>consulta GitHub Releases desde Acerca de; no interviene ningún servicio externo. | **7 idiomas**<br>English, 简体中文, 繁體中文, 日本語, 한국어, Español, Русский. |

## Descarga

[<img src="./assets/badges/get-it-on-github.svg" alt="Get it on GitHub Release" width="200">](https://github.com/FlameSoftwareProject/Flame-Recorder-App/releases)

Instala el APK que coincida con la arquitectura de tu dispositivo (arm64-v8a para la mayoría de los teléfonos). Cada versión publica compilaciones arm64-v8a, armeabi-v7a, x86 y x86_64.

¿Prefieres probar la grabación en el navegador primero? La **[versión web](https://flameproject.app/recorder)** oficial no requiere instalación — enlace corto: **[flpr.dev/rec](https://flpr.dev/rec)**.

## Compilar desde el código fuente

Requisitos: Android Studio (versión reciente), JDK 17, Android SDK 37.

```bash
git clone https://github.com/FlameSoftwareProject/Flame-Recorder-App.git
cd Flame-Recorder-App
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Para una compilación de release firmada, copia `keystore.properties.example` a `keystore.properties` y apúntalo a tu propio almacén de claves (ambos están en .gitignore; nunca los confirmes). Sin él, las compilaciones de release quedan sin firmar.

**Versión mínima compatible:** Android 12L (API 32)

**Stack tecnológico:** Kotlin · Jetpack Compose (Material 3 Expressive) · MediaRecorder & MediaCodec · OkHttp · DataStore · kotlinx.serialization · Material color utilities (Google HCT)

## Almacenamiento y proveedores de IA predeterminados

| Propósito | Predeterminado |
| --- | --- |
| Almacenamiento de grabaciones | `Music/FlameRecorder` (MediaStore) o cualquier carpeta que elijas |
| Papelera de reciclaje | `Music/FlameRecorder/RecycleBin` (retención de 30 días) |
| Proveedores de IA (BYOK) | Google Gemini · OpenAI · Qwen · OpenRouter · endpoint personalizado compatible con OpenAI |

Las grabaciones nunca salen del almacenamiento elegido a menos que las compartas o solicites explícitamente un análisis con IA.

## Privacidad

Flame Recorder conserva las grabaciones y sus metadatos solo en tu dispositivo. El audio se envía a un proveedor de IA únicamente cuando solicitas explícitamente un análisis con tu propia clave de API, y solo al proveedor que hayas configurado. Sin analítica, sin rastreo, sin anuncios, sin cuenta.

## Licencia

Licenciado bajo la [Apache License 2.0](./LICENSE).
