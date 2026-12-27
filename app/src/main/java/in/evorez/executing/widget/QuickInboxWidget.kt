package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind

class QuickInboxWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 56.dp),
            DpSize(220.dp, 56.dp),
            DpSize(220.dp, 110.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val config = LauncherWidgetConfig.defaultFor(
            kind = UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
            themeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
        )
        val edition = prefs.appEdition
        val isDark = LauncherWidgetVisualRenderer.resolveDarkMode(context, config, prefs)
        val palette = LauncherWidgetVisualRenderer.resolvePalette(edition, isDark, config, prefs)
        val hideDetails = prefs.hideNotificationContent || prefs.appLockEnabled
        val items = if (!SessionWorkspaceBinder.isBound(context)) {
            // Signed out: empty locked state, the inbox database is never opened.
            emptyList()
        } else {
            runCatching {
                ExecutingDatabase.getInstance(context).inboxDao().getAllItems()
                    .map(SelectiveFieldProtector()::unprotectInboxItem)
            }.getOrDefault(emptyList())
        }
        val count = items.size
        val latest = items.firstOrNull { it.isPinned } ?: items.firstOrNull()

        provideContent {
            val captureIntent = deepLinkIntent(context, "quick_capture")
            val inboxIntent = deepLinkIntent(context, "inbox")
            val isWide = LocalSize.current.width >= 190.dp
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.surfaceColor))
                    .cornerRadius(palette.innerRadiusDp.dp)
                    .padding(11.dp)
                    .clickable(actionStartActivity(captureIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hideDetails) "Inbox" else "Inbox ($count)",
                        style = TextStyle(
                            color = ColorProvider(palette.textPrimary),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                    Text(stringResource(R.string.ui_capture),
                        style = TextStyle(
                            color = ColorProvider(palette.accent),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                if (isWide) {
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    val previewText = when {
                        hideDetails -> "Privacy active · Tap to capture"
                        latest != null -> latest.content
                        else -> "Tap to dump a thought or task"
                    }
                    Text(
                        text = previewText,
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondary),
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(actionStartActivity(inboxIntent))
                    )
                }
            }
        }
    }
}

class QuickInboxWidgetReceiver : BaseGalleryWidgetReceiver(QuickInboxWidget())
