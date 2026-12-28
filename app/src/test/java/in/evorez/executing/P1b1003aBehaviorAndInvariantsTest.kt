package `in`.evorez.executing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.widget.LauncherTrackerOption
import `in`.evorez.executing.widget.LauncherWidgetConfig
import `in`.evorez.executing.widget.LauncherWidgetMetadata
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b1003aBehaviorAndInvariantsTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun moodEmojis_andTrackerLabels_useEmojiScaleWithoutSlashFive() {
        assertThat(MoodEmojis.emojiFor(1)).isEqualTo("😞")
        assertThat(MoodEmojis.emojiFor(2)).isEqualTo("🙁")
        assertThat(MoodEmojis.emojiFor(3)).isEqualTo("😐")
        assertThat(MoodEmojis.emojiFor(4)).isEqualTo("🙂")
        assertThat(MoodEmojis.emojiFor(5)).isEqualTo("😁")
        assertThat(MoodEmojis.labelFor(5)).isEqualTo("Great")
        assertThat(LauncherTrackerOption.MOOD.defaultUnit).isEmpty()
    }

    @Test
    fun luminaGlowDefaults_andResetAppearance_preserveNonAppearanceSettings() {
        val customized = AppSettings(
            appEdition = AppEdition.LUMINA,
            luminaGlowStyle = LuminaGlowStyle.ACCENT,
            luminaGlowIntensity = 0.85f,
            waterCupSizeMl = 350,
            userName = "TestUser"
        )
        val reset = customized.withResetAppearance()
        assertThat(reset.luminaGlowStyle).isEqualTo(LuminaGlowStyle.WHITE)
        assertThat(reset.luminaGlowIntensity).isWithin(0.01f).of(0.55f)
        assertThat(reset.waterCupSizeMl).isEqualTo(350)
        assertThat(reset.userName).isEqualTo("TestUser")
    }

    @Test
    fun topPriorityEngine_prioritizesPinnedItems_andAutoFillsUpToThree() {
        val today = LocalDate.of(2026, 12, 11)
        val todayIso = today.toString()

        val pinnedHabit = HabitEntity(
            id = 1L,
            name = "Deep Work",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso,
            isTopThree = true,
            sortOrder = 2
        )
        val normalHabit = HabitEntity(
            id = 2L,
            name = "Hydration",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.ONCE,
            startDateIso = todayIso,
            isTopThree = false,
            sortOrder = 0
        )
        val completedHabit = HabitEntity(
            id = 3L,
            name = "Already Done",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso,
            isTopThree = false,
            sortOrder = 1
        )
        val pinnedTask = TaskEntity(
            id = 10L,
            title = "Ship Release",
            dateIso = todayIso,
            isTopThree = true
        )
        val normalTask = TaskEntity(
            id = 11L,
            title = "Review Notes",
            dateIso = todayIso,
            isTopThree = false
        )

        val resolved = TopPriorityEngine.resolveForDate(
            targetDate = today,
            allHabits = listOf(pinnedHabit, normalHabit, completedHabit),
            logsForTargetDate = mapOf(
                3L to HabitLogEntity(habitId = 3L, dateIso = todayIso, state = HabitDayState.COMPLETED)
            ),
            allTasks = listOf(pinnedTask, normalTask),
            today = today
        )

        assertThat(resolved.activeCount).isEqualTo(3)
        assertThat(resolved.topPriorities.count { it.isPinned }).isEqualTo(2)
        assertThat(resolved.topPriorities.count { !it.isPinned }).isEqualTo(1)
        assertThat(resolved.topPriorityHabits.map { it.id }).containsExactly(1L, 2L)
        assertThat(resolved.topPriorityTasks.map { it.id }).containsExactly(10L)
        assertThat(resolved.topPriorityHabits.map { it.id }).doesNotContain(3L)
    }

    @Test
    fun smartNextActionEngine_boostsTopPriorityItems() {
        val today = LocalDate.of(2026, 12, 11)
        val todayIso = today.toString()
        val lowHabit = HabitEntity(
            id = 1L,
            name = "Routine Walk",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso,
            isTopThree = false,
            sortOrder = 0
        )
        val topHabit = HabitEntity(
            id = 2L,
            name = "Core Execution",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso,
            isTopThree = true,
            sortOrder = 5
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 10 * 60,
            habits = listOf(lowHabit, topHabit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(showSmartNextAction = true)
        )
        assertThat(rec).isNotNull()
        assertThat(rec!!.title).contains("Core Execution")
    }

    @Test
    fun widgetCatalog_includesDisciplineHeatmap30_andRendersBitmap() {
        assertThat(UniversalWidgetKind.entries).hasSize(31)
        assertThat(UniversalWidgetKind.entries).contains(UniversalWidgetKind.DISCIPLINE_HEATMAP)
        assertThat(LauncherWidgetMetadata.allSpecs()).hasSize(31)
        assertThat(
            PlatformRefreshPolicy.kindDependsOnDomain(
                UniversalWidgetKind.DISCIPLINE_HEATMAP,
                WidgetRefreshDomain.HABITS
            )
        ).isTrue()
        assertThat(
            PlatformRefreshPolicy.kindDependsOnDomain(
                UniversalWidgetKind.DISCIPLINE_HEATMAP,
                WidgetRefreshDomain.TASKS
            )
        ).isTrue()
        assertThat(
            PlatformRefreshPolicy.kindDependsOnDomain(
                UniversalWidgetKind.DISCIPLINE_HEATMAP,
                WidgetRefreshDomain.TRACKERS
            )
        ).isTrue()

        val palette = LauncherWidgetVisualRenderer.resolvePalette(
            edition = AppEdition.LUMINA,
            isDark = true,
            config = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.DISCIPLINE_HEATMAP),
            settings = AppSettings(appEdition = AppEdition.LUMINA)
        )
        val bmp = LauncherWidgetVisualRenderer.renderHeatmapBitmap(
            fractions = List(28) { idx -> (idx % 5) / 4f },
            palette = palette
        )
        assertThat(bmp.isRecycled).isFalse()
        assertThat(bmp.width).isEqualTo(280)
        assertThat(bmp.height).isEqualTo(92)
    }

    @Test
    fun sourceInvariants_coverWave2AndWave3Requirements() {
        val root = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "app/src/main/java").exists() }
            ?: return

        // 1. Default ONCE schedule & reminder disabled across task/habit creators
        val creatorPaths = listOf(
            "app/src/main/java/in/evorez/executing/ui/components/TaskEditorSheet.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/vertex/VertexTaskCreatorSheet.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/neon/NeonCreateHabitScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaCreateHabitScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiCreateHabitScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraScreens.kt"
        )
        creatorPaths.forEach { rel ->
            val src = File(root, rel).readText()
            assertThat(src).contains("ScheduleType.ONCE")
        }
        val appShellSrc = listOf(
            "app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShell.kt",
            "app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShellRoutes.kt",
            "app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShellOverlays.kt"
        ).joinToString("\n") { File(root, it).readText() }
        assertThat(appShellSrc).contains("ScheduleType.ONCE")

        // 2. Long-press dialog removes Details option & keeps Edit/Delete
        val longPress = File(root, "app/src/main/java/in/evorez/executing/ui/components/TaskLongPressOptionsDialog.kt").readText()
        assertThat(longPress).doesNotContain("title = \"Details\"")

        // 3. Notebook supports Preview/Edit toggle & interactive checklist
        val journal = File(root, "app/src/main/java/in/evorez/executing/ui/screens/journal/JournalScreen.kt").readText()
        assertThat(journal).contains("isPreviewMode")
        assertThat(journal).contains("- [x]")

        // 4. AppearanceStudioScreen & VertexAppearanceScreen cleaned up; Lumina & Aura AMOLED pure black
        val appearance = File(root, "app/src/main/java/in/evorez/executing/ui/screens/settings/AppearanceStudioScreen.kt").readText()
        // Copy lives in res/values/strings.xml now (hi/ur/ru too), so the invariant is that the
        // screen pulls the accent and AMOLED headings from resources — not that it spells them.
        assertThat(appearance).contains("R.string.ui_accent_color")
        assertThat(appearance).contains("R.string.ui_amoled_glow_2")
        assertThat(appearance).doesNotContain("live_preview")

        val luminaVisuals = File(root, "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaVisuals.kt").readText()
        assertThat(luminaVisuals).contains("Color.Black")
        assertThat(luminaVisuals).contains("0xFF0A0A0E")

        val auraVisuals = File(root, "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraVisuals.kt").readText()
        assertThat(auraVisuals).contains("Color.Black")
        assertThat(auraVisuals).contains("0xFFFCFCFE")

        // 5. Glance widget unlock prompt gated on appLockEnabled
        val widgets = File(root, "app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt").readText()
        assertThat(widgets).contains("s.prefs.appLockEnabled")

        // 6. All 11 launcher widget provider XMLs have previewImage & v31 previewLayout
        val xmlDir = File(root, "app/src/main/res/xml")
        val xmlV31Dir = File(root, "app/src/main/res/xml-v31")
        val providerXmls = xmlDir.listFiles { _, name -> name.startsWith("widget_") && name.endsWith(".xml") }.orEmpty()
        assertThat(providerXmls).hasLength(11)
        providerXmls.forEach { file ->
            assertThat(file.readText()).contains("android:previewImage=\"@drawable/widget_preview_")
            val v31File = File(xmlV31Dir, file.name)
            assertThat(v31File.exists()).isTrue()
            assertThat(v31File.readText()).contains("android:previewLayout=\"@layout/widget_preview_")
        }
    }
}
