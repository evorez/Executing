package `in`.evorez.executing

import `in`.evorez.executing.data.backup.BackupSecurityErrorCode
import `in`.evorez.executing.data.backup.BackupSecurityException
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
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class P1b1004FocusAndBackupTest {

    private fun resolveRepoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun encryptedBackup_acceptsAnyNonEmptyPassword_whileAdvisorRemainsInformational() {
        val payload = """{"meta":{"schemaVersion":2},"habits":[]}""".toByteArray(Charsets.UTF_8)

        // Short 1-char, 3-char, and 5-char passwords all encrypt and decrypt cleanly
        for (pwd in listOf("x", "123", "12345", "StrongPassphrase!2026")) {
            val encrypted = PortableEncryptedBackupEngine.encrypt(payload, pwd)
            val decrypted = PortableEncryptedBackupEngine.decrypt(encrypted, pwd)
            assertEquals(String(payload, Charsets.UTF_8), String(decrypted, Charsets.UTF_8))

            try {
                PortableEncryptedBackupEngine.decrypt(encrypted, pwd + "_wrong")
                fail("Expected WRONG_PASSWORD for $pwd")
            } catch (ex: BackupSecurityException) {
                assertEquals(BackupSecurityErrorCode.WRONG_PASSWORD, ex.code)
            }
        }

        // Empty / blank password is still rejected
        for (emptyPwd in listOf("", "   ")) {
            try {
                PortableEncryptedBackupEngine.encrypt(payload, emptyPwd)
                fail("Expected INVALID_PASSWORD for blank input")
            } catch (ex: BackupSecurityException) {
                assertEquals(BackupSecurityErrorCode.INVALID_PASSWORD, ex.code)
            }
        }

        // Strength advisor remains purely informational
        val weak = PasswordStrengthAdvisor.evaluate("12345")
        assertFalse(weak.meetsMinimum)
        assertEquals(PasswordStrengthTier.WEAK, weak.tier)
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
            ambientSound = FocusAmbientSound.RAIN,
            ambientVolume = 0.7f,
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
        assertEquals(8, FocusAmbientSound.entries.size)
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

        // Room DB stays at v4 with all migrations intact
        assertEquals(4, ExecutingDatabase.CURRENT_VERSION)
        assertEquals(3, DatabaseMigrations.ALL_MIGRATIONS.size)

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
            "app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/vertex/VertexScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/neon/NeonScreens.kt",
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
        assertTrue(manifest.contains("FocusAccessibilityGuardService"))
        assertTrue(manifest.contains("PACKAGE_USAGE_STATS"))

        // BackupManager clears boot-relative monotonic anchor on restore
        val backupMgr = File(root, "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt").readText()
        assertTrue(backupMgr.contains("activeFocusElapsedRealtimeMs = 0L"))
    }
}
