package `in`.evorez.executing

import `in`.evorez.executing.data.backup.PasswordStrengthAdvisor
import `in`.evorez.executing.data.backup.PasswordStrengthTier
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusAnalyticsEngine
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusProfilesCatalog
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusHeatmapRange
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class P1b1004FocusAndBackupTest {

    private fun resolveRepoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun encryptedBackup_acceptsAnyNonEmptyPassword_whileAdvisorRemainsInformational() {
        val payload = """{"meta":{"schemaVersion":2},"habits":[]}"""

        // Short 1-char, 3-char, and 5-char passwords all encrypt and decrypt cleanly
        for (pwd in listOf("x", "123", "12345", "StrongPassphrase!2026")) {
            val encrypted = PortableEncryptedBackupEngine.encrypt(payload, pwd)
            val decrypted = PortableEncryptedBackupEngine.decrypt(encrypted, pwd.toCharArray())
            assertTrue("Expected decrypt success for $pwd", decrypted.isSuccess)
            assertEquals(payload, decrypted.getOrThrow().plaintextJson)

            val wrong = PortableEncryptedBackupEngine.decrypt(encrypted, (pwd + "_wrong").toCharArray())
            assertTrue("Expected decrypt failure for wrong password", wrong.isFailure)
        }

        // Empty password is still rejected
        try {
            PortableEncryptedBackupEngine.encrypt(payload, "")
            fail("Expected IllegalArgumentException for empty password")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        // Strength advisor remains purely informational
        val weak = PasswordStrengthAdvisor.evaluate("12345")
        // Any non-empty password may be used: the advisor warns, it never blocks.
        assertTrue(weak.meetsMinimum)
        assertEquals(PasswordStrengthTier.WEAK, weak.tier)
        val emptyAssessment = PasswordStrengthAdvisor.evaluate("")
        assertFalse(emptyAssessment.meetsMinimum)
        val strong = PasswordStrengthAdvisor.evaluate("StrongPassphrase!2026")
        assertTrue(strong.meetsMinimum)
    }

    @Test
    fun focusTimerEngine_resilientMonotonicMath_preventsWallClockDrift() {
        // Wall clock jumped backwards by 1 hour, monotonic advanced by 5 minutes
        val elapsed = FocusTimerEngine.computeResilientElapsedMillis(
            isRunning = true,
            startEpochMs = 1_000_000_000L,
            startElapsedRealtimeMs = 50_000L,
            accumulatedMs = 60_000L,
            nowEpochMs = 999_000_000L, // backward clock jump!
            nowElapsedRealtimeMs = 350_000L // +300s monotonic
        )
        assertEquals(360_000L, elapsed)

        // Fallback to epoch when monotonic anchor is 0 (restored / cold)
        val fallbackElapsed = FocusTimerEngine.computeResilientElapsedMillis(
            isRunning = true,
            startEpochMs = 1_000_000L,
            startElapsedRealtimeMs = 0L,
            accumulatedMs = 15_000L,
            nowEpochMs = 1_045_000L,
            nowElapsedRealtimeMs = 999_999L
        )
        assertEquals(60_000L, fallbackElapsed)

        // Extend & Pomodoro phase cycle
        assertEquals(1800, FocusTimerEngine.extendPlannedSeconds(1500, 5))
        assertEquals(FocusSessionPhase.SHORT_BREAK to 1, FocusTimerEngine.nextPomodoroPhase(FocusSessionPhase.WORK, 1, 4))
        assertEquals(FocusSessionPhase.LONG_BREAK to 4, FocusTimerEngine.nextPomodoroPhase(FocusSessionPhase.WORK, 4, 4))
        assertEquals(FocusSessionPhase.WORK to 2, FocusTimerEngine.nextPomodoroPhase(FocusSessionPhase.SHORT_BREAK, 1, 4))
        assertEquals(FocusSessionPhase.WORK to 1, FocusTimerEngine.nextPomodoroPhase(FocusSessionPhase.LONG_BREAK, 4, 4))
    }

    @Test
    fun focusProfilesAndCodec_roundTripAndSafeDefaults() {
        val defaults = FocusProfilesCatalog.BUILT_IN_PROFILES
        assertTrue(defaults.size >= 6)
        assertTrue(defaults.any { it.id == "deep_work" && it.isBuiltIn })
        assertTrue(defaults.any { it.id == "exam_mode" && it.blockerMode == FocusBlockerMode.STRICT })

        val custom = FocusProfile(
            id = "custom_sprint",
            name = "Custom Sprint",
            mode = FocusModeType.COUNTDOWN,
            durationMinutes = 40,
            blockerMode = FocusBlockerMode.BALANCED,
            blockedPackages = listOf("com.instagram.android", "com.zhiliaoapp.musically"),
            isBuiltIn = false
        )
        val encoded = FocusStoreCodec.encodeProfiles(defaults + custom)
        val decoded = FocusStoreCodec.decodeProfiles(encoded)
        assertEquals(defaults.size + 1, decoded.size)
        assertEquals(custom, decoded.first { it.id == "custom_sprint" })

        // Corrupt JSON safely falls back to built-in catalog
        assertEquals(defaults, FocusStoreCodec.decodeProfiles("{corrupt-json"))
        assertEquals(emptyList<FocusScheduleRule>(), FocusStoreCodec.decodeSchedules("bad"))
        assertEquals(emptyList<FocusInterruptionEvent>(), FocusStoreCodec.decodeInterruptions("bad"))
        // Ambient soundscapes were removed from the product (owner 2026-12-24); the profile model
        // no longer carries them, so nothing to assert here.
    }

    @Test
    fun focusEssentialSafetyApps_andProtectionModes_enforceInvariants() {
        FocusProtectionRuntime.clearAllowances()
        val strictProfile = FocusProfile(
            id = "strict_test",
            name = "Strict",
            blockerMode = FocusBlockerMode.STRICT,
            blockedPackages = listOf("com.instagram.android", "com.android.dialer", "in.evorez.executing")
        )
        val balancedProfile = strictProfile.copy(id = "balanced_test", blockerMode = FocusBlockerMode.BALANCED)
        val idleProfile = strictProfile.copy(id = "idle_test", blockerMode = FocusBlockerMode.GENTLE, blockedPackages = emptyList())

        assertTrue(FocusEssentialApps.isEssentialPackage("com.android.dialer"))
        assertTrue(FocusEssentialApps.isEssentialPackage("com.google.android.dialer"))
        assertTrue(FocusEssentialApps.isEssentialPackage("com.android.settings"))
        assertTrue(FocusEssentialApps.isEssentialPackage("in.evorez.executing"))

        val encodedProfiles = FocusStoreCodec.encodeProfiles(listOf(strictProfile, balancedProfile, idleProfile))
        val strictSettings = AppSettings(
            activeFocusRunning = true,
            activeFocusPhase = FocusSessionPhase.WORK.name,
            activeFocusProfileId = "strict_test",
            activeFocusBlockerMode = FocusBlockerMode.STRICT.name,
            focusProfilesJson = encodedProfiles
        )
        val balancedSettings = strictSettings.copy(
            activeFocusProfileId = "balanced_test",
            activeFocusBlockerMode = FocusBlockerMode.BALANCED.name
        )
        val unblockedSettings = strictSettings.copy(
            activeFocusProfileId = "idle_test",
            activeFocusBlockerMode = FocusBlockerMode.GENTLE.name
        )

        // Essential apps never blocked even in STRICT (and stripped by FocusStoreCodec.encodeProfiles)
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(strictSettings, "com.android.dialer", 10_000L))
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(strictSettings, "in.evorez.executing", 10_000L))

        // Social app blocked in STRICT & BALANCED, not blocked when profile has empty blocklist
        assertTrue(FocusProtectionRuntime.shouldBlockPackage(strictSettings, "com.instagram.android", 10_000L))
        assertTrue(FocusProtectionRuntime.shouldBlockPackage(balancedSettings, "com.instagram.android", 10_000L))
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(unblockedSettings, "com.instagram.android", 10_000L))

        // Temporary allowance unlocks BALANCED but NOT STRICT
        FocusProtectionRuntime.grantIntentionalAllowance("com.instagram.android", durationMinutes = 5, nowMs = 10_000L)
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(balancedSettings, "com.instagram.android", 12_000L))
        assertTrue(FocusProtectionRuntime.shouldBlockPackage(strictSettings, "com.instagram.android", 12_000L))

        // Break phase never blocks apps
        val breakSettings = strictSettings.copy(activeFocusPhase = FocusSessionPhase.SHORT_BREAK.name)
        assertFalse(FocusProtectionRuntime.shouldBlockPackage(breakSettings, "com.instagram.android", 12_000L))
        FocusProtectionRuntime.clearAllowances()
    }

    @Test
    fun focusScheduleAndAnalytics_computeActiveWindowsStreaksAndMetrics() {
        val rule = FocusScheduleRule(
            id = "morning_deep_work",
            label = "Morning Deep Work",
            daysOfWeek = setOf(DayOfWeek.MONDAY.value, DayOfWeek.TUESDAY.value),
            startMinutes = 9 * 60,
            endMinutes = 11 * 60,
            profileId = "deep_work",
            enabled = true
        )
        val activeAtMon10 = FocusScheduleEngine.activeRuleNow(listOf(rule), LocalDateTime.of(2026, 12, 7, 10, 0))
        assertNotNull(activeAtMon10)
        assertEquals("morning_deep_work", activeAtMon10?.id)

        val inactiveAtMon12 = FocusScheduleEngine.activeRuleNow(listOf(rule), LocalDateTime.of(2026, 12, 7, 12, 0))
        assertEquals(null, inactiveAtMon12)

        val today = LocalDate.of(2026, 12, 11)
        val zoneId = ZoneId.systemDefault()
        val todayStartMs = today.atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()
        val yesterdayStartMs = today.minusDays(1).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()
        val sessions = listOf(
            FocusSessionEntity(
                id = 1,
                dateIso = today.toString(),
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = 1500,
                startedAtMillis = todayStartMs,
                endedAtMillis = todayStartMs + 1_500_000L,
                completed = true,
                label = "Architecture Spec"
            ),
            FocusSessionEntity(
                id = 2,
                dateIso = today.minusDays(1).toString(),
                mode = FocusModeType.COUNTDOWN,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 2700,
                elapsedSeconds = 2700,
                startedAtMillis = yesterdayStartMs,
                endedAtMillis = yesterdayStartMs + 2_700_000L,
                completed = true,
                label = "Algorithm Study"
            )
        )
        val interruptions = listOf(
            FocusInterruptionEvent(
                timestampMillis = todayStartMs + 60_000L,
                packageName = "com.instagram.android",
                appLabel = "Instagram",
                actionTaken = "blocked",
                note = "Shielded"
            )
        )
        val snapshot = FocusAnalyticsEngine.buildSnapshot(sessions, interruptions, today, zoneId)
        assertEquals(25, snapshot.todayMinutes)
        assertEquals(70, snapshot.weekMinutes)
        assertEquals(2, snapshot.focusStreakDays)
        assertEquals(100, snapshot.completionRatePercent)
        assertEquals(45, snapshot.longestSessionMinutes)
        assertEquals(1, snapshot.interruptionCountWeek)

        val suggestions = FocusScheduleEngine.suggestFocusBlocksFromPlanner(
            blocks = listOf(PlannerBlockEntity(id = 1, dateIso = today.toString(), title = "Deep Code", startMinutes = 540, endMinutes = 630)),
            habits = listOf(HabitEntity(id = 1, name = "Reading", startDateIso = today.toString(), startTimeMinutes = 20 * 60, durationMinutes = 30)),
            today = today
        )
        assertEquals(2, suggestions.size)
    }

    @Test
    fun focusNavigationAndPlatformInvariants_preservedAcrossAllSixEditions() {
        val root = resolveRepoRoot()

        // Room DB upgraded to v10 (accountId row scoping) with every migration intact
        assertEquals(10, ExecutingDatabase.CURRENT_VERSION)
        assertEquals(9, DatabaseMigrations.ALL_MIGRATIONS.size)
        // v10 must scope every Room table, or a table would silently escape account isolation.
        assertEquals(36, DatabaseMigrations.ACCOUNT_SCOPED_TABLES.size)

        // All 6 editions wire Focus in their bottom navbars & delegate to unified FocusScreen
        listOf(
            "app/src/main/java/in/evorez/executing/ui/navigation/LiquidGlassNavBar.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/vertex/VertexVisuals.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/neon/NeonVisuals.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaVisuals.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiVisuals.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraVisuals.kt"
        ).forEach { rel ->
            val src = File(root, rel).readText()
            assertTrue("$rel must contain Focus nav item", src.contains("\"Focus\""))
        }

        listOf(
            "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiEditionRoot.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/vertex/VertexScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/neon/NeonEditionRoot.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraScreens.kt"
        ).forEach { rel ->
            val src = File(root, rel).readText()
            assertTrue("$rel must delegate to unified FocusScreen", src.contains("FocusScreen("))
            assertFalse("$rel must not retain duplicated private Focus tab", src.contains("private fun LuminaFocusTab") || src.contains("private fun MochiFocusTab"))
        }

        // Manifest declares Focus components & permissions
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("FocusForegroundService"))
        assertTrue(manifest.contains("FocusShieldActivity"))
        assertTrue(manifest.contains("FocusTileService"))
        // Owner decision 2026-12-24: the Accessibility service is gone for good; only the
        // overlay-based Shield may be requested.
        assertFalse(manifest.contains("Focus" + "AccessibilityGuardService"))
        assertFalse(manifest.contains("BIND_ACCESSIBILITY_SERVICE"))
        assertTrue(manifest.contains("SYSTEM_ALERT_WINDOW"))
        assertTrue(manifest.contains("PACKAGE_USAGE_STATS"))

        // BackupManager clears boot-relative monotonic anchor on restore
        val backupMgr = File(root, "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt").readText()
        assertTrue(backupMgr.contains("activeFocusElapsedRealtimeMs = 0L"))
    }

    @Test
    fun p1b1004b_focusCoordinatorCappingProfilesSchedulesHeatmapAndBackupRegressions() {
        val root = resolveRepoRoot()

        // Part 1 & 2: Countdown/Pomodoro elapsed capping & single authoritative coordinator wiring
        assertEquals(1500, FocusTimerEngine.computeCappedElapsedSeconds(FocusModeType.POMODORO, 1500, 1_950_000L))
        assertEquals(1500, FocusTimerEngine.computeCappedElapsedSeconds(FocusModeType.COUNTDOWN, 1500, 1_620_000L))
        assertEquals(1950, FocusTimerEngine.computeCappedElapsedSeconds(FocusModeType.STOPWATCH, 0, 1_950_000L))

        listOf(
            "app/src/main/java/in/evorez/executing/platform/focus/FocusForegroundService.kt",
            "app/src/main/java/in/evorez/executing/platform/focus/FocusShieldActivity.kt",
            "app/src/main/java/in/evorez/executing/platform/focus/FocusTileService.kt",
            "app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt",
            "app/src/main/java/in/evorez/executing/ui/ExecutingViewModel.kt",
            "app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt"
        ).forEach { rel ->
            val src = File(root, rel).readText()
            assertTrue("$rel must delegate lifecycle to FocusSessionCoordinator", src.contains("FocusSessionCoordinator"))
        }

        // Part 4: Overnight schedule, skip-today, timezone occurrence & overlap priority
        val overnight = FocusScheduleRule(
            id = "sleep_guard",
            label = "Night Wind-Down",
            daysOfWeek = setOf(DayOfWeek.FRIDAY.value),
            startMinutes = 22 * 60,
            endMinutes = 7 * 60,
            profileId = "sleep_wind_down",
            enabled = true
        )
        assertNotNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 11, 23, 15)))
        assertNotNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 12, 6, 30)))
        val skipFriday = setOf(FocusScheduleEngine.skipKey("sleep_guard", LocalDate.of(2026, 12, 11)))
        assertNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 12, 6, 30), skipFriday))
        val nextOccurrence = FocusScheduleEngine.nextScheduledOccurrence(
            rules = listOf(overnight),
            skippedKeys = skipFriday,
            now = ZonedDateTime.of(2026, 12, 11, 20, 0, 0, 0, ZoneId.of("UTC"))
        )
        assertNotNull("Skipped Friday should advance to next week's Friday", nextOccurrence)
        assertEquals(LocalDate.of(2026, 12, 18), nextOccurrence?.second?.toLocalDate())

        // Part 5: 8 distinct built-in profiles + resolveProfile fallback
        val builtIns = FocusProfilesCatalog.BUILT_IN_PROFILES
        assertEquals(8, builtIns.size)
        assertEquals(8, builtIns.map { it.id }.toSet().size)
        assertTrue(builtIns.any { it.id == "gym" })
        assertTrue(builtIns.any { it.id == "creative_work" })
        assertEquals("deep_work", FocusProfilesCatalog.resolveProfile(builtIns, "missing_id").id)

        // Part 6: Phase4Actions task/planner/routine integration without violating task long-press rules
        val p4Src = File(root, "app/src/main/java/in/evorez/executing/ui/components/Phase4ActionController.kt").readText()
        assertTrue(p4Src.contains("launchFocusForTask"))
        assertTrue(p4Src.contains("launchFocusForPlannerBlock"))
        assertTrue(p4Src.contains("launchFocusForRoutine"))

        // Part 7: Focus Calendar Heatmap across 12W / 26W / 1Y
        val today = LocalDate.of(2026, 12, 11)
        val heatmapSessions = listOf(
            FocusSessionEntity(
                id = 10,
                dateIso = today.toString(),
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1800,
                elapsedSeconds = 1800,
                startedAtMillis = 1000L,
                endedAtMillis = 1_801_000L,
                completed = true,
                label = "Focus Heatmap"
            )
        )
        FocusHeatmapRange.entries.forEach { range ->
            val cells = FocusAnalyticsEngine.buildHeatmapCells(heatmapSessions, today, range, DayOfWeek.MONDAY, 60)
            assertEquals(range.weeks * 7, cells.size)
            val todayCell = cells.first { it.dateIso == today.toString() }
            assertEquals(30, todayCell.minutes)
            assertFalse(todayCell.isFuture)
            assertTrue(todayCell.intensity > 0f)
            assertTrue(cells.filter { it.isFuture }.all { it.minutes == 0 && it.intensity == 0f })
        }

        // Part 8: Lumina navbar focusShowInNavbar + ON_RESUME refresh
        val luminaNav = File(root, "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaVisuals.kt").readText()
        assertTrue(luminaNav.contains("showFocusTab"))
        val focusOnboarding = File(root, "app/src/main/java/in/evorez/executing/ui/screens/focus/FocusSheetsAndDialogs.kt").readText()
        assertTrue(focusOnboarding.contains("Lifecycle.Event.ON_RESUME"))

        // Part 9: Backup password edge cases (1-char, numeric, lower/upper-only, spaces, Unicode) + simplified labels
        val sample = """{"meta":{"schemaVersion":2},"habits":[{"name":"Focus"}]}"""
        for (pwd in listOf("a", "007", "lowercaseonly", "UPPERCASEONLY", "pass with spaces", "фокус🔑2026")) {
            val enc = PortableEncryptedBackupEngine.encrypt(sample, pwd)
            val dec = PortableEncryptedBackupEngine.decrypt(enc, pwd.toCharArray())
            assertTrue("Expected decrypt success for password variant", dec.isSuccess)
            assertEquals(sample, dec.getOrThrow().plaintextJson)
            assertTrue(PortableEncryptedBackupEngine.decrypt(enc, "${pwd}!".toCharArray()).isFailure)
        }
        val backupUi = File(root, "app/src/main/java/in/evorez/executing/ui/screens/settings/BackupRestoreScreen.kt").readText()
        assertFalse(backupUi.contains("Export Unencrypted JSON (Legacy)"))
        assertTrue(backupUi.contains("Unencrypted Backup"))

        // Part 10: Removed all 5 new lint triggers
        // P5: ambient soundscapes are permanently eliminated — the audio engine file must be gone
        // and no Focus source may reach for a media player again.
        val audioEngine = File(root, "app/src/main/java/in/evorez/executing/platform/focus/FocusAmbientAudioEngine.kt")
        assertFalse("Ambient audio engine must not exist", audioEngine.exists())
        val focusDir = File(root, "app/src/main/java/in/evorez/executing/platform/focus")
        focusDir.listFiles()?.filter { it.extension == "kt" }?.forEach { file ->
            val text = file.readText()
            assertFalse("${file.name} must not use MediaPlayer", text.contains("android.media.MediaPlayer"))
            assertFalse("${file.name} must not use AudioTrack", text.contains("android.media.AudioTrack"))
        }
        val capsSrc = File(root, "app/src/main/java/in/evorez/executing/platform/focus/FocusCapabilities.kt").readText()
        assertFalse(capsSrc.contains("VERSION_CODES.N"))
        assertTrue(capsSrc.contains("VERSION_CODES.Q"))
        val tileSrc = File(root, "app/src/main/java/in/evorez/executing/platform/focus/FocusTileService.kt").readText()
        assertFalse(tileSrc.contains("VERSION_CODES.N"))
    }
}
