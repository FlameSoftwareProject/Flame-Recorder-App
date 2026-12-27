package app.flameproject.recorder.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "recorder_settings")

/**
 * Persists appearance, recording defaults, and per-provider AI configuration.
 */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val providers = AiProviderType.entries.associateWith { provider ->
            AiProviderConfig(
                apiKey = prefs[stringPreferencesKey("${provider.name.lowercase()}_api_key")].orEmpty(),
                baseUrl = prefs[stringPreferencesKey("${provider.name.lowercase()}_base_url")].orEmpty(),
                model = prefs[stringPreferencesKey("${provider.name.lowercase()}_model")].orEmpty()
            )
        }
        UserPreferences(
            darkMode = parseEnum(prefs[stringPreferencesKey("dark_mode")], DarkModePreference.SYSTEM),
            pureBlack = prefs[booleanPreferencesKey("pure_black")] ?: false,
            paletteSeed = parseEnum(prefs[stringPreferencesKey("palette_seed")], PaletteSeed.DYNAMIC),
            paletteStyle = parseEnum(prefs[stringPreferencesKey("palette_style")], PaletteStyle.TONAL_SPOT),
            customColorHex = prefs[stringPreferencesKey("custom_hex")] ?: "#009688",
            language = parseEnum(prefs[stringPreferencesKey("language")], AppLanguage.SYSTEM),
            defaultFormat = parseEnum(prefs[stringPreferencesKey("default_format")], AudioFormat.M4A),
            defaultQuality = parseEnum(prefs[stringPreferencesKey("default_quality")], QualityPreset.MEDIUM),
            defaultSource = parseEnum(prefs[stringPreferencesKey("default_source")], AudioSourceOption.DEFAULT),
            customTreeUri = prefs[stringPreferencesKey("custom_tree_uri")]?.takeIf { it.isNotBlank() },
            activeAiProvider = parseEnum(prefs[stringPreferencesKey("active_ai_provider")], AiProviderType.GOOGLE),
            aiProviders = providers
        )
    }

    suspend fun setDarkMode(value: DarkModePreference) = editString("dark_mode", value.name)
    suspend fun setPureBlack(value: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("pure_black")] = value }
    }
    suspend fun setPaletteSeed(value: PaletteSeed) = editString("palette_seed", value.name)
    suspend fun setPaletteStyle(value: PaletteStyle) = editString("palette_style", value.name)
    suspend fun setCustomColorHex(value: String) = editString("custom_hex", value)
    suspend fun setLanguage(value: AppLanguage) = editString("language", value.name)
    suspend fun setDefaultFormat(value: AudioFormat) = editString("default_format", value.name)
    suspend fun setDefaultQuality(value: QualityPreset) = editString("default_quality", value.name)
    suspend fun setDefaultSource(value: AudioSourceOption) = editString("default_source", value.name)

    suspend fun setCustomTreeUri(value: String?) {
        dataStore.edit { prefs ->
            if (value.isNullOrBlank()) {
                prefs.remove(stringPreferencesKey("custom_tree_uri"))
            } else {
                prefs[stringPreferencesKey("custom_tree_uri")] = value
            }
        }
    }
    suspend fun setActiveAiProvider(value: AiProviderType) = editString("active_ai_provider", value.name)

    suspend fun updateAiConfig(provider: AiProviderType, config: AiProviderConfig) {
        val prefix = provider.name.lowercase()
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("${prefix}_api_key")] = config.apiKey
            prefs[stringPreferencesKey("${prefix}_base_url")] = config.baseUrl
            prefs[stringPreferencesKey("${prefix}_model")] = config.model
        }
    }

    private suspend fun editString(key: String, value: String) {
        dataStore.edit { it[stringPreferencesKey(key)] = value }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
