package `in`.evorez.executing.ui.components.widgets

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.entitlement.EntitlementManager

/**
 * Single centralized policy governing in-app widget customization across all 6 editions
 * (Classic, Vertex, Neon, Lumina, Mochi, Aura).
 *
 * Advanced widget customization is Premium: the entitlement side always comes from
 * [EntitlementManager] (the single source of truth), never from a caller-supplied guess.
 * A Free account keeps fully working, read-only widgets in their default layout — the only
 * thing that changes is that edit mode is unavailable and the UI offers the Premium upsell.
 */
object WidgetCustomizationPolicy {

    fun isCustomizationEnabled(
        settings: AppSettings,
        entitlementState: EntitlementState = EntitlementManager.currentState
    ): Boolean {
        return settings.widgetCustomizationEnabled && entitlementState.canCustomizeWidgets
    }

    fun canEnterEditMode(
        settings: AppSettings,
        entitlementState: EntitlementState = EntitlementManager.currentState
    ): Boolean {
        // Legacy widgetLayoutLocked is preserved in AppSettings for safe migration,
        // but ON enables full customization without requiring a separate unlock toggle.
        return isCustomizationEnabled(settings, entitlementState)
    }

    fun shouldShowEmptySlotTarget(
        settings: AppSettings,
        showHeaderWhenEmpty: Boolean,
        entitlementState: EntitlementState = EntitlementManager.currentState
    ): Boolean {
        return showHeaderWhenEmpty && isCustomizationEnabled(settings, entitlementState)
    }
}
