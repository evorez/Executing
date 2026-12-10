package com.executing.app

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.GlassQuality
import com.executing.app.core.GlassStyle
import com.executing.app.core.ThemeMode
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.SettingsRepository
import com.executing.app.data.UiSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Before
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

        assertEquals(UiTheme.MIDNIGHT, migrated.theme)
        assertEquals(AppFontStyle.SERIF, migrated.fontFamily)
        assertEquals(AppTextSize.factor(AppTextSize.LARGE), migrated.fontScale)
        assertEquals(UiSettings.SCHEMA_VERSION, migrated.schemaVersion)

        repository.update { it.copy(theme = UiTheme.AMOLED, glassQuality = GlassQuality.LITE) }
        val updated = repository.current()
        assertEquals(UiTheme.AMOLED, updated.theme)
        assertEquals(GlassQuality.LITE, updated.glassQuality)
        assertEquals(ThemeMode.MIDNIGHT, legacy.current().themeMode)
    }

    @Test
    fun glassSwitchOldGlassAndTextSizePersistExactly() = runBlocking {
        repository.update {
            it.copy(
                glassEnabled = false,
                glassStyle = GlassStyle.CLASSIC,
                fontScale = 0.5f,
            )
        }
        val half = repository.current()
        assertFalse(half.glassEnabled)
        assertEquals(GlassStyle.CLASSIC, half.glassStyle)
        assertEquals(0.5f, half.fontScale)

        repository.update { it.copy(glassEnabled = true, fontScale = 2f) }
        val full = repository.current()
        assertTrue(full.glassEnabled)
        assertEquals(2f, full.fontScale)
        assertEquals(GlassStyle.CLASSIC, full.glassStyle)
    }

    @Test
    fun freshInstallUsesGlassDefaultsAndPersistsAutoProbe() = runBlocking {
        val initial = repository.settings.first()
        assertEquals(UiTheme.EVOREZ_DARK, initial.theme)
        assertFalse(initial.autoQualityMeasured)

        repository.update {
            it.copy(
                autoResolvedQuality = GlassQuality.LITE,
                autoQualityMeasured = true,
            )
        }
        val restored = repository.current()
        assertTrue(restored.autoQualityMeasured)
        assertEquals(GlassQuality.LITE, restored.autoResolvedQuality)
        assertEquals(AppFontStyle.MODERN, restored.fontFamily)
    }
}
