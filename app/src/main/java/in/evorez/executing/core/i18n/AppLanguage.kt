package `in`.evorez.executing.core.i18n

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import `in`.evorez.executing.R
import java.util.Locale

/**
 * A language the app can run in. SYSTEM means "follow the phone", which is the only state
 * Android < 13 understands without help.
 */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    HINDI("hi"),
    URDU("ur"),
    RUSSIAN("ru");

    /** Urdu is right-to-left, so Compose mirrors the whole tree once this locale is active. */
    val isRtl: Boolean get() = this == URDU

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.language_system
            ENGLISH -> R.string.language_english
            HINDI -> R.string.language_hindi
            URDU -> R.string.language_urdu
            RUSSIAN -> R.string.language_russian
        }
}

/**
 * Per-app language, without AppCompat.
 *
 * The documented backport (AppCompatDelegate.setApplicationLocales + autoStoreLocales) needs
 * androidx.appcompat and an AppCompatActivity; this app has neither, and swapping its base class
 * would put the splash and edge-to-edge themes at risk. So:
 *
 *  - Android 13+: the framework LocaleManager owns the choice. It survives restarts, syncs with
 *    Settings → Apps → Executing → Language, and is picked up before the first composition.
 *  - Android 12 and below: the choice is mirrored into SharedPreferences and applied by wrapping
 *    the Activity's base context, because attachBaseContext runs before any coroutine can read
 *    DataStore. One synchronous read, one wrapped Context, no dependency.
 */
object AppLanguageStore {
    private const val PREFS = "app_language"
    private const val KEY = "tag"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(context: Context): AppLanguage {
        val tag = prefs(context).getString(KEY, "") ?: ""
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    /**
     * What the app is actually running in right now. On Android 13+ the system is the source of
     * truth, so a change made in Settings shows up here without the app's own pref going stale.
     */
    fun current(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            systemLocale(context)?.let { tag ->
                // An empty list means "no per-app override", i.e. follow the system.
                return AppLanguage.entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
                    ?: AppLanguage.SYSTEM
            }
            return AppLanguage.SYSTEM
        }
        return read(context)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun systemLocale(context: Context): String? {
        val locales = runCatching {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales
        }.getOrNull() ?: return null
        if (locales.isEmpty) return null
        return locales[0]?.toLanguageTag()
    }

    /** Called from Activity.attachBaseContext, before resources are resolved. */
    fun wrap(context: Context): Context {
        val language = current(context)
        if (language == AppLanguage.SYSTEM) return context
        val locale = Locale.forLanguageTag(language.tag)
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLocales(LocaleList(locale))
        return context.createConfigurationContext(configuration)
    }

    /** Persist the choice and restart the Activity so every screen re-resolves its strings. */
    fun applyTo(activity: Activity, language: AppLanguage) {
        prefs(activity).edit().putString(KEY, language.tag).apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setSystemLocale(activity, language)
        }
        activity.recreate()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun setSystemLocale(activity: Activity, language: AppLanguage) {
        val locales = if (language == AppLanguage.SYSTEM) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(language.tag)
        }
        runCatching { activity.getSystemService(LocaleManager::class.java)?.applicationLocales = locales }
    }
}
