package `in`.evorez.executing.platform.display

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import `in`.evorez.executing.domain.model.AppEdition

enum class LauncherIconVariant(
    val key: String,
    val label: String,
    val aliasClassName: String?, // null for MATCH_EDITION (resolved dynamically)
    val bgHex: Long,
    val fgHex: Long
) {
    ORIGINAL("ORIGINAL", "Original", "in.evorez.executing.LauncherAliasOriginal", 0xFF0A0A0C, 0xFFFFFFFF),
    AMOLED("AMOLED", "AMOLED", "in.evorez.executing.LauncherAliasAmoled", 0xFF000000, 0xFFFFFFFF),
    PORCELAIN("PORCELAIN", "Porcelain", "in.evorez.executing.LauncherAliasPorcelain", 0xFFF7F7FA, 0xFF111318),
    CRIMSON("CRIMSON", "Crimson", "in.evorez.executing.LauncherAliasCrimson", 0xFF1A070B, 0xFFFF2E3B),
    EMERALD("EMERALD", "Emerald", "in.evorez.executing.LauncherAliasEmerald", 0xFF071409, 0xFF22C55E),
    SAPPHIRE("SAPPHIRE", "Sapphire", "in.evorez.executing.LauncherAliasSapphire", 0xFF071126, 0xFF38BDF8),
    AMETHYST("AMETHYST", "Amethyst", "in.evorez.executing.LauncherAliasAmethyst", 0xFF140B29, 0xFFA855F7),
    GOLD("GOLD", "Gold", "in.evorez.executing.LauncherAliasGold", 0xFF161105, 0xFFFACC15),
    MONOCHROME("MONOCHROME", "Monochrome", "in.evorez.executing.LauncherAliasMonochrome", 0xFF18181B, 0xFFE4E4E7),
    MATCH_EDITION("MATCH_EDITION", "Match Edition", null, 0xFF0A0A0C, 0xFFFFFFFF);

    companion object {
        fun fromKey(raw: String?): LauncherIconVariant =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: ORIGINAL

        fun concreteAliases(): List<LauncherIconVariant> =
            entries.filter { it.aliasClassName != null }
    }
}

/**
 * Safe activity-alias launcher icon manager:
 * - Always enables the target alias BEFORE disabling others so the launcher never loses all entry points.
 * - Reconciles invalid/all-disabled/multi-enabled alias states on startup.
 * - Preserves shortcuts, widgets, Quick Settings tiles, and deep links targeting MainActivity.
 */
object LauncherIconManager {

    fun resolveEffectiveVariant(selectedKey: String, edition: AppEdition): LauncherIconVariant {
        val selected = LauncherIconVariant.fromKey(selectedKey)
        if (selected != LauncherIconVariant.MATCH_EDITION) return selected
        return when (edition) {
            AppEdition.CLASSIC -> LauncherIconVariant.ORIGINAL
            AppEdition.VERTEX -> LauncherIconVariant.EMERALD
            AppEdition.NEON -> LauncherIconVariant.SAPPHIRE
            AppEdition.LUMINA -> LauncherIconVariant.AMETHYST
            AppEdition.MOCHI -> LauncherIconVariant.PORCELAIN
            AppEdition.AURA -> LauncherIconVariant.AMETHYST
        }
    }

    fun applyIconVariant(context: Context, selectedKey: String, edition: AppEdition): Boolean {
        val target = resolveEffectiveVariant(selectedKey, edition)
        val targetAlias = target.aliasClassName ?: LauncherIconVariant.ORIGINAL.aliasClassName!!
        val pm = context.packageManager
        val pkg = context.packageName

        return runCatching {
            val targetComponent = ComponentName(pkg, targetAlias)
            // Step 1: Enable target FIRST so there is never a zero-launcher-icon state
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            // Step 2: Verify target is enabled before disabling others
            val targetState = pm.getComponentEnabledSetting(targetComponent)
            if (targetState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                return@runCatching false
            }
            // Step 3: Disable all non-target aliases
            LauncherIconVariant.concreteAliases().forEach { variant ->
                val cls = variant.aliasClassName ?: return@forEach
                if (cls != targetAlias) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, cls),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        }.getOrDefault(false)
    }

    fun reconcileOnStartup(context: Context, selectedKey: String, edition: AppEdition) {
        val pm = context.packageManager
        val pkg = context.packageName
        val desired = resolveEffectiveVariant(selectedKey, edition)
        val desiredAlias = desired.aliasClassName ?: LauncherIconVariant.ORIGINAL.aliasClassName!!

        val enabledAliases = LauncherIconVariant.concreteAliases().filter { variant ->
            val cls = variant.aliasClassName ?: return@filter false
            val state = runCatching { pm.getComponentEnabledSetting(ComponentName(pkg, cls)) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && variant == LauncherIconVariant.ORIGINAL)
        }

        if (enabledAliases.size != 1 || enabledAliases.first().aliasClassName != desiredAlias) {
            applyIconVariant(context, selectedKey, edition)
        }
    }
}
