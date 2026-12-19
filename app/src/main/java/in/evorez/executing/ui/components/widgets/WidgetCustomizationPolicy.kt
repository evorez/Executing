package `in`.evorez.executing.ui.components.widgets

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState

/**
 * Single centralized policy governing in-app widget customization across all 6 editions
 * (Classic, Vertex, Neon, Lumina, Mochi, Aura).
 *
 * Currently FREE for all users, with [EntitlementState.canCustomizeWidgets] serving as the
 * centralized future entitlement hook.
 */
object WidgetCustomizationPolicy {

    fun isCustomizationEnabled(
        settings: AppSettings,
        entitlementState: EntitlementState = EntitlementState()
    ): Boolean {
        return settings.widgetCustomizationEnabled && entitlementState.canCustomizeWidgets
    }

    fun canEnterEditMode(
        settings: AppSettings,
        entitlementState: EntitlementState = EntitlementState()
    ): Boolean {
        // Legacy widgetLayoutLocked is preserved in AppSettings for safe migration,
        // but ON enables full customization without requiring a separate unlock toggle.
        return isCustomizationEnabled(settings, entitlementState)
    }

    fun shouldShowEmptySlotTarget(
        settings: AppSettings,
        showHeaderWhenEmpty: Boolean,
        entitlementState: EntitlementState = EntitlementState()
    ): Boolean {
        return showHeaderWhenEmpty && isCustomizationEnabled(settings, entitlementState)
    }
}
