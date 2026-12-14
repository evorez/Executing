package com.evorez.executing

import com.evorez.executing.domain.engine.HomeFeedEditHistory
import com.evorez.executing.domain.engine.HomeFeedRenderBlock
import com.evorez.executing.domain.engine.UniversalWidgetLayoutEngine
import com.evorez.executing.domain.engine.WidgetEditHistory
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.UniversalWidgetWorkspaceConfig
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.domain.model.WidgetSize
import com.evorez.executing.domain.model.WidgetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalWidgetLayoutEngineTest {

    @Test
    fun resolveLayout_returnsDefaultsWhenUninitialized_andPreservesIntentionallyEmptyLayout() {
        val emptyConfig = UniversalWidgetWorkspaceConfig()
        val resolvedDefaults = UniversalWidgetLayoutEngine.resolveLayout(
            emptyConfig,
            AppEdition.CLASSIC,
            WidgetScreenScope.HOME
        )
        assertTrue(resolvedDefaults.isNotEmpty())

        val clearedConfig = UniversalWidgetLayoutEngine.saveLayout(
            config = emptyConfig,
            edition = AppEdition.CLASSIC,
            screen = WidgetScreenScope.HOME,
            items = emptyList()
        )
        val resolvedCleared = UniversalWidgetLayoutEngine.resolveLayout(
            clearedConfig,
            AppEdition.CLASSIC,
            WidgetScreenScope.HOME
        )
        assertTrue("Intentionally cleared dashboard must remain empty", resolvedCleared.isEmpty())
    }

    @Test
    fun independentLayoutsPerThemeAndScreen_andSharedLayoutToggle() {
        val base = UniversalWidgetWorkspaceConfig()
        val vertexHome = UniversalWidgetLayoutEngine.addWidget(emptyList(), WidgetType.EXECUTION_SCORE)
        val updated = UniversalWidgetLayoutEngine.saveLayout(
            config = base,
            edition = AppEdition.VERTEX,
            screen = WidgetScreenScope.HOME,
            items = vertexHome
        )

        val resolvedVertex = UniversalWidgetLayoutEngine.resolveLayout(updated, AppEdition.VERTEX, WidgetScreenScope.HOME)
        val resolvedObsidian = UniversalWidgetLayoutEngine.resolveLayout(updated, AppEdition.OBSIDIAN, WidgetScreenScope.HOME)
        assertEquals(1, resolvedVertex.size)
        assertEquals(WidgetType.EXECUTION_SCORE, resolvedVertex.first().type)
        assertTrue("Obsidian layout should remain independent", resolvedObsidian.size > 1)
    }

    @Test
    fun packIntoRows_neverOverflowsColumns_andValidatesSizes() {
        var list = UniversalWidgetLayoutEngine.addWidget(emptyList(), WidgetType.CURRENT_STREAK, WidgetSize.SIZE_1X1)
        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.BEST_STREAK, WidgetSize.SIZE_1X1)
        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.DAILY_PROGRESS, WidgetSize.SIZE_2X1)
        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.EXECUTION_SCORE, WidgetSize.SIZE_1X1)

        val rows2Col = UniversalWidgetLayoutEngine.packIntoRows(list, columns = 2)
        assertEquals(3, rows2Col.size)
        assertEquals(2, rows2Col[0].items.size)
        assertEquals(1, rows2Col[1].items.size)
        assertEquals(1, rows2Col[2].items.size)

        // Unsupported size fallback
        val safeDateSize = UniversalWidgetLayoutEngine.validateSize(WidgetType.DATE_AND_TIME, WidgetSize.SIZE_2X4)
        assertTrue(safeDateSize in WidgetType.DATE_AND_TIME.supportedSizes)
    }

    @Test
    fun unlimitedMultiInstanceSupport_allowsMultipleOfAnyWidget() {
        var list = UniversalWidgetLayoutEngine.addWidget(emptyList(), WidgetType.DAILY_PROGRESS)
        assertTrue(UniversalWidgetLayoutEngine.canAddWidget(list, WidgetType.DAILY_PROGRESS))
        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.DAILY_PROGRESS)
        assertEquals(2, list.size)

        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.CUSTOM_TEXT)
        assertTrue(UniversalWidgetLayoutEngine.canAddWidget(list, WidgetType.CUSTOM_TEXT))
        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.CUSTOM_TEXT)
        assertEquals(4, list.size)

        assertTrue(WidgetType.entries.all { it.allowMultiple && it.supportedSizes.size == WidgetSize.entries.size })
        assertTrue(WidgetType.entries.size >= 43)
    }

    @Test
    fun moveResizeExpand_andUndoRedoHistory_andJsonRoundTrip() {
        var list = UniversalWidgetLayoutEngine.addWidget(emptyList(), WidgetType.CURRENT_STREAK)
        list = UniversalWidgetLayoutEngine.addWidget(list, WidgetType.DAILY_PROGRESS)
        val history = WidgetEditHistory(list)

        val moved = UniversalWidgetLayoutEngine.moveDown(list, list.first().id)
        history.commitStep(moved)
        assertEquals(WidgetType.DAILY_PROGRESS, history.current.first().type)
        assertTrue(history.canUndo)

        val undone = history.undo()
        assertEquals(WidgetType.CURRENT_STREAK, undone.first().type)
        assertTrue(history.canRedo)

        val redone = history.redo()
        assertEquals(WidgetType.DAILY_PROGRESS, redone.first().type)

        val resized = UniversalWidgetLayoutEngine.resizeWidget(redone, redone.first().id, WidgetSize.SIZE_2X2)
        assertEquals(WidgetSize.SIZE_2X2, resized.first().size)

        val cfg = UniversalWidgetLayoutEngine.saveLayout(
            UniversalWidgetWorkspaceConfig(),
            AppEdition.NEON,
            WidgetScreenScope.INSIGHTS,
            resized
        )
        val encoded = UniversalWidgetLayoutEngine.encodeConfig(cfg)
        val decoded = UniversalWidgetLayoutEngine.decodeConfig(encoded)
        val restored = UniversalWidgetLayoutEngine.resolveLayout(decoded, AppEdition.NEON, WidgetScreenScope.INSIGHTS)
        assertEquals(resized.map { it.type to it.size }, restored.map { it.type to it.size })
    }

    @Test
    fun homeFeedOrder_defaultsWidgetsToBottom_andMovesIndividualWidgetToTopOrBetweenSections() {
        val nativeIds = listOf("greeting", "week_strip", "progress_ring", "top_3_section")
        var widgets = UniversalWidgetLayoutEngine.addWidget(emptyList(), WidgetType.CURRENT_STREAK, WidgetSize.SIZE_1X1)
        widgets = UniversalWidgetLayoutEngine.addWidget(widgets, WidgetType.DAILY_PROGRESS, WidgetSize.SIZE_2X1)
        widgets = UniversalWidgetLayoutEngine.addWidget(widgets, WidgetType.EXECUTION_SCORE, WidgetSize.SIZE_1X1)

        val defaultOrder = UniversalWidgetLayoutEngine.resolveHomeFeedOrder(
            config = UniversalWidgetWorkspaceConfig(),
            edition = AppEdition.CLASSIC,
            sectionIds = nativeIds,
            widgets = widgets
        )
        // Native sections first, all widgets at bottom by default
        assertEquals(
            nativeIds.map { UniversalWidgetLayoutEngine.sectionToken(it) } +
                widgets.map { UniversalWidgetLayoutEngine.widgetToken(it.id) },
            defaultOrder
        )

        // Move the second widget (DAILY_PROGRESS) directly to block index 0 (very top of Home tab)
        val w2Id = widgets[1].id
        val w2Token = UniversalWidgetLayoutEngine.widgetToken(w2Id)
        val movedToTop = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
            feedOrder = defaultOrder,
            widgets = widgets,
            token = w2Token,
            targetBlockIndex = 0,
            columns = 2
        )
        assertEquals(w2Token, movedToTop.first())
        // Remaining widgets stay at the bottom
        assertTrue(movedToTop.indexOf(UniversalWidgetLayoutEngine.widgetToken(widgets[0].id)) > movedToTop.indexOf(UniversalWidgetLayoutEngine.sectionToken("top_3_section")))
        assertTrue(movedToTop.indexOf(UniversalWidgetLayoutEngine.widgetToken(widgets[2].id)) > movedToTop.indexOf(UniversalWidgetLayoutEngine.sectionToken("top_3_section")))

        // Move the first widget (CURRENT_STREAK) between "greeting" and "week_strip" (block index 2 after [w2, greeting, ...])
        val w1Token = UniversalWidgetLayoutEngine.widgetToken(widgets[0].id)
        val movedBetween = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
            feedOrder = movedToTop,
            widgets = widgets,
            token = w1Token,
            targetBlockIndex = 2,
            columns = 2
        )
        val blocks = UniversalWidgetLayoutEngine.buildHomeFeedBlocks(movedBetween, widgets, columns = 2)
        assertEquals(WidgetType.DAILY_PROGRESS, (blocks[0] as HomeFeedRenderBlock.WidgetRowBlock).widgets.first().type)
        assertEquals("greeting", (blocks[1] as HomeFeedRenderBlock.NativeSection).sectionId)
        assertEquals(WidgetType.CURRENT_STREAK, (blocks[2] as HomeFeedRenderBlock.WidgetRowBlock).widgets.first().type)
        assertEquals("week_strip", (blocks[3] as HomeFeedRenderBlock.NativeSection).sectionId)

        // Save, encode, decode, and verify persistence
        val savedCfg = UniversalWidgetLayoutEngine.saveHomeFeedLayout(
            config = UniversalWidgetWorkspaceConfig(),
            edition = AppEdition.CLASSIC,
            items = widgets,
            feedOrder = movedBetween
        )
        val roundTripped = UniversalWidgetLayoutEngine.decodeConfig(UniversalWidgetLayoutEngine.encodeConfig(savedCfg))
        val restoredOrder = UniversalWidgetLayoutEngine.resolveHomeFeedOrder(
            config = roundTripped,
            edition = AppEdition.CLASSIC,
            sectionIds = nativeIds,
            widgets = UniversalWidgetLayoutEngine.resolveLayout(roundTripped, AppEdition.CLASSIC, WidgetScreenScope.HOME)
        )
        assertEquals(movedBetween, restoredOrder)
    }

    @Test
    fun homeFeedEditHistory_andSwapWithinRow_workCorrectly() {
        val nativeIds = listOf("greeting", "progress")
        var widgets = UniversalWidgetLayoutEngine.addWidget(emptyList(), WidgetType.CURRENT_STREAK, WidgetSize.SIZE_1X1)
        widgets = UniversalWidgetLayoutEngine.addWidget(widgets, WidgetType.BEST_STREAK, WidgetSize.SIZE_1X1)
        val order = UniversalWidgetLayoutEngine.resolveHomeFeedOrder(
            UniversalWidgetWorkspaceConfig(),
            AppEdition.VERTEX,
            nativeIds,
            widgets
        )
        val history = HomeFeedEditHistory(widgets, order)

        val swappedOrder = UniversalWidgetLayoutEngine.swapWidgetWithinRow(
            feedOrder = order,
            widgetId = widgets[0].id,
            moveRight = true
        )
        history.commitStep(widgets, swappedOrder)
        assertTrue(history.canUndo)
        val blocksAfterSwap = UniversalWidgetLayoutEngine.buildHomeFeedBlocks(history.current.feedOrder, history.current.widgets, columns = 2)
        val rowBlock = blocksAfterSwap.last() as HomeFeedRenderBlock.WidgetRowBlock
        assertEquals(listOf(WidgetType.BEST_STREAK, WidgetType.CURRENT_STREAK), rowBlock.widgets.map { it.type })

        val undone = history.undo()
        assertEquals(order, undone.feedOrder)
        assertTrue(history.canRedo)

        // Newly added widgets always append to the bottom of the feed
        val (feedWithAdded, widgetsWithAdded) = UniversalWidgetLayoutEngine.addWidgetToFeed(
            feedOrder = order,
            widgets = widgets,
            type = WidgetType.DAILY_QUOTE
        )
        assertEquals(3, widgetsWithAdded.size)
        assertEquals(WidgetType.DAILY_QUOTE, widgetsWithAdded.last().type)
        assertEquals(UniversalWidgetLayoutEngine.widgetToken(widgetsWithAdded.last().id), feedWithAdded.last())
    }
}
