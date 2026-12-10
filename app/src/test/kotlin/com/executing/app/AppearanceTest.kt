package com.executing.app

import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.BackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {
    @Test
    fun bundledModernTypographyAndReadingSizesAreAvailable() {
        assertEquals(listOf(AppFontStyle.MODERN), AppFontStyle.choices)
        // Legacy constants remain resolvable so old backups keep their meaning.
        assertEquals("Android default", AppFontStyle.label(AppFontStyle.SYSTEM))
        assertEquals("Serif", AppFontStyle.label(AppFontStyle.SERIF))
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
