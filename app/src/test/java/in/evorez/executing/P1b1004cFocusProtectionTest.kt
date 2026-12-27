package `in`.evorez.executing

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusProfilesCatalog
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.engine.UsageEventKind
import `in`.evorez.executing.domain.engine.UsageTimelineEvent
import `in`.evorez.executing.domain.model.FocusAppLimitRule
import `in`.evorez.executing.domain.model.FocusAppUsageEntry
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusDailyUsageLog
import `in`.evorez.executing.domain.model.FocusDistractionCategory
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusInterventionKind
import `in`.evorez.executing.domain.model.FocusLimitScope
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.focus.FocusTileService
import `in`.evorez.executing.platform.focus.ShortFormInspectResult
import `in`.evorez.executing.platform.focus.ShortFormViewInspector
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class P1b1004cFocusProtectionTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        FocusProtectionRuntime.clearAllowances()
    }

    @After
    fun tearDown() {
        FocusProtectionRuntime.clearAllowances()
        ExecutingDatabase.getInstance(app).close()
    }

    private fun resolveRepoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun essentialSafetyApps_neverBlockedOrAttributedEvenIfListed() {
        val essentials = listOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.server.telecom",
            "com.android.settings",
            "com.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.systemui",
            "com.android.phone",
            "in.evorez.executing"
        )
        essentials.forEach { pkg ->
            assertTrue("Expected essential safety exclusion for $pkg", FocusEssentialApps.isEssentialPackage(pkg))
        }

        val badProfile = FocusProfile(
            id = "test_strict",
            name = "Test Strict",
            blockerMode = FocusBlockerMode.STRICT,
            blockedPackages = essentials + "com.instagram.android"
        )
        val settings = AppSettings(
            focusProtectionEnabled = true,
            activeFocusRunning = true,
            activeFocusPhase = FocusSessionPhase.WORK.name,
            activeFocusProfileId = badProfile.id,
            activeFocusBlockerMode = FocusBlockerMode.STRICT.name,
            focusProfilesJson = FocusStoreCodec.encodeProfiles(listOf(badProfile))
        )

        essentials.forEach { pkg ->
            assertFalse("Must never block essential app $pkg", FocusProtectionRuntime.shouldBlockPackage(settings, pkg))
            val decision = FocusProtectionRuntime.evaluatePackageIntervention(settings, pkg)
            assertEquals(FocusInterventionKind.ALLOW, decision.kind)
        }
        assertTrue(FocusProtectionRuntime.shouldBlockPackage(settings, "com.instagram.android"))
    }

    @Test
    fun allowlistAndProfileAllowedPackages_overrideBlockingAndLimits() {
        val profile = FocusProfile(
            id = "deep_work",
            name = "Deep Work",
            blockerMode = FocusBlockerMode.BALANCED,
            blockedPackages = listOf("com.instagram.android", "com.slack"),
            allowedPackages = listOf("com.slack")
        )
        val limits = listOf(
            FocusAppLimitRule(
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                weekdayLimitMinutes = 1,
                weekendLimitMinutes = 1,
                scope = FocusLimitScope.ALWAYS,
                enabled = true
            )
        )
        val settings = AppSettings(
            focusProtectionEnabled = true,
            activeFocusRunning = true,
            activeFocusPhase = FocusSessionPhase.WORK.name,
            activeFocusProfileId = profile.id,
            focusProfilesJson = FocusStoreCodec.encodeProfiles(listOf(profile)),
            focusAllowedPackages = setOf("com.whatsapp"),
            focusAppLimitsJson = FocusStoreCodec.encodeAppLimits(limits),
            focusLimitAllDayEnabled = true
        )
        val todayLog = FocusDailyUsageLog(
            dateIso = LocalDate.now().toString(),
            entries = listOf(
                FocusAppUsageEntry(
                    packageName = "com.whatsapp",
                    appLabel = "WhatsApp",
                    usedMillis = 30 * 60_000L,
                    openCount = 12
                )
            )
        )

        assertFalse(FocusProtectionRuntime.shouldBlockPackage(settings, "com.slack"))
        assertEquals(
            FocusInterventionKind.ALLOW,
            FocusProtectionRuntime.evaluatePackageIntervention(settings, "com.whatsapp", todayUsageLog = todayLog).kind
        )
        assertEquals(
            FocusInterventionKind.BLOCK_FOCUS,
            FocusProtectionRuntime.evaluatePackageIntervention(settings, "com.instagram.android", todayUsageLog = todayLog).kind
        )
    }

    @Test
    fun usageEngine_handlesDeduplicationMissingPauseScreenOffRebootAndMidnightSplit() {
        val zone = ZoneId.of("UTC")
        val day1 = LocalDate.of(2026, 12, 10)
        val day2 = LocalDate.of(2026, 12, 11)
        val d1Start = day1.atStartOfDay(zone).toInstant().toEpochMilli()
        val d2Start = day2.atStartOfDay(zone).toInstant().toEpochMilli()

        val events = listOf(
            // Duplicate resume within 250ms -> single open + single interval
            UsageTimelineEvent("com.instagram.android", d1Start + 10 * 60_000L, UsageEventKind.FOREGROUND_RESUMED),
            UsageTimelineEvent("com.instagram.android", d1Start + 10 * 60_000L + 100L, UsageEventKind.FOREGROUND_RESUMED),
            // Missing pause when switching directly to YouTube at +15m -> IG gets 5m
            UsageTimelineEvent("com.google.android.youtube", d1Start + 15 * 60_000L, UsageEventKind.FOREGROUND_RESUMED),
            // Screen turns off at +20m -> YouTube gets 5m, screen-off closes active app
            UsageTimelineEvent("android", d1Start + 20 * 60_000L, UsageEventKind.SCREEN_NON_INTERACTIVE),
            // Shutdown + startup clears stale state; overnight session starts 23:55 on day1 across midnight to 00:10 on day2
            UsageTimelineEvent("android", d1Start + 21 * 60_000L, UsageEventKind.DEVICE_SHUTDOWN),
            UsageTimelineEvent("android", d1Start + 22 * 60_000L, UsageEventKind.DEVICE_STARTUP),
            UsageTimelineEvent("com.reddit.frontpage", d2Start - 5 * 60_000L, UsageEventKind.FOREGROUND_RESUMED),
            UsageTimelineEvent("com.reddit.frontpage", d2Start + 10 * 60_000L, UsageEventKind.FOREGROUND_PAUSED)
        )

        val day1Result = FocusUsageEngine.computeDailyUsage(
            events = events,
            targetDate = day1,
            zoneId = zone,
            nowMillis = d2Start + 15 * 60_000L
        )
        val igD1 = day1Result.entries.first { it.packageName == "com.instagram.android" }
        val ytD1 = day1Result.entries.first { it.packageName == "com.google.android.youtube" }
        val redditD1 = day1Result.entries.first { it.packageName == "com.reddit.frontpage" }

        assertEquals(5 * 60_000L, igD1.usedMillis)
        assertEquals(1, igD1.openCount)
        assertEquals(5 * 60_000L, ytD1.usedMillis)
        assertEquals(1, ytD1.openCount)
        assertEquals(5 * 60_000L, redditD1.usedMillis)

        val day2Result = FocusUsageEngine.computeDailyUsage(
            events = events,
            targetDate = day2,
            zoneId = zone,
            nowMillis = d2Start + 15 * 60_000L
        )
        val redditD2 = day2Result.entries.first { it.packageName == "com.reddit.frontpage" }
        assertEquals(10 * 60_000L, redditD2.usedMillis)
    }

    @Test
    fun liveOpenEvent_deduplicatesBouncesAndResetsOnMidnightChange() {
        val day1 = LocalDate.of(2026, 12, 10)
        val day2 = LocalDate.of(2026, 12, 11)

        val (log1, counted1) = FocusUsageEngine.recordLiveOpenEvent(
            currentLog = null,
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            nowMillis = 1_000_000L,
            today = day1
        )
        assertTrue(counted1)
        assertEquals(1, log1.entries.first().openCount)

        // Rapid bounce within 3s debounce is ignored
        val (log2, counted2) = FocusUsageEngine.recordLiveOpenEvent(
            currentLog = log1,
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            nowMillis = 1_002_000L,
            today = day1
        )
        assertFalse(counted2)
        assertEquals(1, log2.entries.first().openCount)

        // Next calendar day resets count cleanly
        val (log3, counted3) = FocusUsageEngine.recordLiveOpenEvent(
            currentLog = log2,
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            nowMillis = 2_000_000L,
            today = day2
        )
        assertTrue(counted3)
        assertEquals(day2.toString(), log3.dateIso)
        assertEquals(1, log3.entries.first().openCount)
    }

    @Test
    fun dailyLimits_weekdayWeekendMaxOpensCooldownApproachingAndScopeRespected() {
        val rule = FocusAppLimitRule(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            weekdayLimitMinutes = 20,
            weekendLimitMinutes = 40,
            maxDailyOpenings = 5,
            openingCooldownMinutes = 3,
            warningThresholdPercent = 80,
            scope = FocusLimitScope.ALWAYS,
            enabled = true
        )
        val monday = LocalDateTime.of(2026, 12, 7, 14, 0) // Monday
        val saturday = LocalDateTime.of(2026, 12, 12, 14, 0) // Saturday

        val usage25m = FocusAppUsageEntry(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            usedMillis = 25 * 60_000L,
            openCount = 3
        )

        // Weekday 20m limit exceeded at 25m
        val weekdayDecision = FocusUsageEngine.evaluateLimitIntervention(
            packageName = "com.instagram.android",
            rule = rule,
            restrictionConfig = null,
            usageEntry = usage25m,
            lastAllowedAtMs = null,
            nowEpochMs = 10_000_000L,
            nowDateTime = monday,
            focusRunning = false,
            focusLimitDuringFocus = true,
            focusLimitDuringSchedules = true,
            focusLimitAllDayEnabled = true,
            schedules = emptyList(),
            skippedScheduleKeys = emptySet(),
            globalCooldownSeconds = 0,
            defaultDelaySeconds = 5,
            defaultAllowMinutes = 5
        )
        assertEquals(FocusInterventionKind.LIMIT_TIME_REACHED, weekdayDecision.kind)

        // Weekend 40m limit still has 15m left at 25m
        val weekendDecision = FocusUsageEngine.evaluateLimitIntervention(
            packageName = "com.instagram.android",
            rule = rule,
            restrictionConfig = null,
            usageEntry = usage25m,
            lastAllowedAtMs = null,
            nowEpochMs = 10_000_000L,
            nowDateTime = saturday,
            focusRunning = false,
            focusLimitDuringFocus = true,
            focusLimitDuringSchedules = true,
            focusLimitAllDayEnabled = true,
            schedules = emptyList(),
            skippedScheduleKeys = emptySet(),
            globalCooldownSeconds = 0,
            defaultDelaySeconds = 5,
            defaultAllowMinutes = 5
        )
        assertEquals(FocusInterventionKind.ALLOW, weekendDecision.kind)
        assertEquals(15, weekendDecision.remainingMinutes)

        // All-day disabled -> out of scope
        val optOutDecision = FocusUsageEngine.evaluateLimitIntervention(
            packageName = "com.instagram.android",
            rule = rule,
            restrictionConfig = null,
            usageEntry = usage25m,
            lastAllowedAtMs = null,
            nowEpochMs = 10_000_000L,
            nowDateTime = monday,
            focusRunning = false,
            focusLimitDuringFocus = true,
            focusLimitDuringSchedules = true,
            focusLimitAllDayEnabled = false,
            schedules = emptyList(),
            skippedScheduleKeys = emptySet(),
            globalCooldownSeconds = 0,
            defaultDelaySeconds = 5,
            defaultAllowMinutes = 5
        )
        assertEquals(FocusInterventionKind.ALLOW, optOutDecision.kind)

        // Max openings reached
        val maxOpenDecision = FocusUsageEngine.evaluateLimitIntervention(
            packageName = "com.instagram.android",
            rule = rule,
            restrictionConfig = null,
            usageEntry = usage25m.copy(usedMillis = 5 * 60_000L, openCount = 5),
            lastAllowedAtMs = null,
            nowEpochMs = 10_000_000L,
            nowDateTime = monday,
            focusRunning = false,
            focusLimitDuringFocus = true,
            focusLimitDuringSchedules = true,
            focusLimitAllDayEnabled = true,
            schedules = emptyList(),
            skippedScheduleKeys = emptySet(),
            globalCooldownSeconds = 0,
            defaultDelaySeconds = 5,
            defaultAllowMinutes = 5
        )
        assertEquals(FocusInterventionKind.LIMIT_OPENINGS_REACHED, maxOpenDecision.kind)

        // Approaching limit warning (17m / 20m = 85% >= 80%)
        assertTrue(
            FocusUsageEngine.shouldEmitApproachingLimitWarning(
                rule = rule,
                usageEntry = usage25m.copy(usedMillis = 17 * 60_000L),
                alreadyWarnedPackages = emptySet(),
                today = monday.toLocalDate()
            )
        )
        assertFalse(
            FocusUsageEngine.shouldEmitApproachingLimitWarning(
                rule = rule,
                usageEntry = usage25m.copy(usedMillis = 17 * 60_000L),
                alreadyWarnedPackages = setOf("com.instagram.android"),
                today = monday.toLocalDate()
            )
        )
    }

    @Test
    fun intentionalOpening_temporaryAccessExpiresAndStrictModeResistsAllowance() {
        val balancedProfile = FocusProfile(
            id = "balanced_p",
            name = "Balanced",
            blockerMode = FocusBlockerMode.BALANCED,
            blockedPackages = listOf("com.instagram.android"),
            intentionalOpeningPackages = listOf("com.instagram.android")
        )
        val strictProfile = balancedProfile.copy(id = "strict_p", blockerMode = FocusBlockerMode.STRICT)

        val balancedSettings = AppSettings(
            focusProtectionEnabled = true,
            activeFocusRunning = true,
            activeFocusPhase = FocusSessionPhase.WORK.name,
            activeFocusProfileId = balancedProfile.id,
            activeFocusBlockerMode = FocusBlockerMode.BALANCED.name,
            focusProfilesJson = FocusStoreCodec.encodeProfiles(listOf(balancedProfile, strictProfile))
        )
        val strictSettings = balancedSettings.copy(
            activeFocusProfileId = strictProfile.id,
            activeFocusBlockerMode = FocusBlockerMode.STRICT.name
        )

        val t0 = 1_000_000L
        FocusProtectionRuntime.grantIntentionalAllowance("com.instagram.android", durationMinutes = 5, nowMs = t0, reason = "Quick reply")

        // Balanced mode respects temporary allowance before expiry, blocks right after expiry
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(balancedSettings, "com.instagram.android", nowMs = t0 + 60_000L))
        assertEquals(
            FocusInterventionKind.ALLOW,
            FocusProtectionRuntime.evaluatePackageIntervention(balancedSettings, "com.instagram.android", nowMs = t0 + 60_000L).kind
        )
        assertTrue(FocusProtectionRuntime.shouldBlockPackage(balancedSettings, "com.instagram.android", nowMs = t0 + 5 * 60_000L + 1L))

        // Strict Mode resists ordinary temporary allowances
        FocusProtectionRuntime.grantIntentionalAllowance("com.instagram.android", durationMinutes = 5, nowMs = t0)
        assertTrue(FocusProtectionRuntime.shouldBlockPackage(strictSettings, "com.instagram.android", nowMs = t0 + 10_000L))
        assertEquals(
            FocusInterventionKind.BLOCK_FOCUS,
            FocusProtectionRuntime.evaluatePackageIntervention(strictSettings, "com.instagram.android", nowMs = t0 + 10_000L).kind
        )
    }

    @Test
    fun realTimeLimitAndCooldown_workWithoutWaitingFor15MinWorker() {
        val today = LocalDate.now()
        val rule = FocusAppLimitRule(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            weekdayLimitMinutes = 5,
            weekendLimitMinutes = 5,
            openingCooldownMinutes = 2,
            scope = FocusLimitScope.ALWAYS,
            enabled = true
        )
        val settings = AppSettings(
            focusProtectionEnabled = true,
            focusLimitAllDayEnabled = true,
            focusAppLimitsJson = FocusStoreCodec.encodeAppLimits(listOf(rule))
        )

        val t0 = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 9 * 3_600_000L
        val (firstOpenLog, counted) = FocusUsageEngine.recordLiveOpenEvent(
            currentLog = null,
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            nowMillis = t0,
            today = today
        )
        assertTrue(counted)

        // First open must NOT false-trigger cooldown on itself
        assertEquals(
            FocusInterventionKind.ALLOW,
            FocusProtectionRuntime.evaluatePackageIntervention(
                settings = settings,
                packageName = "com.instagram.android",
                nowMs = t0,
                nowDateTime = LocalDateTime.of(today.year, today.month, today.dayOfMonth, 9, 0),
                todayUsageLog = firstOpenLog
            ).kind
        )

        // Exiting after 10s and reopening 20s later triggers COOLDOWN_ACTIVE
        FocusProtectionRuntime.recordForegroundExit("com.instagram.android", t0 + 10_000L)
        val cooldownDecision = FocusProtectionRuntime.evaluatePackageIntervention(
            settings = settings,
            packageName = "com.instagram.android",
            nowMs = t0 + 30_000L,
            nowDateTime = LocalDateTime.of(today.year, today.month, today.dayOfMonth, 9, 0),
            todayUsageLog = firstOpenLog
        )
        assertEquals(FocusInterventionKind.COOLDOWN_ACTIVE, cooldownDecision.kind)

        // Live foreground span reaching 5m triggers LIMIT_TIME_REACHED immediately
        val fiveMinLog = FocusUsageEngine.recordLiveForegroundDuration(
            currentLog = firstOpenLog,
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            enteredAtMillis = t0,
            exitedAtMillis = t0 + 5 * 60_000L,
            today = today
        )
        val limitDecision = FocusProtectionRuntime.evaluatePackageIntervention(
            settings = settings,
            packageName = "com.instagram.android",
            nowMs = t0 + 10 * 60_000L,
            nowDateTime = LocalDateTime.of(today.year, today.month, today.dayOfMonth, 9, 10),
            todayUsageLog = fiveMinLog
        )
        assertEquals(FocusInterventionKind.LIMIT_TIME_REACHED, limitDecision.kind)

        // Turning protection OFF disables all intervention immediately
        val disabledSettings = settings.copy(focusProtectionEnabled = false)
        assertEquals(
            FocusInterventionKind.ALLOW,
            FocusProtectionRuntime.evaluatePackageIntervention(
                settings = disabledSettings,
                packageName = "com.instagram.android",
                nowMs = t0 + 10 * 60_000L,
                todayUsageLog = fiveMinLog
            ).kind
        )
    }

    @Test
    fun emergencyExit_releasesProtectionAndClearsTemporaryAllowances() = runBlocking {
        val startRes = FocusSessionCoordinator.startOrResume(
            context = app,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            label = "Strict Block"
        )
        assertTrue(startRes.started)
        FocusProtectionRuntime.grantIntentionalAllowance("com.instagram.android", 5)
        assertTrue(FocusProtectionRuntime.isTemporarilyAllowed("com.instagram.android"))

        val endRes = FocusSessionCoordinator.finalizeSession(
            context = app,
            completed = false,
            updateLinkedHabit = true,
            emitCompletionAlert = false,
            cancelScheduledAutoContinue = true
        )
        assertTrue(endRes.finalized)
        assertFalse(FocusProtectionRuntime.isTemporarilyAllowed("com.instagram.android"))

        val afterSettings = PreferencesRepository(app).getSnapshot()
        assertFalse(afterSettings.activeFocusRunning)
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(afterSettings, "com.instagram.android"))
    }

    @Test
    fun shortFormInspector_protectsNormalVideosAndDmsAndFlagsUnverifiedUiGracefully() {
        // Positive matches
        assertEquals(
            ShortFormInspectResult.SHORT_FORM_DETECTED,
            ShortFormViewInspector.inspect("com.google.android.youtube", listOf("com.google.android.youtube:id/reel_recycler"))
        )
        assertEquals(
            ShortFormInspectResult.SHORT_FORM_DETECTED,
            ShortFormViewInspector.inspect("com.instagram.android", listOf("com.instagram.android:id/clips_viewer_view_pager"))
        )

        // Negative safety guards: DMs & standard long-form watch player must NEVER trigger
        assertEquals(
            ShortFormInspectResult.SAFE_NON_SHORT_FORM,
            ShortFormViewInspector.inspect(
                "com.instagram.android",
                listOf("com.instagram.android:id/direct_thread_recycler", "com.instagram.android:id/clips_viewer")
            )
        )
        assertEquals(
            ShortFormInspectResult.SAFE_NON_SHORT_FORM,
            ShortFormViewInspector.inspect(
                "com.google.android.youtube",
                listOf("com.google.android.youtube:id/watch_player")
            )
        )

        // Empty/obfuscated view IDs -> UNVERIFIED_UI (manual fallback only)
        assertEquals(
            ShortFormInspectResult.UNVERIFIED_UI,
            ShortFormViewInspector.inspect("com.instagram.android", emptyList())
        )

        // Individual feature toggles respected
        val profile = FocusProfilesCatalog.BUILT_IN_PROFILES.first().copy(shortFormGuardEnabled = true)
        val ytOnlyOff = AppSettings(
            focusProtectionEnabled = true,
            focusShortFormGuardEnabled = true,
            focusShortFormYouTubeEnabled = false,
            focusShortFormInstagramEnabled = true,
            focusProfilesJson = FocusStoreCodec.encodeProfiles(listOf(profile))
        )
        assertFalse(FocusProtectionRuntime.shouldCheckShortFormForPackage(ytOnlyOff, profile, "com.google.android.youtube"))
        assertTrue(FocusProtectionRuntime.shouldCheckShortFormForPackage(ytOnlyOff, profile, "com.instagram.android"))
    }

    @Test
    fun readinessStates_neverReportActiveWhenAccessibilityUnenabled() {
        val baseSettings = AppSettings(
            focusProtectionEnabled = true,
            focusAccessibilityGuardEnabled = false
        )
        val snap = FocusCapabilities.snapshot(app, shortFormOptIn = false, settings = baseSettings)
        assertFalse(snap.isAccessibilityServiceEnabled)
        assertTrue(snap.protectionReadiness != FocusProtectionReadiness.ACTIVE_PROTECTION)

        // Permission revoked while previously active -> INTERRUPTED
        val revokedSettings = AppSettings(
            focusProtectionEnabled = true,
            focusAccessibilityGuardEnabled = true
        )
        val revokedSnap = FocusCapabilities.snapshot(app, shortFormOptIn = false, settings = revokedSettings)
        assertEquals(FocusProtectionReadiness.INTERRUPTED, revokedSnap.protectionReadiness)

        // User disabled protection -> DISABLED
        val disabledSnap = FocusCapabilities.snapshot(
            app,
            shortFormOptIn = false,
            settings = AppSettings(focusProtectionEnabled = false)
        )
        assertEquals(FocusProtectionReadiness.DISABLED, disabledSnap.protectionReadiness)
    }

    @Test
    fun screenTimeInsights_neverFabricatesUnavailableStats() {
        val today = LocalDate.of(2026, 12, 11)
        val noAccess = FocusUsageEngine.buildScreenTimeInsights(
            hasUsageAccess = false,
            usageHistory = emptyList(),
            limits = emptyList(),
            sessions = emptyList(),
            interruptions = emptyList(),
            today = today
        )
        assertFalse(noAccess.hasUsageAccess)
        assertEquals(0, noAccess.todayScreenTimeMinutes)
        assertNull(noAccess.yesterdayMinutes)
        assertNull(noAccess.weeklyAverageMinutes)
        assertNull(noAccess.weeklyDeltaPercent)
        assertTrue(noAccess.mostUsedApps.isEmpty())

        // With Usage Access + today only (no prior history), yesterday & weekly delta stay null (not invented!)
        val todayOnlyLog = FocusDailyUsageLog(
            dateIso = today.toString(),
            entries = listOf(
                FocusAppUsageEntry(
                    packageName = "com.instagram.android",
                    appLabel = "Instagram",
                    usedMillis = 18 * 60_000L,
                    openCount = 4,
                    category = FocusDistractionCategory.SOCIAL
                )
            )
        )
        val withToday = FocusUsageEngine.buildScreenTimeInsights(
            hasUsageAccess = true,
            usageHistory = listOf(todayOnlyLog),
            limits = listOf(
                FocusAppLimitRule(
                    packageName = "com.instagram.android",
                    appLabel = "Instagram",
                    weekdayLimitMinutes = 30,
                    weekendLimitMinutes = 30,
                    enabled = true
                )
            ),
            sessions = listOf(
                FocusSessionEntity(
                    id = 1L,
                    dateIso = today.toString(),
                    mode = FocusModeType.POMODORO,
                    phase = FocusSessionPhase.WORK,
                    plannedSeconds = 1500,
                    elapsedSeconds = 1500,
                    startedAtMillis = 1_000L,
                    endedAtMillis = 1_501_000L,
                    completed = true
                )
            ),
            interruptions = listOf(
                FocusInterruptionEvent(
                    packageName = "com.instagram.android",
                    appLabel = "Instagram",
                    timestampMillis = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60_000L,
                    actionTaken = "intentional_open"
                )
            ),
            today = today
        )
        assertTrue(withToday.hasUsageAccess)
        assertEquals(18, withToday.todayScreenTimeMinutes)
        assertNull(withToday.yesterdayMinutes)
        assertNull(withToday.weeklyDeltaPercent)
        assertEquals(25, withToday.todayFocusMinutes)
        assertEquals(1, withToday.totalInterventionsToday)
        assertEquals(12, withToday.mostUsedApps.first().remainingMinutes)
    }

    @Test
    fun manifestAndPrivacyBoundaries_noForbiddenPermissionsOrContentFields() {
        val manifest = File(resolveRepoRoot(), "app/src/main/AndroidManifest.xml").readText()
        // P2.1 authorizes INTERNET strictly for Google Sign-In & optional Drive appDataFolder backup;
        // invasive/VPN/overlay/tracking permissions remain banned.
        assertTrue(manifest.contains("android.permission.INTERNET"))
        assertFalse("AD_ID must not be added", manifest.contains("com.google.android.gms.permission.AD_ID"))
        assertFalse("SYSTEM_ALERT_WINDOW must not be added", manifest.contains("android.permission.SYSTEM_ALERT_WINDOW"))
        assertFalse("BIND_VPN_SERVICE must not be added", manifest.contains("android.permission.BIND_VPN_SERVICE"))
        assertTrue(manifest.contains("android.permission.PACKAGE_USAGE_STATS"))

        // Privacy-safe interruption & usage models hold no screenshots, passwords, or message text
        val fields = FocusInterruptionEvent::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse(fields.any { "message" in it || "password" in it || "keystroke" in it || "screenshot" in it || "url" in it })

        // Quick Settings tile controller instantiates cleanly via Robolectric
        val tileController = Robolectric.buildService(FocusTileService::class.java).create()
        assertNotNull(tileController.get())
    }
}
