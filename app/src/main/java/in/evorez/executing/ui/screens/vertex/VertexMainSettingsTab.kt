package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun VertexMainSettingsTab(
    settings: AppSettings,
    goalsCount: Int,
    executionSummary: Triple<Int?, String, List<Float>>,
    bottomClearance: Dp = 104.dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSubScreen: (VertexSettingsSubScreen) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalExecutingHaptics.current

    var searchQuery by remember { mutableStateOf("") }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }

    var avatarBitmap by remember(settings.profilePhotoPath) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val vertexPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val displayName = settings.userName.ifBlank { "Builder" }
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "EX" }

    val vertexLibraryAction = LocalPhase4Actions.current?.openLibrary
    val settingsItems = remember(settings.appEdition, goalsCount, palette.accent, vertexLibraryAction) {
        listOf(
            VertexSettingsNavItem("Executing Premium", "Free", Icons.Outlined.AutoAwesome, Color(0xFF8B5CF6), null, onOpenPremiumPlans),
            VertexSettingsNavItem("Ranks & Rewards", "", Icons.Outlined.EmojiEvents, Color(0xFFF59E0B), null, onOpenRanksAndRewards),
            VertexSettingsNavItem("Appearance", "", Icons.Outlined.Palette, palette.accent, null) {
                onOpenSubScreen(VertexSettingsSubScreen.APPEARANCE)
            },
            VertexSettingsNavItem("Design Edition", "", Icons.Outlined.Style, Color(0xFF10B981), null) {
                onOpenSubScreen(VertexSettingsSubScreen.DESIGN_EDITION)
            },
            VertexSettingsNavItem("Notifications", "", Icons.Outlined.NotificationsActive, Color(0xFFF59E0B), null) {
                onOpenSubScreen(VertexSettingsSubScreen.NOTIFICATIONS)
            },
            VertexSettingsNavItem("Privacy & Security", "", Icons.Outlined.Security, Color(0xFF84CC16), null) {
                onOpenSubScreen(VertexSettingsSubScreen.PRIVACY_SECURITY)
            },
            VertexSettingsNavItem("Data & Backup", "", Icons.Outlined.Backup, Color(0xFF06B6D4), null) {
                onOpenSubScreen(VertexSettingsSubScreen.DATA_BACKUP)
            },
            VertexSettingsNavItem("About Executing", "", Icons.Outlined.Info, Color(0xFF3B82F6), null) {
                onOpenSubScreen(VertexSettingsSubScreen.ABOUT)
            },
            VertexSettingsNavItem("Journal", "", Icons.Outlined.Book, Color(0xFFEC4899), null, onOpenJournal),
            VertexSettingsNavItem("Goals & Milestones", "", Icons.Outlined.Flag, Color(0xFFF97316), null, onOpenGoals),
            VertexSettingsNavItem("Templates Library", "", Icons.Outlined.GridView, Color(0xFF22C55E), null, onOpenTemplates),
            VertexSettingsNavItem("EXECUTING Library", "Books & applied learning", Icons.Outlined.Book, Color(0xFF8B5CF6), null) {
                vertexLibraryAction?.invoke()
            }
        )
    }

    val filteredItems = remember(settingsItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) settingsItems else settingsItems.filter {
            q in it.title.lowercase() || q in it.subtitle.lowercase()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.ui_search_settings)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.a11y_search_settings),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.a11y_clear_search),
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Profile Card (1172.png Screen 1)
        item {
            val vertexPhase4 = LocalPhase4Actions.current
            val vertexMaxAura = vertexPhase4?.isMaxAuraActive == true
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VertexGlassCard(highlighted = true, onClick = { showProfileDialog = true }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.cardBg, palette.accentSoft.copy(alpha = 0.55f))
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MaxAuraAvatarFrame(
                            enabled = vertexMaxAura,
                            size = 56.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardSoft)
                                    .border(1.5.dp, palette.accent.copy(alpha = 0.65f), CircleShape)
                                    .clickable { vertexPhotoController.openActionMenu() },
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = avatarBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = stringResource(R.string.a11y_profile_avatar),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                        }

                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.a11y_edit_profile),
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                ProfileFeaturedBadgeStrip(
                    highestRank = vertexPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = vertexPhase4?.featuredBadgeRank,
                    maxAuraActive = vertexMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // Execution Score Card (1172.png Screen 1)
        item {
            VertexExecutionScoreCard(
                scorePercent = executionSummary.first,
                deltaLabel = executionSummary.second,
                barHeights = executionSummary.third
            )
        }

        // Appearance Toggles + Navigation
        item {
            Text(stringResource(R.string.ui_appearance_2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.Bolt,
                        tint = palette.accent,
                        title = "Lite Mode",
                        subtitle = "Simplify glass & motion for speed",
                        checked = settings.liteMode,
                        onCheckedChange = { enabled ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(liteMode = enabled) }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.VolumeUp,
                        tint = palette.accent,
                        title = "Sound Effects",
                        subtitle = "",
                        checked = settings.focusSoundEnabled,
                        onCheckedChange = { enabled ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        tint = palette.accent,
                        title = "Haptic Feedback",
                        subtitle = "",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings {
                                it.copy(
                                    hapticsEnabled = enabled,
                                    hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                                )
                            }
                            if (enabled) {
                                haptics.updateConfig(true, HapticIntensity.STANDARD)
                                haptics.buttonPress()
                            }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_week_starts_on), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_calendar_weekly_charts), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to "Mon", 7 to "Sun", 0 to "Auto").forEach { (dayVal, label) ->
                                val selected = settings.weekStartDay == dayVal
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) palette.accent else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.copy(weekStartDay = dayVal) }
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.onAccent else palette.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grouped Settings List
        val groupedSections = if (searchQuery.isNotBlank()) {
            listOf("RESULTS" to filteredItems)
        } else {
            val byTitle = settingsItems.associateBy { it.title }
            listOf(
                "ACCOUNT & MEMBERSHIP" to listOfNotNull(
                    byTitle["Executing Premium"]
                ),
                "APPEARANCE & NOTIFICATIONS" to listOfNotNull(
                    byTitle["Appearance"],
                    byTitle["Design Edition"],
                    byTitle["Notifications"]
                ),
                "TOOLS" to listOfNotNull(
                    byTitle["Templates Library"],
                    byTitle["Goals & Milestones"],
                    byTitle["Journal"]
                ),
                "DATA, BACKUP & ABOUT" to listOfNotNull(
                    byTitle["Data & Backup"],
                    byTitle["Privacy & Security"],
                    byTitle["About Executing"],
                    byTitle["Ranks & Rewards"]
                )
            )
        }
        groupedSections.forEach { (sectionTitle, sectionItems) ->
            if (sectionItems.isNotEmpty()) {
                item(key = "vertex_settings_group_$sectionTitle") {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            sectionItems.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.buttonPress()
                                            item.onClick()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(item.tint.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = item.tint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.badge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = palette.accent
                                        ) {
                                            Text(
                                                text = item.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = palette.onAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (idx < sectionItems.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        var nameInput by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = palette.cardBg.copy(alpha = 0.98f),
            titleContentColor = palette.inkPrimary,
            title = { Text(stringResource(R.string.ui_edit_profile), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { vertexPhotoController.openActionMenu() },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                        ) {
                            Text(if (settings.profilePhotoPath.isNotBlank()) "Photo Options" else "Choose Photo")
                        }
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(stringResource(R.string.ui_your_name)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.saveSuccess()
                        onUpdateSettings {
                            it.copy(userName = nameInput.trim())
                        }
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text(stringResource(R.string.ui_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary)
                }
            }
        )
    }
}

internal data class VertexSettingsNavItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val badge: String?,
    val onClick: () -> Unit
)

/* -------------------------------------------------------------------------- */
/*                 6. VERTEX SUB-SCREENS (1172.png Screens 2..8)              */
/* -------------------------------------------------------------------------- */

@Composable
internal fun VertexSettingsSubScreenHost(
    subScreen: VertexSettingsSubScreen,
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    notificationsGranted: Boolean,
    bottomClearance: Dp,
    onBack: () -> Unit,
    onNavigateSubScreen: (VertexSettingsSubScreen) -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLicenses: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current

    val title = when (subScreen) {
        VertexSettingsSubScreen.APPEARANCE -> "Appearance"
        VertexSettingsSubScreen.DESIGN_EDITION -> "Design Edition"
        VertexSettingsSubScreen.NOTIFICATIONS -> "Notifications"
        VertexSettingsSubScreen.PRIVACY_SECURITY -> "Privacy & Security"
        VertexSettingsSubScreen.DATA_BACKUP -> "Data & Backup"
        VertexSettingsSubScreen.ABOUT -> "About Executing"
        VertexSettingsSubScreen.NONE -> ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Safe subscreen header with Dark/Light quick toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onBack()
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.a11y_back),
                        tint = palette.inkPrimary
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
            }

            IconButton(
                onClick = {
                    haptics.segmentSwitch()
                    onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.cardBg)
                    .border(1.dp, palette.cardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(R.string.a11y_toggle_dark_light_mode),
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        when (subScreen) {
            VertexSettingsSubScreen.APPEARANCE -> VertexAppearanceScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onOpenFontStudio = onOpenFontStudio,
                onOpenAppearanceStudio = onOpenAppearanceStudio,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.DESIGN_EDITION -> VertexDesignEditionScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.NOTIFICATIONS -> VertexNotificationsScreen(
                settings = settings,
                notificationsGranted = notificationsGranted,
                bottomClearance = bottomClearance,
                onRequestNotifPermission = onRequestNotifPermission,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.PRIVACY_SECURITY -> VertexPrivacySecurityScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.DATA_BACKUP -> VertexDataBackupScreen(
                habitsCount = activeHabits.size,
                logsCount = allLogs.size,
                bottomClearance = bottomClearance,
                onOpenBackup = onOpenBackup
            )

            VertexSettingsSubScreen.ABOUT -> VertexAboutScreen(
                bottomClearance = bottomClearance,
                onOpenLicenses = onOpenLicenses
            )

            VertexSettingsSubScreen.NONE -> Unit
        }
    }
}

/* --- 6a. Vertex Appearance (1172.png Screen 2) --- */
