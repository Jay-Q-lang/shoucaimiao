package com.shoucaimiao.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shoucaimiao.app.data.remote.ExchangeRateJsonParser
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.notification.ReminderSettingsProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shoucaimiao_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式")
}

enum class ThemePalette {
    SLATE_INDIGO,
    LUCKY_AMBER,
    MINT_SAGE
}

data class AppSettings(
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val dailySummaryEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.SLATE_INDIGO,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val autostartConfirmed: Boolean = false,
    val badgeConfirmed: Boolean = false,
    val recentTaskLockConfirmed: Boolean = false,
    val exchangeRateTable: ExchangeRateTable = ExchangeRateTable(),
    val exchangeRatesUpdatedAtMs: Long = 0L,
    val vaultGraceTimeoutSeconds: Int = 60,
    // 第二阶段 AI 多模态录入配置预留位（绝不硬编码任何密钥）
    val aiApiBaseUrl: String = "",
    val aiModelName: String = ""
) {
    val formattedReminderTime: String
        get() = "%02d:%02d".format(reminderHour, reminderMinute)

    fun resolvedLanguage(): ResolvedLanguage = appLanguage.resolveEffective()
}

class SettingsDataStore(private val context: Context) : ReminderSettingsProvider {

    private object Keys {
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DAILY_SUMMARY_ENABLED = booleanPreferencesKey("daily_summary_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val AUTOSTART_CONFIRMED = booleanPreferencesKey("autostart_confirmed")
        val BADGE_CONFIRMED = booleanPreferencesKey("badge_confirmed")
        val RECENT_TASK_LOCK_CONFIRMED = booleanPreferencesKey("recent_task_lock_confirmed")
        val EXCHANGE_RATES_JSON = stringPreferencesKey("exchange_rates_json")
        val EXCHANGE_RATES_UPDATED_MS = longPreferencesKey("exchange_rates_updated_ms")
        val EXCHANGE_RATES_SOURCE = stringPreferencesKey("exchange_rates_source")
        val VAULT_GRACE_TIMEOUT_SECONDS = intPreferencesKey("vault_grace_timeout_seconds")
        // Phase 2 reserved keys
        val AI_API_BASE_URL = stringPreferencesKey("ai_api_base_url")
        val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val paletteStr = prefs[Keys.THEME_PALETTE] ?: ThemePalette.SLATE_INDIGO.name
        val palette = runCatching { ThemePalette.valueOf(paletteStr) }.getOrDefault(ThemePalette.SLATE_INDIGO)
        val langStr = prefs[Keys.APP_LANGUAGE] ?: AppLanguage.SYSTEM.name
        val appLang = runCatching { AppLanguage.valueOf(langStr) }.getOrDefault(AppLanguage.SYSTEM)
        val ratesJson = prefs[Keys.EXCHANGE_RATES_JSON] ?: ""
        val ratesUpdatedMs = prefs[Keys.EXCHANGE_RATES_UPDATED_MS] ?: 0L
        val ratesSource = prefs[Keys.EXCHANGE_RATES_SOURCE]
            ?: if (ratesUpdatedMs > 0L) "缓存实时汇率" else "内置参考汇率"
        val rateTable = ExchangeRateTable(
            cnyPerUnit = ExchangeRateJsonParser.decodeCacheMap(ratesJson),
            updatedAtEpochMs = ratesUpdatedMs,
            source = ratesSource
        )
        AppSettings(
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            dailySummaryEnabled = prefs[Keys.DAILY_SUMMARY_ENABLED] ?: false,
            themeMode = theme,
            themePalette = palette,
            appLanguage = appLang,
            autostartConfirmed = prefs[Keys.AUTOSTART_CONFIRMED] ?: false,
            badgeConfirmed = prefs[Keys.BADGE_CONFIRMED] ?: false,
            recentTaskLockConfirmed = prefs[Keys.RECENT_TASK_LOCK_CONFIRMED] ?: false,
            exchangeRateTable = rateTable,
            exchangeRatesUpdatedAtMs = ratesUpdatedMs,
            vaultGraceTimeoutSeconds = (prefs[Keys.VAULT_GRACE_TIMEOUT_SECONDS] ?: 60).let {
                if (it in setOf(0, 60, 300)) it else 60
            },
            aiApiBaseUrl = prefs[Keys.AI_API_BASE_URL] ?: "",
            aiModelName = prefs[Keys.AI_MODEL_NAME] ?: ""
        )
    }

    override suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun updateReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setDailySummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_SUMMARY_ENABLED] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PALETTE] = palette.name
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
        }
    }

    suspend fun setAutostartConfirmed(confirmed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTOSTART_CONFIRMED] = confirmed
        }
    }

    suspend fun setBadgeConfirmed(confirmed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BADGE_CONFIRMED] = confirmed
        }
    }

    suspend fun setRecentTaskLockConfirmed(confirmed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RECENT_TASK_LOCK_CONFIRMED] = confirmed
        }
    }

    suspend fun setVaultGraceTimeoutSeconds(seconds: Int) {
        val normalized = if (seconds in setOf(0, 60, 300)) seconds else 60
        context.dataStore.edit { prefs ->
            prefs[Keys.VAULT_GRACE_TIMEOUT_SECONDS] = normalized
        }
    }

    suspend fun updatePhase2AiConfigPlaceholder(baseUrl: String, modelName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AI_API_BASE_URL] = baseUrl.trim()
            prefs[Keys.AI_MODEL_NAME] = modelName.trim()
        }
    }

    suspend fun saveExchangeRates(ratesJson: String, updatedAtMs: Long, source: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EXCHANGE_RATES_JSON] = ratesJson
            prefs[Keys.EXCHANGE_RATES_UPDATED_MS] = updatedAtMs
            prefs[Keys.EXCHANGE_RATES_SOURCE] = source
        }
    }
}
