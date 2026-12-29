package `in`.evorez.executing.widget

import `in`.evorez.executing.core.BackgroundWork

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class LauncherWidgetBinding(
    val kind: UniversalWidgetKind,
    val themeKey: String
)

data class InstalledLauncherWidgetInfo(
    val appWidgetId: Int,
    val providerClassName: String,
    val providerLabel: String,
    val config: LauncherWidgetConfig,
    val isExplicitlyConfigured: Boolean
)

enum class PinWidgetStatus {
    REQUESTED,
    UNSUPPORTED
}

object LauncherWidgetBindingStore {
    private const val PREFS_NAME = "executing_launcher_widget_bindings"
    private const val KEY_KIND_PREFIX = "kind_"
    private const val KEY_THEME_PREFIX = "theme_"
    private const val KEY_CONFIG_PREFIX = "config_"
    private const val KEY_FAVORITE_KINDS = "favorite_kinds"
    private const val KEY_PENDING_KIND = "pending_pin_kind"
    private const val KEY_PENDING_THEME = "pending_pin_theme"
    private const val KEY_PENDING_CONFIG = "pending_pin_config"
    private const val KEY_PENDING_AT = "pending_pin_at"

    const val THEME_ORIGIN = "ORIGIN"
    const val THEME_FOLLOW_APP = "FOLLOW_APP"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getBinding(context: Context, appWidgetId: Int): LauncherWidgetBinding? {
        val cfg = getConfig(context, appWidgetId)
        if (cfg != null) {
            return LauncherWidgetBinding(kind = cfg.kind, themeKey = cfg.themeKey)
        }
        return null
    }

    fun getConfig(context: Context, appWidgetId: Int): LauncherWidgetConfig? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawConfig = prefs.getString("$KEY_CONFIG_PREFIX$appWidgetId", null)
        if (!rawConfig.isNullOrBlank()) {
            val decoded = runCatching { json.decodeFromString<LauncherWidgetConfig>(rawConfig) }.getOrNull()
            if (decoded != null) {
                return decoded.normalized()
            }
        }
        // Backward-compatible migration from legacy kind_ / theme_ keys
        val kindRaw = prefs.getString("$KEY_KIND_PREFIX$appWidgetId", null) ?: return null
        val kind = UniversalWidgetKind.entries.firstOrNull { it.name == kindRaw } ?: return null
        val themeKey = prefs.getString("$KEY_THEME_PREFIX$appWidgetId", THEME_ORIGIN) ?: THEME_ORIGIN
        val migrated = LauncherWidgetConfig.defaultFor(kind = kind, themeKey = themeKey).normalized()
        runCatching {
            prefs.edit()
                .putString("$KEY_CONFIG_PREFIX$appWidgetId", json.encodeToString(migrated))
                .apply()
        }
        return migrated
    }

    fun saveBinding(
        context: Context,
        appWidgetId: Int,
        kind: UniversalWidgetKind,
        themeKey: String
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val existing = getConfig(context, appWidgetId)
        val updated = if (existing != null && existing.kind == kind) {
            existing.copy(themeKey = themeKey)
        } else {
            LauncherWidgetConfig.defaultFor(kind = kind, themeKey = themeKey)
        }
        saveConfig(context, appWidgetId, updated)
    }

    fun saveConfig(
        context: Context,
        appWidgetId: Int,
        config: LauncherWidgetConfig
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val normalized = config.normalized()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_KIND_PREFIX$appWidgetId", normalized.kind.name)
            .putString("$KEY_THEME_PREFIX$appWidgetId", normalized.themeKey)
            .putString("$KEY_CONFIG_PREFIX$appWidgetId", json.encodeToString(normalized))
            .apply()
    }

    fun removeBindings(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { id ->
            editor.remove("$KEY_KIND_PREFIX$id")
            editor.remove("$KEY_THEME_PREFIX$id")
            editor.remove("$KEY_CONFIG_PREFIX$id")
        }
        editor.apply()
    }

    fun recordPendingPin(context: Context, kind: UniversalWidgetKind, themeKey: String) {
        recordPendingConfigPin(
            context = context,
            config = LauncherWidgetConfig.defaultFor(kind = kind, themeKey = themeKey)
        )
    }

    fun recordPendingConfigPin(context: Context, config: LauncherWidgetConfig) {
        val normalized = config.normalized()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_KIND, normalized.kind.name)
            .putString(KEY_PENDING_THEME, normalized.themeKey)
            .putString(KEY_PENDING_CONFIG, json.encodeToString(normalized))
            .putLong(KEY_PENDING_AT, System.currentTimeMillis())
            .apply()
    }

    fun consumePendingPinIfRecent(
        context: Context,
        appWidgetId: Int,
        maxAgeMillis: Long = 30_000L
    ): LauncherWidgetBinding? {
        val cfg = consumePendingConfigPinIfRecent(context, appWidgetId, maxAgeMillis) ?: return null
        return LauncherWidgetBinding(kind = cfg.kind, themeKey = cfg.themeKey)
    }

    fun consumePendingConfigPinIfRecent(
        context: Context,
        appWidgetId: Int,
        maxAgeMillis: Long = 30_000L
    ): LauncherWidgetConfig? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pinnedAt = prefs.getLong(KEY_PENDING_AT, 0L)
        if (pinnedAt <= 0L || System.currentTimeMillis() - pinnedAt > maxAgeMillis) return null
        val rawCfg = prefs.getString(KEY_PENDING_CONFIG, null)
        val decoded = rawCfg?.let {
            runCatching { json.decodeFromString<LauncherWidgetConfig>(it) }.getOrNull()
        } ?: run {
            val kindRaw = prefs.getString(KEY_PENDING_KIND, null) ?: return null
            val kind = UniversalWidgetKind.entries.firstOrNull { it.name == kindRaw } ?: return null
            val themeKey = prefs.getString(KEY_PENDING_THEME, THEME_ORIGIN) ?: THEME_ORIGIN
            LauncherWidgetConfig.defaultFor(kind = kind, themeKey = themeKey)
        }
        prefs.edit()
            .remove(KEY_PENDING_KIND)
            .remove(KEY_PENDING_THEME)
            .remove(KEY_PENDING_CONFIG)
            .remove(KEY_PENDING_AT)
            .apply()
        saveConfig(context, appWidgetId, decoded)
        return decoded.normalized()
    }

    fun getFavoriteKinds(context: Context): Set<UniversalWidgetKind> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getStringSet(KEY_FAVORITE_KINDS, emptySet()).orEmpty()
        return raw.mapNotNull { name -> UniversalWidgetKind.entries.firstOrNull { it.name == name } }.toSet()
    }

    fun toggleFavoriteKind(context: Context, kind: UniversalWidgetKind): Set<UniversalWidgetKind> {
        val current = getFavoriteKinds(context).toMutableSet()
        if (!current.add(kind)) {
            current.remove(kind)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAVORITE_KINDS, current.map { it.name }.toSet())
            .apply()
        return current
    }

    fun clearSensitiveSelections(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(KEY_CONFIG_PREFIX) && value is String) {
                val cfg = runCatching { json.decodeFromString<LauncherWidgetConfig>(value) }.getOrNull()
                if (cfg != null && (cfg.selectedGoalId != null || cfg.selectedTrackerKey != null)) {
                    editor.putString(
                        key,
                        json.encodeToString(
                            cfg.copy(selectedGoalId = null, selectedTrackerKey = null).normalized()
                        )
                    )
                }
            }
        }
        editor.remove(KEY_PENDING_KIND)
            .remove(KEY_PENDING_THEME)
            .remove(KEY_PENDING_CONFIG)
            .remove(KEY_PENDING_AT)
            .remove(KEY_FAVORITE_KINDS)
            .apply()
    }

    fun resolveEditionForBinding(
        themeKey: String?,
        kind: UniversalWidgetKind,
        settings: AppSettings
    ): AppEdition = when (themeKey?.uppercase()) {
        THEME_ORIGIN -> kind.origin.edition
        "CLASSIC" -> AppEdition.CLASSIC
        "VERTEX" -> AppEdition.VERTEX
        "NEON" -> AppEdition.NEON
        "LUMINA" -> AppEdition.LUMINA
        "MOCHI" -> AppEdition.MOCHI
        "AURA" -> AppEdition.AURA
        THEME_FOLLOW_APP -> when (settings.launcherWidgetTheme.uppercase()) {
            "CLASSIC" -> AppEdition.CLASSIC
            "VERTEX" -> AppEdition.VERTEX
            "NEON" -> AppEdition.NEON
            "LUMINA" -> AppEdition.LUMINA
            "MOCHI" -> AppEdition.MOCHI
            "AURA" -> AppEdition.AURA
            else -> settings.appEdition
        }
        else -> kind.origin.edition
    }

    fun defaultBindingForProviderClass(providerClassName: String?): LauncherWidgetBinding? =
        when (providerClassName) {
            AuraGalleryWidgetReceiver::class.java.name ->
                LauncherWidgetBinding(UniversalWidgetKind.AURA_EXECUTION_SCORE, THEME_ORIGIN)
            MochiGalleryWidgetReceiver::class.java.name ->
                LauncherWidgetBinding(UniversalWidgetKind.MOCHI_CONSISTENCY_RING, THEME_ORIGIN)
            VertexGalleryWidgetReceiver::class.java.name ->
                LauncherWidgetBinding(UniversalWidgetKind.VERTEX_EXECUTION_SCORE, THEME_ORIGIN)
            NeonGalleryWidgetReceiver::class.java.name ->
                LauncherWidgetBinding(UniversalWidgetKind.NEON_PROGRESS_BENTO, THEME_ORIGIN)
            LuminaGalleryWidgetReceiver::class.java.name ->
                LauncherWidgetBinding(UniversalWidgetKind.LUMINA_SUNRISE_RING, THEME_ORIGIN)
            ClassicGalleryWidgetReceiver::class.java.name ->
                LauncherWidgetBinding(UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY, THEME_ORIGIN)
            else -> null
        }

    fun defaultConfigForProviderClass(providerClassName: String?): LauncherWidgetConfig? =
        when (providerClassName) {
            HabitChecklistWidgetReceiver::class.java.name ->
                LauncherWidgetConfig.defaultFor(UniversalWidgetKind.MOCHI_TOP_PRIORITIES, THEME_FOLLOW_APP)
            DailyProgressWidgetReceiver::class.java.name ->
                LauncherWidgetConfig.defaultFor(UniversalWidgetKind.MOCHI_CONSISTENCY_RING, THEME_FOLLOW_APP)
            TopPrioritiesWidgetReceiver::class.java.name ->
                LauncherWidgetConfig.defaultFor(UniversalWidgetKind.AURA_TOP_PRIORITIES, THEME_FOLLOW_APP)
            QuickFocusWidgetReceiver::class.java.name ->
                LauncherWidgetConfig.defaultFor(UniversalWidgetKind.AURA_FOCUS_DISCIPLINE, THEME_FOLLOW_APP)
            else -> defaultBindingForProviderClass(providerClassName)?.let {
                LauncherWidgetConfig.defaultFor(it.kind, it.themeKey)
            }
        }

    fun receiverClassForOrigin(origin: WidgetOriginTheme): Class<*> = when (origin) {
        WidgetOriginTheme.AURA -> AuraGalleryWidgetReceiver::class.java
        WidgetOriginTheme.MOCHI -> MochiGalleryWidgetReceiver::class.java
        WidgetOriginTheme.VERTEX -> VertexGalleryWidgetReceiver::class.java
        WidgetOriginTheme.NEON -> NeonGalleryWidgetReceiver::class.java
        WidgetOriginTheme.LUMINA -> LuminaGalleryWidgetReceiver::class.java
        WidgetOriginTheme.CLASSIC -> ClassicGalleryWidgetReceiver::class.java
    }

    fun allReceiverClasses(): List<Pair<Class<*>, String>> = listOf(
        HabitChecklistWidgetReceiver::class.java to "Today's Habits",
        DailyProgressWidgetReceiver::class.java to "Daily Progress",
        TopPrioritiesWidgetReceiver::class.java to "Top Priorities",
        QuickFocusWidgetReceiver::class.java to "Quick Focus",
        AuraGalleryWidgetReceiver::class.java to "Aura Widget",
        MochiGalleryWidgetReceiver::class.java to "Mochi Widget",
        VertexGalleryWidgetReceiver::class.java to "Vertex Widget",
        NeonGalleryWidgetReceiver::class.java to "Neon Widget",
        LuminaGalleryWidgetReceiver::class.java to "Lumina Widget",
        ClassicGalleryWidgetReceiver::class.java to "Classic Widget"
    )

    fun getInstalledWidgets(context: Context): List<InstalledLauncherWidgetInfo> {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<InstalledLauncherWidgetInfo>()
        allReceiverClasses().forEach { (clazz, label) ->
            val ids = runCatching { manager.getAppWidgetIds(ComponentName(context, clazz)) }.getOrNull()
                ?: IntArray(0)
            ids.forEach { widgetId ->
                val explicit = getConfig(context, widgetId)
                val effective = explicit ?: defaultConfigForProviderClass(clazz.name)
                    ?: LauncherWidgetConfig.defaultFor(UniversalWidgetKind.MOCHI_CONSISTENCY_RING)
                result += InstalledLauncherWidgetInfo(
                    appWidgetId = widgetId,
                    providerClassName = clazz.name,
                    providerLabel = label,
                    config = effective,
                    isExplicitlyConfigured = explicit != null
                )
            }
        }
        return result.sortedBy { it.appWidgetId }
    }

    fun getInstalledKinds(context: Context): Set<UniversalWidgetKind> =
        getInstalledWidgets(context).map { it.config.kind }.toSet()

    fun pruneDeletedConfigs(context: Context): Int {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return 0
        val activeIds = allReceiverClasses().flatMap { (clazz, _) ->
            runCatching { manager.getAppWidgetIds(ComponentName(context, clazz)).toList() }.getOrDefault(emptyList())
        }.toSet()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val staleKeys = prefs.all.keys.filter { key ->
            val id = when {
                key.startsWith(KEY_KIND_PREFIX) -> key.removePrefix(KEY_KIND_PREFIX).toIntOrNull()
                key.startsWith(KEY_THEME_PREFIX) -> key.removePrefix(KEY_THEME_PREFIX).toIntOrNull()
                key.startsWith(KEY_CONFIG_PREFIX) -> key.removePrefix(KEY_CONFIG_PREFIX).toIntOrNull()
                else -> null
            }
            id != null && id !in activeIds
        }
        if (staleKeys.isEmpty()) return 0
        val editor = prefs.edit()
        staleKeys.forEach { editor.remove(it) }
        editor.apply()
        return staleKeys.size
    }
}

private val widgetPinnedJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

class LauncherWidgetPinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val configJson = intent.getStringExtra(EXTRA_PIN_CONFIG_JSON)
        val decodedConfig = configJson?.let {
            runCatching { widgetPinnedJson.decodeFromString<LauncherWidgetConfig>(it) }.getOrNull()
        }
        val kindRaw = intent.getStringExtra(EXTRA_PIN_KIND)
        val themeKey = intent.getStringExtra(EXTRA_PIN_THEME) ?: LauncherWidgetBindingStore.THEME_ORIGIN
        val kind = decodedConfig?.kind ?: UniversalWidgetKind.entries.firstOrNull { it.name == kindRaw }
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            if (decodedConfig != null) {
                LauncherWidgetBindingStore.saveConfig(context, appWidgetId, decodedConfig)
            } else if (kind != null) {
                LauncherWidgetBindingStore.saveBinding(context, appWidgetId, kind, themeKey)
            }
        }
        val pendingResult = goAsync()
        BackgroundWork.launch {
            try {
                WidgetRefresher.refreshAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_PIN_KIND = "in.evorez.executing.EXTRA_PIN_KIND"
        const val EXTRA_PIN_THEME = "in.evorez.executing.EXTRA_PIN_THEME"
        const val EXTRA_PIN_CONFIG_JSON = "in.evorez.executing.EXTRA_PIN_CONFIG_JSON"
    }
}

fun requestPinGalleryLauncherWidget(
    context: Context,
    kind: UniversalWidgetKind,
    themeKey: String
): PinWidgetStatus = requestPinConfiguredLauncherWidget(
    context = context,
    config = LauncherWidgetConfig.defaultFor(kind = kind, themeKey = themeKey)
)

fun requestPinConfiguredLauncherWidget(
    context: Context,
    config: LauncherWidgetConfig
): PinWidgetStatus {
    val normalized = config.normalized()
    val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
        ?: return PinWidgetStatus.UNSUPPORTED
    if (!manager.isRequestPinAppWidgetSupported) {
        return PinWidgetStatus.UNSUPPORTED
    }
    LauncherWidgetBindingStore.recordPendingConfigPin(context, normalized)
    val edition = when (normalized.themeKey.uppercase()) {
        "CLASSIC" -> WidgetOriginTheme.CLASSIC
        "VERTEX" -> WidgetOriginTheme.VERTEX
        "NEON" -> WidgetOriginTheme.NEON
        "LUMINA" -> WidgetOriginTheme.LUMINA
        "MOCHI" -> WidgetOriginTheme.MOCHI
        "AURA" -> WidgetOriginTheme.AURA
        else -> normalized.kind.origin
    }
    val provider = ComponentName(
        context,
        LauncherWidgetBindingStore.receiverClassForOrigin(edition)
    )
    val encodedConfig = widgetPinnedJson.encodeToString(normalized)
    val callbackIntent = Intent(context, LauncherWidgetPinnedReceiver::class.java).apply {
        putExtra(LauncherWidgetPinnedReceiver.EXTRA_PIN_KIND, normalized.kind.name)
        putExtra(LauncherWidgetPinnedReceiver.EXTRA_PIN_THEME, normalized.themeKey)
        putExtra(LauncherWidgetPinnedReceiver.EXTRA_PIN_CONFIG_JSON, encodedConfig)
    }
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    } else {
        PendingIntent.FLAG_UPDATE_CURRENT
    }
    val successCallback = PendingIntent.getBroadcast(
        context,
        (normalized.kind.ordinal * 31 + normalized.hashCode()) and 0x7FFFFFFF,
        callbackIntent,
        flags
    )
    val accepted = runCatching { manager.requestPinAppWidget(provider, null, successCallback) }
        .getOrDefault(false)
    return if (accepted) PinWidgetStatus.REQUESTED else PinWidgetStatus.UNSUPPORTED
}
