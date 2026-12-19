package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import `in`.evorez.executing.widget.AuraGalleryWidgetReceiver
import `in`.evorez.executing.widget.ClassicGalleryWidgetReceiver
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.LuminaGalleryWidgetReceiver
import `in`.evorez.executing.widget.MochiGalleryWidgetReceiver
import `in`.evorez.executing.widget.NeonGalleryWidgetReceiver
import `in`.evorez.executing.widget.VertexGalleryWidgetReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodAndWidgetBindingTest {

    @Test
    fun moodEmojisMapAllFiveLevelsAndClampOutOfRange() {
        assertEquals("😞", MoodEmojis.emojiFor(1))
        assertEquals("🙁", MoodEmojis.emojiFor(2))
        assertEquals("😐", MoodEmojis.emojiFor(3))
        assertEquals("🙂", MoodEmojis.emojiFor(4))
        assertEquals("😄", MoodEmojis.emojiFor(5))
        assertEquals("😞", MoodEmojis.emojiFor(-2))
        assertEquals("😄", MoodEmojis.emojiFor(99))
        assertEquals(5, MoodEmojis.entries.size)
        MoodEmojis.entries.forEach { (_, emoji) ->
            assertTrue(emoji.isNotBlank())
            assertFalse(emoji.any { it.isDigit() })
        }
    }

    @Test
    fun everyWidgetOriginHasDedicatedGalleryReceiverAndDefaultBinding() {
        WidgetOriginTheme.entries.forEach { origin ->
            val receiverClass = LauncherWidgetBindingStore.receiverClassForOrigin(origin)
            val defaultBinding = LauncherWidgetBindingStore.defaultBindingForProviderClass(receiverClass.name)
            assertNotNull("Missing default binding for $origin", defaultBinding)
            assertEquals(origin, defaultBinding!!.kind.origin)
            assertEquals(LauncherWidgetBindingStore.THEME_ORIGIN, defaultBinding.themeKey)
        }
        assertEquals(AuraGalleryWidgetReceiver::class.java, LauncherWidgetBindingStore.receiverClassForOrigin(WidgetOriginTheme.AURA))
        assertEquals(MochiGalleryWidgetReceiver::class.java, LauncherWidgetBindingStore.receiverClassForOrigin(WidgetOriginTheme.MOCHI))
        assertEquals(VertexGalleryWidgetReceiver::class.java, LauncherWidgetBindingStore.receiverClassForOrigin(WidgetOriginTheme.VERTEX))
        assertEquals(NeonGalleryWidgetReceiver::class.java, LauncherWidgetBindingStore.receiverClassForOrigin(WidgetOriginTheme.NEON))
        assertEquals(LuminaGalleryWidgetReceiver::class.java, LauncherWidgetBindingStore.receiverClassForOrigin(WidgetOriginTheme.LUMINA))
        assertEquals(ClassicGalleryWidgetReceiver::class.java, LauncherWidgetBindingStore.receiverClassForOrigin(WidgetOriginTheme.CLASSIC))
    }

    @Test
    fun resolveEditionForBindingRespectsOriginFollowAppAndOverrides() {
        val settings = AppSettings(
            appEdition = AppEdition.MOCHI,
            launcherWidgetTheme = "FOLLOW_APP"
        )
        assertEquals(
            AppEdition.NEON,
            LauncherWidgetBindingStore.resolveEditionForBinding(
                LauncherWidgetBindingStore.THEME_ORIGIN,
                UniversalWidgetKind.NEON_PROGRESS_BENTO,
                settings
            )
        )
        assertEquals(
            AppEdition.MOCHI,
            LauncherWidgetBindingStore.resolveEditionForBinding(
                LauncherWidgetBindingStore.THEME_FOLLOW_APP,
                UniversalWidgetKind.NEON_PROGRESS_BENTO,
                settings
            )
        )
        assertEquals(
            AppEdition.AURA,
            LauncherWidgetBindingStore.resolveEditionForBinding(
                "AURA",
                UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
                settings
            )
        )
        assertEquals(
            AppEdition.LUMINA,
            LauncherWidgetBindingStore.resolveEditionForBinding(
                LauncherWidgetBindingStore.THEME_FOLLOW_APP,
                UniversalWidgetKind.VERTEX_HERO_RING,
                settings.copy(launcherWidgetTheme = "LUMINA")
            )
        )
    }
}
