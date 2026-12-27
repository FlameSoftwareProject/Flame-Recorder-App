package app.flameproject.recorder.data.local

enum class DarkModePreference {
    SYSTEM,
    LIGHT,
    DARK
}

enum class PaletteSeed {
    DYNAMIC,
    LAVENDER,
    MINT,
    MATCHA,
    MARIGOLD,
    ROSE,
    OCEAN,
    CUSTOM
}

enum class PaletteStyle {
    TONAL_SPOT,
    FIDELITY,
    EXPRESSIVE,
    VIBRANT
}

enum class AppLanguage(val code: String) {
    SYSTEM(""),
    EN("en"),
    ZH_HANS("zh-Hans"),
    ZH_HANT("zh-Hant"),
    JA("ja"),
    KO("ko"),
    RU("ru"),
    ES("es")
}

enum class AudioFormat {
    M4A,
    MP3,
    WAV;

    val extension: String
        get() = when (this) {
            M4A -> "m4a"
            MP3 -> "mp3"
            WAV -> "wav"
        }

    val mimeType: String
        get() = when (this) {
            M4A -> "audio/mp4"
            MP3 -> "audio/mpeg"
            WAV -> "audio/x-wav"
        }

    companion object {
        fun fromMimeOrExtension(mime: String?, name: String?): AudioFormat {
            val lowerMime = mime?.lowercase().orEmpty()
            val lowerName = name?.lowercase().orEmpty()
            return when {
                lowerName.endsWith(".mp3") -> MP3
                lowerName.endsWith(".wav") -> WAV
                lowerName.endsWith(".m4a") -> M4A
                lowerMime.contains("wav") -> WAV
                lowerMime.contains("mpeg") -> MP3
                else -> M4A
            }
        }
    }
}

enum class QualityPreset(
    val sampleRate: Int,
    val channels: Int,
    val bitRateKbps: Int
) {
    ULTRA_LOW(sampleRate = 8000, channels = 1, bitRateKbps = 16),
    LOW(sampleRate = 16000, channels = 1, bitRateKbps = 32),
    MEDIUM(sampleRate = 44100, channels = 1, bitRateKbps = 96),
    HIGH(sampleRate = 44100, channels = 2, bitRateKbps = 192),
    ULTRA_HIGH(sampleRate = 48000, channels = 2, bitRateKbps = 256)
}

enum class AudioSourceOption(val androidSource: Int) {
    DEFAULT(0),
    MIC(1),
    CAMCORDER(5),
    VOICE_RECOGNITION(6),
    UNPROCESSED(9)
}

enum class AiProviderType {
    GOOGLE,
    OPENAI,
    QWEN,
    OPENROUTER,
    CUSTOM
}

data class AiProviderConfig(
    val apiKey: String = "",
    val baseUrl: String = "",
    val model: String = ""
)

data class UserPreferences(
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val pureBlack: Boolean = false,
    val paletteSeed: PaletteSeed = PaletteSeed.DYNAMIC,
    val paletteStyle: PaletteStyle = PaletteStyle.TONAL_SPOT,
    val customColorHex: String = "#009688",
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultFormat: AudioFormat = AudioFormat.M4A,
    val defaultQuality: QualityPreset = QualityPreset.MEDIUM,
    val defaultSource: AudioSourceOption = AudioSourceOption.DEFAULT,
    val customTreeUri: String? = null,
    val activeAiProvider: AiProviderType = AiProviderType.GOOGLE,
    val aiProviders: Map<AiProviderType, AiProviderConfig> = emptyMap()
) {
    fun aiConfig(provider: AiProviderType): AiProviderConfig =
        aiProviders[provider] ?: AiProviderConfig()
}
