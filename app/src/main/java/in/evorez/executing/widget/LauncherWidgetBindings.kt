package `in`.evorez.executing.widget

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

data class LauncherWidgetBinding(
    val kind: UniversalWidgetKind,
    val themeKey: String
)

enum class PinWidgetStatus {
    REQUESTED,
    UNSUPPORTED
}

object LauncherWidgetBindingStore {
    private const val PREFS_NAME = "executing_launcher_widget_bindings"
    private const val KEY_KIND_PREFIX = "kind_"
    private const val KEY_THEME_PREFIX = "theme_"
    private const val KEY_PENDING_KIND = "pending_pin_kind"
    private const val KEY_PENDING_THEME = "pending_pin_theme"
    private const val KEY_PENDING_AT = "pending_pin_at"

    const val THEME_ORIGIN = "ORIGIN"
    const val THEME_FOLLOW_APP = "FOLLOW_APP"

    fun getBinding(context: Context, appWidgetId: Int): LauncherWidgetBinding? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val kindRaw = prefs.getString("$KEY_KIND_PREFIX$appWidgetId", null) ?: return null
        val kind = UniversalWidgetKind.entries.firstOrNull { it.name == kindRaw } ?: return null
        val themeKey = prefs.getString("$KEY_THEME_PREFIX$appWidgetId", THEME_ORIGIN) ?: THEME_ORIGIN
        return LauncherWidgetBinding(kind = kind, themeKey = themeKey)
    }

    fun saveBinding(
        context: Context,
        appWidgetId: Int,
        kind: UniversalWidgetKind,
        themeKey: String
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_KIND_PREFIX$appWidgetId", kind.name)
            .putString("$KEY_THEME_PREFIX$appWidgetId", themeKey)
            .apply()
    }

    fun removeBindings(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { id ->
            editor.remove("$KEY_KIND_PREFIX$id")
            editor.remove("$KEY_THEME_PREFIX$id")
        }
        editor.apply()
    }

    fun recordPendingPin(context: Context, kind: UniversalWidgetKind, themeKey: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_KIND, kind.name)
            .putString(KEY_PENDING_THEME, themeKey)
            .putLong(KEY_PENDING_AT, System.currentTimeMillis())
            .apply()
    }

    fun consumePendingPinIfRecent(
        context: Context,
        appWidgetId: Int,
        maxAgeMillis: Long = 30_000L
    ): LauncherWidgetBinding? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pinnedAt = prefs.getLong(KEY_PENDING_AT, 0L)
        if (pinnedAt <= 0L || System.currentTimeMillis() - pinnedAt > maxAgeMillis) return null
        val kindRaw = prefs.getString(KEY_PENDING_KIND, null) ?: return null
        val kind = UniversalWidgetKind.entries.firstOrNull { it.name == kindRaw } ?: return null
        val themeKey = prefs.getString(KEY_PENDING_THEME, THEME_ORIGIN) ?: THEME_ORIGIN
        prefs.edit()
            .remove(KEY_PENDING_KIND)
            .remove(KEY_PENDING_THEME)
            .remove(KEY_PENDING_AT)
            .apply()
        saveBinding(context, appWidgetId, kind, themeKey)
        return LauncherWidgetBinding(kind = kind, themeKey = themeKey)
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

    fun receiverClassForOrigin(origin: WidgetOriginTheme): Class<*> = when (origin) {
        WidgetOriginTheme.AURA -> AuraGalleryWidgetReceiver::class.java
        WidgetOriginTheme.MOCHI -> MochiGalleryWidgetReceiver::class.java
        WidgetOriginTheme.VERTEX -> VertexGalleryWidgetReceiver::class.java
        WidgetOriginTheme.NEON -> NeonGalleryWidgetReceiver::class.java
        WidgetOriginTheme.LUMINA -> LuminaGalleryWidgetReceiver::class.java
        WidgetOriginTheme.CLASSIC -> ClassicGalleryWidgetReceiver::class.java
    }
}

class LauncherWidgetPinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val kindRaw = intent.getStringExtra(EXTRA_PIN_KIND)
        val themeKey = intent.getStringExtra(EXTRA_PIN_THEME) ?: LauncherWidgetBindingStore.THEME_ORIGIN
        val kind = UniversalWidgetKind.entries.firstOrNull { it.name == kindRaw }
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && kind != null) {
            LauncherWidgetBindingStore.saveBinding(context, appWidgetId, kind, themeKey)
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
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
    }
}

fun requestPinGalleryLauncherWidget(
    context: Context,
    kind: UniversalWidgetKind,
    themeKey: String
): PinWidgetStatus {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        return PinWidgetStatus.UNSUPPORTED
    }
    LauncherWidgetBindingStore.recordPendingPin(context, kind, themeKey)
    val provider = ComponentName(
        context,
        LauncherWidgetBindingStore.receiverClassForOrigin(kind.origin)
    )
    val callbackIntent = Intent(context, LauncherWidgetPinnedReceiver::class.java).apply {
        putExtra(LauncherWidgetPinnedReceiver.EXTRA_PIN_KIND, kind.name)
        putExtra(LauncherWidgetPinnedReceiver.EXTRA_PIN_THEME, themeKey)
    }
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    } else {
        PendingIntent.FLAG_UPDATE_CURRENT
    }
    val successCallback = PendingIntent.getBroadcast(
        context,
        (kind.ordinal * 31 + themeKey.hashCode()) and 0x7FFFFFFF,
        callbackIntent,
        flags
    )
    val accepted = manager.requestPinAppWidget(provider, null, successCallback)
    return if (accepted) PinWidgetStatus.REQUESTED else PinWidgetStatus.UNSUPPORTED
}
