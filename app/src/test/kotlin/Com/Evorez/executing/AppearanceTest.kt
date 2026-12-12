package Com.Evorez.executing

import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.BackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {
    @Test
    fun bundledModernTypographyAndReadingSizesAreAvailable() {
        // FONT-01: three shipped styles, each with a bundled OFL family behind it.
        assertEquals(
            listOf(AppFontStyle.MODERN, AppFontStyle.NOTEBOOK, AppFontStyle.EDITORIAL),
            AppFontStyle.choices,
        )
        // Legacy keys remain resolvable so old backups keep a real, shipped family.
        assertEquals(AppFontStyle.MODERN, AppFontStyle.normalize(AppFontStyle.SYSTEM))
        assertEquals(AppFontStyle.EDITORIAL, AppFontStyle.normalize(AppFontStyle.SERIF))
        assertEquals(AppFontStyle.NOTEBOOK, AppFontStyle.normalize(AppFontStyle.SCRIPT))
        assertEquals(AppFontStyle.MODERN, AppFontStyle.normalize(AppFontStyle.TERMINAL))
        assertEquals(AppFontStyle.MODERN, AppFontStyle.normalize(AppFontStyle.NEO))
        assertEquals(AppFontStyle.MODERN, AppFontStyle.normalize(AppFontStyle.TECH_MONO))
        assertEquals("Default · Space Grotesk", AppFontStyle.label(AppFontStyle.SYSTEM))
        assertEquals("Serif · Source Serif 4", AppFontStyle.label(AppFontStyle.SERIF))
        assertEquals("Notebook", AppFontStyle.shortLabel(AppFontStyle.SCRIPT))
        assertEquals(1.0f, AppTextSize.factor(AppTextSize.DEFAULT))
        assertTrue(AppTextSize.factor(AppTextSize.LARGE) > AppTextSize.factor(AppTextSize.DEFAULT))
        assertTrue(AppTextSize.factor(AppTextSize.COMPACT) < AppTextSize.factor(AppTextSize.DEFAULT))
    }

    @Test
    fun olderBackupsReceiveModernAppearanceDefaults() {
        val restored = BackupCodec.decode("""{"schemaVersion":1}""")
        assertEquals(AppFontStyle.MODERN, restored.settings.fontStyle)
        assertEquals(AppTextSize.DEFAULT, restored.settings.textSize)
    }
}
