package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetEditSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3WidgetSessionTest {

    @Test
    fun editSessionKeepsChangesInMemoryUntilDoneAndDiscardsOnCancel() {
        var settings = AppSettings(widgetCustomizationEnabled = true)
        var persistCalls = 0
        val session = UniversalWidgetEditSession(
            getSettings = { settings },
            onPersistLayout = { ed, next ->
                persistCalls += 1
                settings = UniversalWidgetLayoutStore.encodeForEdition(settings, ed, next)
            },
            onUpdateSettings = { transform -> settings = transform(settings) }
        )

        val initial = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.VERTEX)
        assertTrue(session.enterEdit(AppEdition.VERTEX, initial, UniversalWidgetPlacement.HOME_BOTTOM))
        assertTrue(session.isEditing)
        assertEquals(0, persistCalls)

        // Mutate layout in memory (add + resize + undo + redo)
        val added = UniversalWidgetLayoutStore.addWidget(session.draftLayout, UniversalWidgetKind.GOALS_PROGRESS)
        session.applyChange(added)
        assertEquals(initial.size + 1, session.draftLayout.size)
        assertEquals(0, persistCalls)

        assertTrue(session.canUndo)
        session.undo()
        assertEquals(initial.size, session.draftLayout.size)
        assertTrue(session.canRedo)
        session.redo()
        assertEquals(initial.size + 1, session.draftLayout.size)

        // Cancel discards unsaved changes with zero persistence calls
        session.cancelEdit()
        assertFalse(session.isEditing)
        assertEquals(0, persistCalls)
        assertEquals(initial, UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.VERTEX))

        // Enter again, make change, and tap Done -> commits once
        assertTrue(session.enterEdit(AppEdition.VERTEX, initial, UniversalWidgetPlacement.HOME_BOTTOM))
        session.applyChange(added)
        session.commitAndExit()
        assertFalse(session.isEditing)
        assertEquals(1, persistCalls)
        assertEquals(added.size, UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.VERTEX).size)
    }

    @Test
    fun dragPreviewCancelRestoresPreDragSnapshotAndRemovalUndoWorks() {
        var settings = AppSettings(widgetCustomizationEnabled = true)
        val session = UniversalWidgetEditSession(
            getSettings = { settings },
            onPersistLayout = { ed, next ->
                settings = UniversalWidgetLayoutStore.encodeForEdition(settings, ed, next)
            },
            onUpdateSettings = { transform -> settings = transform(settings) }
        )
        val initial = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.CLASSIC)
        session.enterEdit(AppEdition.CLASSIC, initial, UniversalWidgetPlacement.HOME_BOTTOM)

        val preDrag = session.draftLayout
        val swapped = UniversalWidgetLayoutStore.reorder(preDrag, 0, preDrag.lastIndex)
        session.previewLiveReorder(swapped)
        assertEquals(swapped, session.draftLayout)

        // Cancelled drag gesture recovers original order
        session.cancelLiveReorder(preDrag)
        assertEquals(preDrag, session.draftLayout)
        assertFalse(session.canUndo)

        // Remove widget offers quick undo banner and restores exact position
        val targetId = initial[1].id
        session.removeWithUndoBanner(targetId)
        assertNotNull(session.recentlyRemovedWidget)
        assertEquals(initial.size - 1, session.draftLayout.size)

        session.undoLastRemoval()
        assertNull(session.recentlyRemovedWidget)
        assertEquals(initial.map { it.id }, session.draftLayout.map { it.id })
    }

    @Test
    fun masterCustomizationOffBlocksEditModeAndLegacyLockDoesNotRequireUnlockToggle() {
        var settings = AppSettings(widgetCustomizationEnabled = false, widgetLayoutLocked = true)
        val session = UniversalWidgetEditSession(
            getSettings = { settings },
            onPersistLayout = { _, _ -> },
            onUpdateSettings = { transform -> settings = transform(settings) }
        )
        val initial = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.LUMINA)
        assertFalse(session.enterEdit(AppEdition.LUMINA, initial, UniversalWidgetPlacement.HOME_BOTTOM))
        assertFalse(session.isEditing)

        // Enabling the single master toggle unlocks full customization without requiring another unlock toggle,
        // even when legacy widgetLayoutLocked = true was persisted from an earlier version.
        settings = settings.copy(widgetCustomizationEnabled = true)
        assertTrue(session.enterEdit(AppEdition.LUMINA, initial, UniversalWidgetPlacement.HOME_BOTTOM))
        assertTrue(session.isEditing)
    }

    @Test
    fun supportedSizesConstrainUnsupportedCompactDimensions() {
        val timelineSizes = UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE.supportedSizes
        assertFalse(UniversalWidgetSize.SMALL in timelineSizes)
        assertTrue(UniversalWidgetSize.LARGE in timelineSizes)
        assertTrue(UniversalWidgetSize.EXPANDED in timelineSizes)

        val streakSizes = UniversalWidgetKind.MOCHI_STREAK_FLAME.supportedSizes
        assertTrue(UniversalWidgetSize.SMALL in streakSizes)
        assertFalse(UniversalWidgetSize.EXPANDED in streakSizes)
    }
}
