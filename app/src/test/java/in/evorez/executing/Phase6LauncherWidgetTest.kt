package `in`.evorez.executing

import `in`.evorez.executing.ui.*
import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.widget.AuraGalleryWidgetReceiver
import `in`.evorez.executing.widget.ClassicGalleryWidgetReceiver
import `in`.evorez.executing.widget.DailyProgressWidgetReceiver
import `in`.evorez.executing.widget.HabitChecklistWidgetReceiver
import `in`.evorez.executing.widget.LauncherQuickActionOption
import `in`.evorez.executing.widget.LauncherTrackerOption
import `in`.evorez.executing.widget.LauncherWidgetAppearanceMode
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.LauncherWidgetConfig
import `in`.evorez.executing.widget.LauncherWidgetContentAlignment
import `in`.evorez.executing.widget.LauncherWidgetContentDensity
import `in`.evorez.executing.widget.LauncherWidgetDataSource
import `in`.evorez.executing.widget.LauncherWidgetForegroundColorOption
import `in`.evorez.executing.widget.LauncherWidgetForegroundContrast
import `in`.evorez.executing.widget.LauncherWidgetMetadata
import `in`.evorez.executing.widget.LauncherWidgetOpacityPreset
import `in`.evorez.executing.widget.LauncherWidgetPreviewSamples
import `in`.evorez.executing.widget.LauncherWidgetSizeTier
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import `in`.evorez.executing.widget.LuminaGalleryWidgetReceiver
import `in`.evorez.executing.widget.MochiGalleryWidgetReceiver
import `in`.evorez.executing.widget.NeonGalleryWidgetReceiver
import `in`.evorez.executing.widget.PinWidgetStatus
import `in`.evorez.executing.widget.QuickFocusWidgetReceiver
import `in`.evorez.executing.widget.TopPrioritiesWidgetReceiver
import `in`.evorez.executing.widget.VertexGalleryWidgetReceiver
import `in`.evorez.executing.widget.requestPinConfiguredLauncherWidget
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class Phase6LauncherWidgetTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("executing_launcher_widget_bindings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun all30WidgetKindsAnd10ProvidersHaveMetadataSupportedSizesAndCleanTitles() {
        assertThat(UniversalWidgetKind.entries).hasSize(31)
        val specs = LauncherWidgetMetadata.allSpecs()
        assertThat(specs).hasSize(31)

        val editionPrefixes = listOf("Aura ", "Mochi ", "Vertex ", "Neon ", "Lumina ", "Classic ")
        specs.forEach { spec ->
            assertThat(spec.displayTitle).isNotEmpty()
            assertThat(spec.shortSummary).isNotEmpty()
            assertThat(spec.supportedSizes).isNotEmpty()
            assertThat(spec.supportedSizes).contains(spec.defaultSize)
            editionPrefixes.forEach { prefix ->
                assertThat(spec.displayTitle.startsWith(prefix)).isFalse()
            }
        }

        val all10Receivers = listOf(
            HabitChecklistWidgetReceiver::class.java.name,
            DailyProgressWidgetReceiver::class.java.name,
            TopPrioritiesWidgetReceiver::class.java.name,
            QuickFocusWidgetReceiver::class.java.name,
            AuraGalleryWidgetReceiver::class.java.name,
            MochiGalleryWidgetReceiver::class.java.name,
            VertexGalleryWidgetReceiver::class.java.name,
            NeonGalleryWidgetReceiver::class.java.name,
            LuminaGalleryWidgetReceiver::class.java.name,
            ClassicGalleryWidgetReceiver::class.java.name
        )
        all10Receivers.forEach { receiverName ->
            assertThat(LauncherWidgetBindingStore.defaultConfigForProviderClass(receiverName)).isNotNull()
        }
    }

    @Test
    fun responsiveSizeResolverRespectsPerWidgetSupportedSizesAcrossNarrowAndUnusualBounds() {
        val probeBounds = listOf(
            DpSize(80.dp, 44.dp),
            DpSize(110.dp, 56.dp),
            DpSize(110.dp, 110.dp),
            DpSize(220.dp, 56.dp),
            DpSize(220.dp, 110.dp),
            DpSize(110.dp, 210.dp),
            DpSize(230.dp, 220.dp),
            DpSize(380.dp, 72.dp),
            DpSize(380.dp, 320.dp)
        )
        UniversalWidgetKind.entries.forEach { kind ->
            val spec = LauncherWidgetMetadata.specFor(kind)
            probeBounds.forEach { size ->
                val resolved = LauncherWidgetSizeTier.resolveFromDpSize(size, spec.supportedSizes)
                assertThat(spec.supportedSizes).contains(resolved)
            }
        }
    }

    @Test
    fun multiInstanceConfigsRemainIndependentAndPruneSafely() {
        val cfg1 = LauncherWidgetConfig(
            kind = UniversalWidgetKind.AURA_TOP_PRIORITIES,
            themeKey = "VERTEX",
            appearanceMode = LauncherWidgetAppearanceMode.DARK.key,
            backgroundOpacity = 0.65f,
            cornerRadiusDp = 12,
            showBorder = false,
            contentDensity = LauncherWidgetContentDensity.COMPACT.key,
            showTitle = false,
            dataSource = LauncherWidgetDataSource.TOP_THREE.key,
            hideSensitiveOverride = true
        )
        val cfg2 = LauncherWidgetConfig(
            kind = UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
            themeKey = "MOCHI",
            appearanceMode = LauncherWidgetAppearanceMode.LIGHT.key,
            backgroundOpacity = 0.95f,
            cornerRadiusDp = 26,
            showBorder = true,
            selectedTrackerKey = LauncherTrackerOption.SLEEP.key,
            hideSensitiveOverride = false
        )

        LauncherWidgetBindingStore.saveConfig(context, 101, cfg1)
        LauncherWidgetBindingStore.saveConfig(context, 202, cfg2)

        val loaded1 = LauncherWidgetBindingStore.getConfig(context, 101)
        val loaded2 = LauncherWidgetBindingStore.getConfig(context, 202)
        assertThat(loaded1).isEqualTo(cfg1.normalized())
        assertThat(loaded2).isEqualTo(cfg2.normalized())

        LauncherWidgetBindingStore.removeBindings(context, intArrayOf(101))
        assertThat(LauncherWidgetBindingStore.getConfig(context, 101)).isNull()
        assertThat(LauncherWidgetBindingStore.getConfig(context, 202)).isEqualTo(cfg2.normalized())
    }

    @Test
    fun legacyBindingKeysAndProviderDefaultsMigrateWithoutDataLoss() {
        val prefs = context.getSharedPreferences("executing_launcher_widget_bindings", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("kind_77", UniversalWidgetKind.CLASSIC_QUICK_ACTIONS.name)
            .putString("theme_77", "NEON")
            .commit()

        val migrated = LauncherWidgetBindingStore.getConfig(context, 77)
        assertThat(migrated).isNotNull()
        assertThat(migrated!!.kind).isEqualTo(UniversalWidgetKind.CLASSIC_QUICK_ACTIONS)
        assertThat(migrated.themeKey).isEqualTo("NEON")

        val legacyBinding = LauncherWidgetBindingStore.getBinding(context, 77)
        assertThat(legacyBinding?.kind).isEqualTo(UniversalWidgetKind.CLASSIC_QUICK_ACTIONS)
        assertThat(legacyBinding?.themeKey).isEqualTo("NEON")

        assertThat(
            LauncherWidgetBindingStore.defaultConfigForProviderClass(HabitChecklistWidgetReceiver::class.java.name)?.kind
        ).isEqualTo(UniversalWidgetKind.MOCHI_TOP_PRIORITIES)
        assertThat(
            LauncherWidgetBindingStore.defaultConfigForProviderClass(DailyProgressWidgetReceiver::class.java.name)?.kind
        ).isEqualTo(UniversalWidgetKind.MOCHI_CONSISTENCY_RING)
        assertThat(
            LauncherWidgetBindingStore.defaultConfigForProviderClass(TopPrioritiesWidgetReceiver::class.java.name)?.kind
        ).isEqualTo(UniversalWidgetKind.AURA_TOP_PRIORITIES)
        assertThat(
            LauncherWidgetBindingStore.defaultConfigForProviderClass(QuickFocusWidgetReceiver::class.java.name)?.kind
        ).isEqualTo(UniversalWidgetKind.AURA_FOCUS_DISCIPLINE)
    }

    @Test
    fun corruptedStoredConfigFallsBackCleanlyAndClampsOutOfRangeValues() {
        val prefs = context.getSharedPreferences("executing_launcher_widget_bindings", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("config_88", "{broken-json")
            .putString("kind_88", UniversalWidgetKind.GOALS_PROGRESS.name)
            .putString("theme_88", "AURA")
            .commit()

        val recovered = LauncherWidgetBindingStore.getConfig(context, 88)
        assertThat(recovered).isNotNull()
        assertThat(recovered!!.kind).isEqualTo(UniversalWidgetKind.GOALS_PROGRESS)
        assertThat(recovered.themeKey).isEqualTo("AURA")

        val clamped = LauncherWidgetConfig(
            kind = UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
            backgroundOpacity = -0.25f,
            cornerRadiusDp = 99,
            selectedQuickActions = emptyList()
        ).normalized()
        assertThat(clamped.backgroundOpacity).isEqualTo(0.0f)
        assertThat(clamped.isFullyTransparent).isTrue()
        assertThat(clamped.cornerRadiusDp).isEqualTo(28)
        assertThat(clamped.selectedQuickActions).isEqualTo(LauncherQuickActionOption.DEFAULT_IDS)
    }

    @Test
    fun zeroPercentTransparencyStripsBackgroundAndBorderAndAppliesContrastOverrides() {
        val settings = AppSettings(baseAppearance = BaseAppearance.AMOLED)
        val transparentCfg = LauncherWidgetConfig(
            kind = UniversalWidgetKind.AURA_EXECUTION_SCORE,
            backgroundOpacity = 0.0f,
            showBorder = true,
            foregroundContrast = LauncherWidgetForegroundContrast.LIGHT_TEXT.key
        )
        val paletteLightText = LauncherWidgetVisualRenderer.resolvePalette(
            AppEdition.AURA,
            isDark = false,
            config = transparentCfg,
            settings = settings
        )
        assertThat(paletteLightText.isFullyTransparent).isTrue()
        assertThat(paletteLightText.bgColor).isEqualTo(Color.Transparent)
        assertThat(paletteLightText.surfaceColor).isEqualTo(Color.Transparent)
        assertThat(paletteLightText.showBorder).isFalse()
        assertThat(paletteLightText.textPrimary).isEqualTo(Color.White)

        val darkTextPalette = LauncherWidgetVisualRenderer.resolvePalette(
            AppEdition.AURA,
            isDark = true,
            config = transparentCfg.copy(
                foregroundContrast = LauncherWidgetForegroundContrast.DARK_TEXT.key,
                foregroundColorKey = LauncherWidgetForegroundColorOption.SLATE_INK.key
            ),
            settings = settings
        )
        assertThat(darkTextPalette.textPrimary).isEqualTo(Color(0xFF141B26))
        assertThat(LauncherWidgetOpacityPreset.nearestFor(0.0f)).isEqualTo(LauncherWidgetOpacityPreset.TRANSPARENT)
        assertThat(LauncherWidgetOpacityPreset.nearestFor(0.72f)).isEqualTo(LauncherWidgetOpacityPreset.TRANSLUCENT)
        assertThat(LauncherWidgetOpacityPreset.nearestFor(1.0f)).isEqualTo(LauncherWidgetOpacityPreset.SOLID)
    }

    @Test
    fun translucentSurfaceBitmapAndByteBudgetedLruCacheStayWithinMemoryLimit() {
        LauncherWidgetVisualRenderer.clearBitmapCache()
        val settings = AppSettings(baseAppearance = BaseAppearance.AMOLED)
        val cfg = LauncherWidgetConfig(
            kind = UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
            backgroundOpacity = 0.72f,
            showBorder = true
        )
        val palette = LauncherWidgetVisualRenderer.resolvePalette(AppEdition.MOCHI, isDark = true, config = cfg, settings = settings)
        assertThat(palette.showBorder).isTrue()
        assertThat(palette.isFullyTransparent).isFalse()

        val surfaceBmp = LauncherWidgetVisualRenderer.renderTranslucentSurfaceBitmap(
            palette = palette,
            sizeTier = LauncherWidgetSizeTier.STANDARD_4X2
        )
        assertThat(surfaceBmp.width).isGreaterThan(0)
        assertThat(LauncherWidgetVisualRenderer.cacheByteSize()).isAtMost(LauncherWidgetVisualRenderer.cacheMaxBytes())
        assertThat(LauncherWidgetVisualRenderer.cacheMaxBytes()).isEqualTo(4 * 1024 * 1024)
    }

    @Test
    fun rapidNumericIncrementsPreserveAllTapsWhileArchivedAndRollbackGuardsProtectIntegrity() = runBlocking {
        val today = LocalDate.of(2026, 12, 11)
        val clock = FixedExecutingClock(Instant.parse("2026-12-11T10:00:00Z"), ZoneOffset.UTC)
        val repo = ExecutingRepository(db, clock)

        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Very Long Habit Title That Should Truncate Cleanly Without Breaking Layout Metrics",
                type = HabitType.NUMERICAL,
                targetValue = 10.0,
                unit = "pages",
                startDateIso = today.toString()
            )
        )
        repeat(5) {
            val outcome = repo.incrementHabitValueGuarded(
                habitId = habitId,
                dateIso = today.toString(),
                delta = 1.0,
                highestObservedDate = today,
                waterCupSizeMl = 250
            )
            assertThat(outcome.applied).isTrue()
        }
        val log = db.habitLogDao().getLog(habitId, today.toString())
        assertThat(log?.recordedValue).isWithin(0.001).of(5.0)

        // Clock rollback before highestObservedDate must be rejected safely
        val pastOutcome = repo.incrementHabitValueGuarded(
            habitId = habitId,
            dateIso = today.minusDays(2).toString(),
            delta = 1.0,
            highestObservedDate = today,
            waterCupSizeMl = 250
        )
        assertThat(pastOutcome.applied).isFalse()

        // Archived habit guard
        db.habitDao().setArchived(habitId, true)
        val archivedHabit = db.habitDao().getHabit(habitId)!!
        assertThat(archivedHabit.isArchived).isTrue()

        // Advanced customization & privacy overrides normalize cleanly
        val advCfg = LauncherWidgetConfig(
            kind = UniversalWidgetKind.AURA_EXECUTION_SCORE,
            showTitle = false,
            showSecondaryInfo = false,
            minimalMode = true,
            contentAlignment = LauncherWidgetContentAlignment.CENTER.key,
            hideSensitiveOverride = true
        ).normalized()
        assertThat(advCfg.showTitle).isFalse()
        assertThat(advCfg.showSecondaryInfo).isFalse()
        assertThat(advCfg.minimalMode).isTrue()
        assertThat(advCfg.contentAlignment).isEqualTo(LauncherWidgetContentAlignment.CENTER.key)
        assertThat(advCfg.hideSensitiveOverride).isTrue()
    }

    @Test
    fun sixEditionsAndDarkLightLiteRenderDistinctPalettesAndBoundedBitmaps() {
        val settings = AppSettings(baseAppearance = BaseAppearance.AMOLED, liteMode = false)
        val palettes = AppEdition.entries.map { edition ->
            val cfg = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.AURA_EXECUTION_SCORE, edition.name)
            LauncherWidgetVisualRenderer.resolvePalette(edition, isDark = true, config = cfg, settings = settings)
        }
        assertThat(palettes.map { it.bgColor }.distinct().size).isEqualTo(AppEdition.entries.size)

        palettes.forEach { palette ->
            val ring = LauncherWidgetVisualRenderer.renderProgressRingBitmap(0.75f, palette, sizePx = 128)
            val vessel = LauncherWidgetVisualRenderer.renderHydrationVesselBitmap(0.6f, palette)
            val bars = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
                fractions = listOf(1f, 0.5f, 0.8f, 0f, 0.9f, 0.4f, 0f),
                todayIndex = 4,
                palette = palette
            )
            assertThat(ring.width).isEqualTo(128)
            assertThat(ring.height).isEqualTo(128)
            assertThat(vessel.width).isGreaterThan(0)
            assertThat(bars.width).isGreaterThan(0)
        }

        val emblem = LauncherWidgetVisualRenderer.renderRankEmblemBitmap(
            rank = DisciplineRank.THE_EXECUTOR,
            showMaxAura = true,
            sizePx = 128
        )
        assertThat(emblem.width).isEqualTo(128)
        assertThat(emblem.height).isEqualTo(128)
    }

    @Test
    fun galleryFavoritesAndSyntheticSamplesStayIsolatedFromRoom() = runBlocking {
        assertThat(LauncherWidgetBindingStore.getFavoriteKinds(context)).isEmpty()
        val afterAdd = LauncherWidgetBindingStore.toggleFavoriteKind(context, UniversalWidgetKind.GOALS_PROGRESS)
        assertThat(afterAdd).containsExactly(UniversalWidgetKind.GOALS_PROGRESS)

        val sample = LauncherWidgetPreviewSamples.DEFAULT
        assertThat(sample.executionScore).isGreaterThan(0)
        assertThat(db.habitDao().getAllHabits()).isEmpty()
        assertThat(db.goalDao().getAllGoals()).isEmpty()
    }

    @Test
    fun hydrationWidgetCalculationRespectsCupSizeAndSyncsLinkedHabit() = runBlocking {
        val today = LocalDate.of(2026, 12, 11)
        val clock = FixedExecutingClock(Instant.parse("2026-12-11T10:00:00Z"), ZoneOffset.UTC)
        val repo = ExecutingRepository(db, clock)

        val waterTrackerId = db.personalTrackerDao().insertTrackerIgnore(
            PersonalTrackerEntity(
                key = "water",
                name = "Water",
                unit = "L",
                dailyTarget = 2.5,
                minScale = 0.0,
                maxScale = 6.0,
                step = 0.25,
                isEnabled = true
            )
        )
        val waterHabitId = repo.saveHabit(
            HabitEntity(
                name = "Drink Water",
                type = HabitType.NUMERICAL,
                targetValue = 2.5,
                unit = "L",
                startDateIso = today.toString(),
                linkedTrackerId = waterTrackerId
            )
        )
        repo.linkHabitToTracker(waterHabitId, waterTrackerId, LinkResolutionStrategy.USE_HIGHER_VALUE, today.toString(), 250)

        val tracker = db.personalTrackerDao().getTracker(waterTrackerId)!!
        val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(tracker, waterCupSizeMl = 500)
        assertThat(delta).isWithin(0.001).of(0.5)

        val outcome = repo.incrementTrackerValueWithLinkedHabits(
            trackerId = waterTrackerId,
            dateIso = today.toString(),
            delta = delta,
            clampToScale = true,
            highestObservedDate = today,
            waterCupSizeMl = 500
        )
        assertThat(outcome.applied).isTrue()
        assertThat(outcome.newTrackerValue).isWithin(0.001).of(0.5)

        val syncedHabitLog = db.habitLogDao().getLog(waterHabitId, today.toString())
        assertThat(syncedHabitLog?.recordedValue).isWithin(0.001).of(0.5)
        assertThat(syncedHabitLog?.state).isEqualTo(HabitDayState.PARTIALLY_COMPLETED)
    }

    @Test
    fun focusTimerEngineAndWeekStartAndPinFallbackBehaveHonestAndDeterministic() {
        val elapsed = FocusTimerEngine.computeElapsedMillis(
            isRunning = true,
            startEpochMs = 10_000L,
            accumulatedMs = 60_000L,
            nowEpochMs = 70_000L
        )
        assertThat(elapsed).isEqualTo(120_000L)
        val remaining = FocusTimerEngine.computeRemainingSeconds(FocusModeType.POMODORO, 25 * 60, elapsed)
        assertThat(remaining).isEqualTo(23 * 60)
        assertThat(FocusTimerEngine.formatMmSs(remaining)).isEqualTo("23:00")

        val mondaySettings = AppSettings(weekStartDay = 1)
        val sundaySettings = AppSettings(weekStartDay = 7)
        assertThat(mondaySettings.resolvedFirstDayOfWeek()).isEqualTo(DayOfWeek.MONDAY)
        assertThat(sundaySettings.resolvedFirstDayOfWeek()).isEqualTo(DayOfWeek.SUNDAY)

        val pinStatus = requestPinConfiguredLauncherWidget(
            context,
            LauncherWidgetConfig.defaultFor(UniversalWidgetKind.AURA_EXECUTION_SCORE)
        )
        assertThat(pinStatus).isEqualTo(PinWidgetStatus.UNSUPPORTED)
        assertThat(LauncherWidgetBindingStore.getBinding(context, AppWidgetManager.INVALID_APPWIDGET_ID)).isNull()
    }
}
