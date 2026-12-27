package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.CapabilityPreviewKind
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.premium.PremiumFeatureCard
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomescreenWidgetsSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenPremiumPlans: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = ExecutingTheme.colors
    val scope = rememberCoroutineScope()

    var installedWidgets by remember {
        mutableStateOf(LauncherWidgetBindingStore.getInstalledWidgets(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                installedWidgets = LauncherWidgetBindingStore.getInstalledWidgets(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val safeInsets = rememberSafeAreaInsets()

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = safeInsets.top,
                        start = safeInsets.start + 12.dp,
                        end = safeInsets.end + 12.dp,
                        bottom = 8.dp
                    )
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.a11y_back),
                        tint = colors.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_homescreen_widgets),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${installedWidgets.size} active on launcher",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                WidgetRefresher.refreshAll(context)
                            }
                            installedWidgets = LauncherWidgetBindingStore.getInstalledWidgets(context)
                            Toast.makeText(context, "Homescreen widgets refreshed", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.a11y_refresh_all_widgets),
                        tint = colors.accent
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = safeInsets.start, end = safeInsets.end),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = safeInsets.bottom + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.ui_widget_gallery_pinning),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(stringResource(R.string.ui_preview_all_30_launcher_widgets_across_compact_square_wid),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                runCatching {
                                    context.startActivity(ExecutingWidgetConfigureActivity.createBrowseIntent(context))
                                }.onFailure {
                                    AppLockManager.clearSuppressRelock()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Widgets, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.ui_browse_gallery))
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { WidgetRefresher.refreshAll(context) }
                                    installedWidgets = LauncherWidgetBindingStore.getInstalledWidgets(context)
                                    Toast.makeText(context, "Widgets synced", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.ui_refresh))
                        }
                    }
                }
            }

            item {
                Text(stringResource(R.string.ui_installed_widgets),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }

            if (installedWidgets.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.ui_no_executing_widgets_placed_yet),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(stringResource(R.string.ui_tap_browse_gallery_above_to_pin_a_widget_or_long_press_yo),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                items(installedWidgets, key = { it.appWidgetId }) { info ->
                    InstalledWidgetRowCard(
                        info = info,
                        settings = settings,
                        onEdit = {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            runCatching {
                                context.startActivity(
                                    ExecutingWidgetConfigureActivity.createReconfigureIntent(context, info.appWidgetId)
                                )
                            }.onFailure {
                                AppLockManager.clearSuppressRelock()
                            }
                        },
                        onPinCopy = {
                            val status = requestPinConfiguredLauncherWidget(context, info.config)
                            val msg = if (status == PinWidgetStatus.REQUESTED) {
                                "Confirm widget placement in your launcher prompt."
                            } else {
                                "Direct pinning is unsupported by this launcher. Add from your home screen Widgets menu."
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.ui_privacy_default_theme),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.ui_hide_details_on_home_widgets),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_mask_habit_task_goal_and_schedule_titles_on_your_home_scr),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.hideSensitiveWidgets,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(hideSensitiveWidgets = v) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.ui_show_journal_previews),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (settings.appLockEnabled) {
                                    "Disabled automatically while App Lock is enabled"
                                } else {
                                    "Allow short reflection previews on Journal widgets"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.showJournalPreviews && !settings.appLockEnabled,
                            enabled = !settings.appLockEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showJournalPreviews = v) } }
                        )
                    }

                    Text(stringResource(R.string.ui_default_theme_for_follow_app_widgets),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    val themeChoices = listOf(
                        "FOLLOW_APP" to "Match App",
                        "CLASSIC" to "Classic",
                        "VERTEX" to "Vertex",
                        "NEON" to "Neon",
                        "LUMINA" to "Lumina",
                        "MOCHI" to "Mochi",
                        "AURA" to "Aura"
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        themeChoices.forEach { (key, label) ->
                            FilterChip(
                                selected = settings.launcherWidgetTheme.equals(key, ignoreCase = true),
                                onClick = { onUpdateSettings { it.copy(launcherWidgetTheme = key) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.ui_how_to_resize_or_remove_widgets),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(stringResource(R.string.ui_android_launchers_control_widget_size_and_removal_long_pr),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            item {
                PremiumFeatureCard(
                    showcase = PremiumPlanCatalog.capabilityShowcases.first { it.previewKind == CapabilityPreviewKind.WIDGETS },
                    actionLabel = "Explore Executing Premium",
                    onActionClick = onOpenPremiumPlans
                )
            }
        }
    }
}

@Composable
private fun InstalledWidgetRowCard(
    info: InstalledLauncherWidgetInfo,
    settings: AppSettings,
    onEdit: () -> Unit,
    onPinCopy: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val spec = remember(info.config.kind) { LauncherWidgetMetadata.specFor(info.config.kind) }
    val previewTier = remember(spec) {
        if (LauncherWidgetSizeTier.WIDE_4X1 in spec.supportedSizes) LauncherWidgetSizeTier.WIDE_4X1
        else spec.defaultSize
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.displayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${info.providerLabel} • ID #${info.appWidgetId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onPinCopy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.AddToHomeScreen, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_pin), style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.a11y_edit), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            LauncherWidgetComposePreview(
                config = info.config,
                sizeTier = previewTier,
                settings = settings,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
