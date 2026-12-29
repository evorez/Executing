package `in`.evorez.executing.domain.entitlement

import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.AppEdition

/**
 * P2 · the Free/Premium matrix, frozen in one place.
 *
 * The roadmap item was "audit every Free/Premium gate — no matrix frozen, so no gate can be called
 * correct". Rather than copy the rules into a table (which would then drift from the code), this
 * asks the live [EntitlementState] for every gate and reports the answer together with *why*, and
 * with whether the boundary is actually enforced today.
 *
 * Two distinctions matter and are easy to lose in prose:
 *
 *  - **allowed** — may this user use the capability right now?
 *  - **enforced** — is the boundary switched on? A capability can be denied only when its boundary
 *    is enforced; `enforceTaskLimits = false` means the 6-task cap is documentation, not a wall.
 *
 * `NOT_ENFORCED` is therefore not a bug report: it is the record of a deliberate owner decision
 * (see `EntitlementFeatureConfig.PRODUCTION_ENFORCED`), and it must never be presented to a user as
 * a limit they hit.
 */
object PremiumGateMatrix {

    enum class Gate(val id: String) {
        SPECIAL_EDITIONS("gate.special_editions"),
        WIDGET_CUSTOMIZATION("gate.widget_customization"),
        TASK_LIMIT("gate.task_limit"),
        AD_FREE("gate.ad_free")
    }

    /** What a single gate answers for one user right now. */
    data class Verdict(
        val gate: Gate,
        /** The capability is available to this account. */
        val allowed: Boolean,
        /** The boundary is switched on in this build. When false, [allowed] is permissive by design. */
        val enforced: Boolean,
        /** Human-readable reason, suitable for an audit log — never shown as marketing copy. */
        val reason: String
    ) {
        /** A gate that actually withholds something from this user. */
        val deniesAccess: Boolean get() = enforced && !allowed
    }

    fun editionVerdict(state: EntitlementState, edition: AppEdition): Verdict {
        val allowed = state.isEditionAccessible(edition)
        val enforced = state.enforceThemeLocks && edition != AppEdition.CLASSIC
        val reason = when {
            edition == AppEdition.CLASSIC -> "Classic is the always-available edition"
            !state.enforceThemeLocks -> "theme locks are off in this build"
            allowed && state.effectiveTier == `in`.evorez.executing.domain.model.AccessTier.FULL_PREMIUM ->
                "full premium entitlement"
            allowed && edition in state.temporaryUnlockedEditions ->
                "active temporary edition pass"
            allowed -> "edition slot ${state.unlockedSpecialEditionsLimit} covers this edition"
            else -> "edition requires a premium entitlement or an active pass"
        }
        return Verdict(Gate.SPECIAL_EDITIONS, allowed, enforced, reason)
    }

    fun widgetCustomizationVerdict(state: EntitlementState): Verdict {
        val allowed = state.canCustomizeWidgets
        val enforced = state.enforceWidgetCustomizationLock
        val reason = when {
            !enforced -> "widget customization lock is off in this build"
            allowed -> "premium entitlement or an active reward covers widget customization"
            else -> "advanced widget customization is a Premium capability"
        }
        return Verdict(Gate.WIDGET_CUSTOMIZATION, allowed, enforced, reason)
    }

    fun taskLimitVerdict(state: EntitlementState): Verdict {
        val enforced = state.enforceTaskLimits
        val allowed = state.maxActiveTasks == null
        val reason = when {
            !enforced -> "the free task cap is a Phase-03 default, not enforced (owner decision)"
            allowed -> "no active-task cap applies"
            else -> "free accounts are capped at ${state.maxActiveTasks} active tasks"
        }
        return Verdict(Gate.TASK_LIMIT, allowed, enforced, reason)
    }

    fun adFreeVerdict(state: EntitlementState): Verdict {
        // No ad SDK ships in the tree, so "ads enabled" cannot withhold anything yet. The flag is
        // reported as unenforced until a real ad surface exists.
        val allowed = !state.adsEnabled
        return Verdict(Gate.AD_FREE, allowed, enforced = false, reason = "no ad surface ships in this build")
    }

    /** The whole matrix for one account, in a stable order, for logs and audit tables. */
    fun snapshot(state: EntitlementState): List<Verdict> = buildList {
        AppEdition.entries.forEach { edition -> add(editionVerdict(state, edition)) }
        add(widgetCustomizationVerdict(state))
        add(taskLimitVerdict(state))
        add(adFreeVerdict(state))
    }

    /** Gates that withhold something from this account right now. */
    fun denials(state: EntitlementState): List<Verdict> = snapshot(state).filter { it.deniesAccess }
}
