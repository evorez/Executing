package `in`.evorez.executing

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy.RefreshRateCandidate
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy.RefreshRateEnvironment
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy.RefreshRateReason
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase12PerformanceAndCustomizationPolicyTest {

    // --- DisplayRefreshRatePolicy ---

    private val fhdModes = listOf(
        RefreshRateCandidate(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRateHz = 60f),
        RefreshRateCandidate(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRateHz = 90f),
        RefreshRateCandidate(modeId = 3, physicalWidth = 1080, physicalHeight = 2400, refreshRateHz = 120f),
        RefreshRateCandidate(modeId = 4, physicalWidth = 1080, physicalHeight = 2400, refreshRateHz = 144f),
        // Different physical resolution must never override same-res selection
        RefreshRateCandidate(modeId = 5, physicalWidth = 1440, physicalHeight = 3200, refreshRateHz = 165f)
    )

    @Test
    fun selectsHighestSameResolutionRefreshRateWhenPreferredAndHealthy() {
        val decision = DisplayRefreshRatePolicy.evaluate(
            currentWidth = 1080,
            currentHeight = 2400,
            supportedModes = fhdModes,
            environment = RefreshRateEnvironment(
                highRefreshRatePreferred = true,
                liteMode = false,
                reducedMotion = false,
                isPowerSaveMode = false,
                thermalStatus = 0
            )
        )
        assertTrue(decision.allowHighRefresh)
        assertEquals(RefreshRateReason.HIGHEST_SAME_RES, decision.reason)
        assertEquals(4, decision.selectedMode?.modeId)
        assertEquals(144f, decision.selectedMode?.refreshRateHz ?: 0f, 0.01f)
    }

    @Test
    fun stepsDownToStandardRateUnderPowerSaveThermalOrPreferences() {
        val cases = listOf(
            RefreshRateEnvironment(isPowerSaveMode = true) to RefreshRateReason.POWER_SAVE_MODE,
            RefreshRateEnvironment(thermalStatus = DisplayRefreshRatePolicy.THERMAL_STATUS_MODERATE) to RefreshRateReason.THERMAL_THROTTLED,
            RefreshRateEnvironment(highRefreshRatePreferred = false) to RefreshRateReason.USER_DISABLED,
            RefreshRateEnvironment(liteMode = true) to RefreshRateReason.LITE_MODE,
            RefreshRateEnvironment(reducedMotion = true) to RefreshRateReason.REDUCED_MOTION
        )
        for ((env, expectedReason) in cases) {
            val decision = DisplayRefreshRatePolicy.evaluate(
                currentWidth = 1080,
                currentHeight = 2400,
                supportedModes = fhdModes,
                environment = env
            )
            assertFalse("Expected high refresh disabled for $expectedReason", decision.allowHighRefresh)
            assertEquals(expectedReason, decision.reason)
            assertEquals(1, decision.selectedMode?.modeId)
            assertEquals(60f, decision.selectedMode?.refreshRateHz ?: 0f, 0.01f)
        }
    }

    @Test
    fun handlesEmptyOrSingleModeDisplaysSafely() {
        val empty = DisplayRefreshRatePolicy.evaluate(
            currentWidth = 1080,
            currentHeight = 2400,
            supportedModes = emptyList(),
            environment = RefreshRateEnvironment()
        )
        assertFalse(empty.allowHighRefresh)
        assertNull(empty.selectedMode)
        assertEquals(RefreshRateReason.NO_CANDIDATES, empty.reason)

        val single = DisplayRefreshRatePolicy.evaluate(
            currentWidth = 1080,
            currentHeight = 2400,
            supportedModes = listOf(RefreshRateCandidate(1, 1080, 2400, 60f)),
            environment = RefreshRateEnvironment()
        )
        assertTrue(single.allowHighRefresh)
        assertEquals(1, single.selectedMode?.modeId)
    }

    // --- WidgetCustomizationPolicy & EntitlementEngine ---

    @Test
    fun masterWidgetCustomizationIsDisabledByDefaultAndHighRefreshRateDefaultsEnabled() {
        val defaultSettings = AppSettings()
        assertFalse(defaultSettings.widgetCustomizationEnabled)
        assertTrue(defaultSettings.highRefreshRatePreferred)
        assertFalse(WidgetCustomizationPolicy.isCustomizationEnabled(defaultSettings))
        assertFalse(WidgetCustomizationPolicy.canEnterEditMode(defaultSettings))
        assertFalse(
            WidgetCustomizationPolicy.shouldShowEmptySlotTarget(
                settings = defaultSettings,
                showHeaderWhenEmpty = true
            )
        )
    }

    @Test
    fun masterWidgetCustomizationIgnoresLegacyLayoutLockAndRespectsFutureEntitlementHook() {
        // P2: advanced widget customization is Premium. The live manager state is Free, so it is
        // locked by default; an entitled state enables it.
        val premiumState = EntitlementState(
            effectiveTier = AccessTier.FULL_PREMIUM,
            enforceWidgetCustomizationLock = true,
            canCustomizeWidgets = true
        )
        val enabled = AppSettings(widgetCustomizationEnabled = true, widgetLayoutLocked = false)
        // P14: this build publishes a Pro baseline, so the Free lock is asserted with an explicit
        // Free state instead of whatever the live manager happens to hold.
        val freeLockedExplicitState = EntitlementState(
            effectiveTier = AccessTier.FREE,
            enforceWidgetCustomizationLock = true,
            canCustomizeWidgets = false
        )
        assertFalse(WidgetCustomizationPolicy.isCustomizationEnabled(enabled, freeLockedExplicitState))
        assertTrue(WidgetCustomizationPolicy.isCustomizationEnabled(enabled, premiumState))
        assertTrue(WidgetCustomizationPolicy.canEnterEditMode(enabled, premiumState))
        assertTrue(WidgetCustomizationPolicy.shouldShowEmptySlotTarget(enabled, true, premiumState))

        // Legacy widgetLayoutLocked preserved for safe migration, never blocks editing when master toggle is ON
        val migratedWithLegacyLock = enabled.copy(widgetLayoutLocked = true)
        assertTrue(WidgetCustomizationPolicy.isCustomizationEnabled(migratedWithLegacyLock, premiumState))
        assertTrue(WidgetCustomizationPolicy.canEnterEditMode(migratedWithLegacyLock, premiumState))

        val revokedEntitlement = EntitlementState(canCustomizeWidgets = false)
        assertFalse(WidgetCustomizationPolicy.isCustomizationEnabled(enabled, revokedEntitlement))
        assertFalse(WidgetCustomizationPolicy.canEnterEditMode(enabled, revokedEntitlement))
        assertFalse(
            WidgetCustomizationPolicy.shouldShowEmptySlotTarget(
                settings = enabled,
                showHeaderWhenEmpty = true,
                entitlementState = revokedEntitlement
            )
        )

        // Currently free for all users when lock flag is false
        val freeCurrentState = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            featureConfig = EntitlementFeatureConfig(enforceWidgetCustomizationLock = false),
            nowMillis = 1_000_000L
        )
        assertTrue(freeCurrentState.canCustomizeWidgets)

        // Future paywall hook: FREE tier is blocked when enforceWidgetCustomizationLock = true
        val freeLockedState = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            featureConfig = EntitlementFeatureConfig(enforceWidgetCustomizationLock = true),
            nowMillis = 1_000_000L
        )
        assertFalse(freeLockedState.canCustomizeWidgets)
        assertFalse(WidgetCustomizationPolicy.isCustomizationEnabled(enabled, freeLockedState))

        // Authorized Premium tier retains widget customization even when lock flag is enabled
        val testAuthority = object : EntitlementAuthority {
            override val isTrustedAuthorityAvailable = true
            override fun authorizeBillingGrant(grant: EntitlementGrant, nowMillis: Long) = grant
            override fun authorizeTemporaryRewardGrant(record: RewardRecordEntity, nowMillis: Long): EntitlementGrant? = null
        }
        val premiumUnlockedState = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            billingSnapshot = PlayBillingEntitlementSnapshot(
                isBillingAuthoritative = true,
                activeBillingGrants = listOf(
                    EntitlementGrant(
                        grantId = "sub_1",
                        sourceType = EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION,
                        tier = AccessTier.FULL_PREMIUM,
                        startsAtMillis = 0L,
                        expiresAtMillis = 2_000_000L
                    )
                )
            ),
            featureConfig = EntitlementFeatureConfig(enforceWidgetCustomizationLock = true),
            authority = testAuthority,
            nowMillis = 1_000_000L
        )
        assertTrue(premiumUnlockedState.canCustomizeWidgets)
        assertTrue(WidgetCustomizationPolicy.isCustomizationEnabled(enabled, premiumUnlockedState))
    }

    // --- PlatformRefreshPolicy ---

    @Test
    fun settingsClassificationSkipsUnrelatedChangesAndTargetsOnlyRelevantDomains() {
        val base = AppSettings()

        // Pure UI/motion/haptic toggles must not trigger widget or alarm churn
        val visualOnly = base.copy(
            hapticIntensity = HapticIntensity.STANDARD,
            reducedMotion = true,
            highRefreshRatePreferred = false
        )
        assertTrue(PlatformRefreshPolicy.classifySettingsChange(base, visualOnly).isEmpty)

        // Quiet hours change triggers reminder reschedule without widget churn
        val quietChanged = base.copy(quietHoursEnabled = true)
        val quietReq = PlatformRefreshPolicy.classifySettingsChange(base, quietChanged)
        assertTrue(quietReq.rescheduleReminders)
        assertTrue(quietReq.forceFullReminderReschedule)
        assertTrue(quietReq.widgetDomains.isEmpty())

        // Focus running state change refreshes only FOCUS domain
        val focusChanged = base.copy(activeFocusRunning = true)
        val focusReq = PlatformRefreshPolicy.classifySettingsChange(base, focusChanged)
        assertEquals(setOf(WidgetRefreshDomain.FOCUS), focusReq.widgetDomains)
        assertFalse(focusReq.rescheduleReminders)

        // Edition change refreshes APPEARANCE widgets without alarm churn
        val editionChanged = base.copy(appEdition = AppEdition.MOCHI)
        val editionReq = PlatformRefreshPolicy.classifySettingsChange(base, editionChanged)
        assertEquals(setOf(WidgetRefreshDomain.APPEARANCE), editionReq.widgetDomains)
        assertFalse(editionReq.rescheduleReminders)
    }

    @Test
    fun targetProvidersSkipsUninstalledAndUnrelatedWidgets() {
        val installed = mapOf(
            PlatformRefreshPolicy.PROVIDER_HABIT_CHECKLIST to emptySet<UniversalWidgetKind>(),
            PlatformRefreshPolicy.PROVIDER_QUICK_FOCUS to emptySet<UniversalWidgetKind>(),
            "in.evorez.executing.widget.MochiGalleryWidgetReceiver" to setOf(
                UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
                UniversalWidgetKind.MOCHI_QUICK_FOCUS
            ),
            "in.evorez.executing.widget.AuraGalleryWidgetReceiver" to setOf(
                UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE
            )
        )

        val focusTargets = PlatformRefreshPolicy.targetProvidersForDomains(
            domains = setOf(WidgetRefreshDomain.FOCUS),
            installedWidgetKindsByProvider = installed
        )
        assertEquals(
            setOf(
                PlatformRefreshPolicy.PROVIDER_QUICK_FOCUS,
                "in.evorez.executing.widget.MochiGalleryWidgetReceiver"
            ),
            focusTargets
        )

        val trackerTargets = PlatformRefreshPolicy.targetProvidersForDomains(
            domains = setOf(WidgetRefreshDomain.TRACKERS),
            installedWidgetKindsByProvider = installed
        )
        assertEquals(
            setOf("in.evorez.executing.widget.MochiGalleryWidgetReceiver"),
            trackerTargets
        )
    }

    @Test
    fun mergeAndAlarmDiffCoalesceCleanly() {
        val r1 = PlatformRefreshRequest(
            widgetDomains = setOf(WidgetRefreshDomain.HABITS),
            reminderHabitIds = setOf(1L)
        )
        val r2 = PlatformRefreshRequest(
            widgetDomains = setOf(WidgetRefreshDomain.TRACKERS),
            reminderHabitIds = setOf(2L)
        )
        val merged = r1.merge(r2)
        assertEquals(setOf(WidgetRefreshDomain.HABITS, WidgetRefreshDomain.TRACKERS), merged.widgetDomains)
        assertEquals(setOf(1L, 2L), merged.reminderHabitIds)
        assertFalse(merged.rescheduleReminders)

        val prev = mapOf(1001 to "sigA", 1002 to "sigB")
        val same = PlatformRefreshPolicy.diffAlarmSignatures(prev, prev, force = false)
        assertTrue(same.codesToCancel.isEmpty())
        assertTrue(same.codesToSchedule.isEmpty())

        val next = mapOf(1001 to "sigA", 1002 to "sigB_updated", 1003 to "sigC")
        val diff = PlatformRefreshPolicy.diffAlarmSignatures(prev, next, force = false)
        assertTrue(diff.codesToCancel.isEmpty())
        assertEquals(setOf(1002, 1003), diff.codesToSchedule)

        val removed = mapOf(1001 to "sigA")
        val removeDiff = PlatformRefreshPolicy.diffAlarmSignatures(prev, removed, force = false)
        assertEquals(setOf(1002), removeDiff.codesToCancel)
        assertTrue(removeDiff.codesToSchedule.isEmpty())

        val forced = PlatformRefreshPolicy.diffAlarmSignatures(prev, next, force = true)
        assertEquals(setOf(1001, 1002, 1003), forced.codesToCancel)
        assertEquals(setOf(1001, 1002, 1003), forced.codesToSchedule)
    }
}
