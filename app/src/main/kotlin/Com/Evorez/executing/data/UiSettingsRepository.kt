package Com.Evorez.executing.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AccentPresets
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.LedgerJson
import Com.Evorez.executing.core.ThemeMode
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.IOException

private val Context.executingUiSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ui_settings",
)

/**
 * Versioned visual-preferences store. It is deliberately separate from Room and from
 * the habit-oriented SettingsRepository; legacy appearance values are migrated once.
 */
class UiSettingsRepository(
    context: Context,
    private val legacySettings: SettingsRepository,
    dataStoreOverride: DataStore<Preferences>? = null,
) {
    private object Keys {
        val UI_SETTINGS_JSON = stringPreferencesKey("ui_settings_json")
    }

    private val dataStore = dataStoreOverride ?: context.applicationContext.executingUiSettingsDataStore
    private val migrationMutex = Mutex()
    private val updateMutex = Mutex()

    val settings: Flow<UiSettings> = flow {
        migrateIfNeeded()
        dataStore.data
            .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
            .map { prefs -> decode(prefs[Keys.UI_SETTINGS_JSON]) }
            .distinctUntilChanged()
            .collect { emit(it) }
    }

    suspend fun current(): UiSettings {
        migrateIfNeeded()
        return dataStore.data.map { decode(it[Keys.UI_SETTINGS_JSON]) }.first()
    }

    suspend fun update(transform: (UiSettings) -> UiSettings) {
        updateMutex.withLock {
            val next = transform(current()).copy(schemaVersion = UiSettings.SCHEMA_VERSION)
            write(next)
            syncLegacyAppearance(next)
        }
    }

    suspend fun restore(snapshot: UiSettings) {
        updateMutex.withLock {
            val restored = snapshot.copy(schemaVersion = UiSettings.SCHEMA_VERSION)
            write(restored)
            syncLegacyAppearance(restored)
        }
    }

    suspend fun reset() {
        restore(UiSettings())
    }

    private suspend fun write(settings: UiSettings) {
        val encoded = LedgerJson.encodeToString(settings)
        dataStore.edit { it[Keys.UI_SETTINGS_JSON] = encoded }
    }

    private suspend fun migrateIfNeeded() {
        migrationMutex.withLock {
            if (dataStore.data.first()[Keys.UI_SETTINGS_JSON] != null) return
            // A fresh install adopts the opaque EVOREZ defaults. An existing ledger keeps its
            // Paper/Midnight/System, font and size choices exactly once, then ui_settings
            // becomes the source of truth.
            val migrated = if (!legacySettings.hasStoredSettings()) {
                UiSettings()
            } else {
                val legacy = legacySettings.current()
                UiSettings(
                    // Every legacy ThemeMode except System was dark or Paper; both survive.
                    theme = when (legacy.themeMode) {
                        ThemeMode.SYSTEM -> UiTheme.AUTO
                        ThemeMode.PAPER -> UiTheme.PAPER_LEDGER
                        else -> UiTheme.AMOLED
                    },
                    fontFamily = legacy.fontStyle,
                    fontScale = when (legacy.textSize) {
                        AppTextSize.COMPACT -> 0.92f
                        AppTextSize.LARGE -> 1.10f
                        else -> 1.0f
                    },
                )
            }
            write(migrated)
        }
    }

    private suspend fun syncLegacyAppearance(settings: UiSettings) {
        legacySettings.setThemeMode(
            when (settings.theme) {
                UiTheme.PAPER_LEDGER -> ThemeMode.PAPER
                UiTheme.AUTO -> ThemeMode.SYSTEM
                else -> ThemeMode.MIDNIGHT
            },
        )
        legacySettings.setFontStyle(settings.fontFamily)
        legacySettings.setTextSize(
            when {
                settings.fontScale <= 0.95f -> AppTextSize.COMPACT
                settings.fontScale >= 1.075f -> AppTextSize.LARGE
                else -> AppTextSize.DEFAULT
            },
        )
    }

    private fun decode(value: String?): UiSettings {
        if (value.isNullOrBlank()) return UiSettings()
        return runCatching { LedgerJson.decodeFromString<UiSettings>(value) }
            .getOrDefault(UiSettings())
            .let { decoded ->
                if (decoded.schemaVersion > UiSettings.SCHEMA_VERSION) UiSettings() else decoded
            }
            // Stored values from older builds are decoded onto the choices this build offers:
            // a removed theme becomes AMOLED and a removed accent snaps to the nearest of the
            // five. Nothing is written back until the user saves, so the stored bytes survive.
            .let { decoded ->
                decoded.copy(
                    theme = UiTheme.normalize(decoded.theme),
                    accentArgb = AccentPresets.nearest(decoded.accentArgb),
                    fontFamily = AppFontStyle.normalize(decoded.fontFamily),
                )
            }
    }
}
