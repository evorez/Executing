package Com.Evorez.executing

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.ThemeMode
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import Com.Evorez.executing.data.SettingsRepository
import Com.Evorez.executing.data.UiSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiSettingsRepositoryTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private lateinit var legacy: SettingsRepository
    private lateinit var repository: UiSettingsRepository

    @Before
    fun createIsolatedStores() {
        fun store(prefix: String) = PreferenceDataStoreFactory.create(
            produceFile = {
                File(context.cacheDir, "$prefix-${UUID.randomUUID()}.preferences_pb")
            },
        )
        legacy = SettingsRepository(context, store("legacy-settings"))
        repository = UiSettingsRepository(context, legacy, store("ui-settings"))
    }

    @Test
    fun legacyAppearanceIsMigratedOnceAndPreserved() = runBlocking {
        legacy.setThemeMode(ThemeMode.MIDNIGHT)
        legacy.setFontStyle(AppFontStyle.SERIF)
        legacy.setTextSize(AppTextSize.LARGE)

        val migrated = repository.settings.first()

        // Midnight was removed; a dark choice survives as AMOLED.
        assertEquals(UiTheme.AMOLED, migrated.theme)
        // SERIF was removed; the old key resolves to the shipped Serif family.
        assertEquals(AppFontStyle.EDITORIAL, migrated.fontFamily)
        assertEquals(AppTextSize.factor(AppTextSize.LARGE), migrated.fontScale)
        assertEquals(UiSettings.SCHEMA_VERSION, migrated.schemaVersion)

        repository.update { it.copy(theme = UiTheme.AMOLED) }
        val updated = repository.current()
        assertEquals(UiTheme.AMOLED, updated.theme)
        assertEquals(ThemeMode.MIDNIGHT, legacy.current().themeMode)
    }

    @Test
    fun textSizeRangePersistsExactly() = runBlocking {
        repository.update { it.copy(fontScale = 0.5f) }
        assertEquals(0.5f, repository.current().fontScale)

        repository.update { it.copy(fontScale = 2f) }
        assertEquals(2f, repository.current().fontScale)
    }

    @Test
    fun freshInstallUsesCleanEvorezDefaults() = runBlocking {
        val initial = repository.settings.first()
        assertEquals(UiTheme.AMOLED, initial.theme)
        assertEquals(1f, initial.fontScale)
        assertEquals(AppFontStyle.MODERN, initial.fontFamily)
    }
}
