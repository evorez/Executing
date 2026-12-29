package `in`.evorez.executing.widget

import `in`.evorez.executing.core.BackgroundWork

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.platform.security.AppLockAuthErrorKind
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DeviceCredentialStatus
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class ExecutingWidgetConfigureActivity : FragmentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var lockError by mutableStateOf<String?>(null)
    private var latestAppLockEnabled: Boolean? = null
    private var credentialStatus by mutableStateOf(DeviceCredentialStatus.AVAILABLE)

    override fun onStart() {
        super.onStart()
        AppLockManager.clearSuppressRelock()
    }

    override fun onResume() {
        super.onResume()
        credentialStatus = AppLockManager.checkDeviceCredentialStatus(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppLockManager.onActivityWindowFocusGained()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing) {
            AppLockManager.onActivityStopped(
                isChangingConfigurations = isChangingConfigurations,
                appLockEnabled = latestAppLockEnabled ?: true
            )
        }
    }

    private fun promptUnlock() {
        AppLockManager.authenticate(
            activity = this,
            onSuccess = { lockError = null },
            onError = { msg -> lockError = msg },
            onErrorDetailed = { kind, msg ->
                lockError = msg
                if (kind == AppLockAuthErrorKind.CREDENTIAL_REMOVED) {
                    credentialStatus = DeviceCredentialStatus.CREDENTIAL_REMOVED
                }
            }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        credentialStatus = AppLockManager.checkDeviceCredentialStatus(this)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val isBrowsePinMode = intent?.getBooleanExtra(EXTRA_BROWSE_ONLY, false) == true ||
            appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID

        // Cancellation safety: if the user backs out or dismisses without saving,
        // Android will NOT place a new widget and existing reconfigured widgets stay untouched.
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        } else {
            setResult(RESULT_CANCELED)
        }

        val providerClassName = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider?.className }
                .getOrNull()
        } else {
            null
        }
        val existingConfig = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            LauncherWidgetBindingStore.getConfig(this, appWidgetId)
        } else {
            null
        }
        val prefillKindName = intent?.getStringExtra(EXTRA_PREFILL_KIND)
        val prefillKind = prefillKindName?.let { raw ->
            UniversalWidgetKind.entries.firstOrNull { it.name == raw }
        }
        val providerDefaultConfig = LauncherWidgetBindingStore.defaultConfigForProviderClass(providerClassName)
        val isReconfiguringExisting = existingConfig != null
        val initialDraftConfig = existingConfig
            ?: prefillKind?.let { LauncherWidgetConfig.defaultFor(it, LauncherWidgetBindingStore.THEME_ORIGIN) }
            ?: providerDefaultConfig
        val openDetailInitially = isReconfiguringExisting || prefillKind != null

        val prefsRepo = PreferencesRepository(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            val loadedSettings by produceState<AppSettings?>(initialValue = null) {
                prefsRepo.settingsFlow.collect { s ->
                    latestAppLockEnabled = s.appLockEnabled
                    value = s
                }
            }
            val isUnlocked by AppLockManager.isUnlocked.collectAsStateWithLifecycle()

            val settings = loadedSettings
            if (settings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0A0B0E))
                )
                return@setContent
            }

            LaunchedEffect(settings.appLockEnabled) {
                latestAppLockEnabled = settings.appLockEnabled
                AppLockManager.applySecureWindowFlag(window, settings.appLockEnabled)
            }

            LaunchedEffect(settings.appLockEnabled, isUnlocked, credentialStatus) {
                if (!settings.appLockEnabled) {
                    AppLockManager.unlock()
                    lockError = null
                } else if (!isUnlocked) {
                    if (credentialStatus != DeviceCredentialStatus.CREDENTIAL_REMOVED) {
                        promptUnlock()
                    } else {
                        lockError = "No screen lock is configured on this device. Set up a screen lock in Android Settings or disable App Lock to recover access."
                    }
                }
            }

            val canAccessWorkspace = !settings.appLockEnabled || isUnlocked
            var activeGoals by remember { mutableStateOf<List<GoalEntity>>(emptyList()) }
            LaunchedEffect(canAccessWorkspace) {
                activeGoals = if (!canAccessWorkspace) {
                    emptyList()
                } else {
                    withContext(Dispatchers.IO) {
                        runCatching { ExecutingDatabase.getInstance(applicationContext).goalDao().getAllGoals() }
                            .getOrDefault(emptyList())
                            .filter { !it.isArchived }
                    }
                }
            }
            var favorites by remember {
                mutableStateOf(LauncherWidgetBindingStore.getFavoriteKinds(applicationContext))
            }
            val installedKinds = remember {
                LauncherWidgetBindingStore.getInstalledKinds(applicationContext)
            }

            ExecutingTheme(settings = settings) {
                val colors = ExecutingTheme.colors
                if (!canAccessWorkspace) {
                    val credentialRemoved = credentialStatus == DeviceCredentialStatus.CREDENTIAL_REMOVED
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = executingWordmark("EXECUTING Locked"),
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = lockError ?: "Authenticate to configure your widgets.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { finish() },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text(stringResource(R.string.a11y_cancel))
                                }
                                if (!credentialRemoved) {
                                    Button(
                                        onClick = { promptUnlock() },
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accent,
                                            contentColor = colors.onAccent
                                        )
                                    ) {
                                        Text(stringResource(R.string.ui_unlock))
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                prefsRepo.update { it.copy(appLockEnabled = false) }
                                                AppLockManager.unlock()
                                                lockError = null
                                            }
                                        },
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accent,
                                            contentColor = colors.onAccent
                                        )
                                    ) {
                                        Text(stringResource(R.string.ui_disable_app_lock))
                                    }
                                }
                            }
                        }
                    }
                    return@ExecutingTheme
                }

                WidgetGalleryAndDetailFlow(
                    settings = settings,
                    isBrowsePinMode = isBrowsePinMode,
                    isReconfiguringExisting = isReconfiguringExisting,
                    initialDraftConfig = initialDraftConfig,
                    openDetailInitially = openDetailInitially,
                    favorites = favorites,
                    installedKinds = installedKinds,
                    activeGoals = activeGoals,
                    onToggleFavorite = { kind ->
                        favorites = LauncherWidgetBindingStore.toggleFavoriteKind(applicationContext, kind)
                    },
                    onCancel = { finish() },
                    onConfirmSaveOrPin = { finalConfig ->
                        val normalized = finalConfig.normalized()
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            LauncherWidgetBindingStore.saveConfig(applicationContext, appWidgetId, normalized)
                            val scope = (application as? ExecutingApplication)?.appScope
                                ?: CoroutineScope(SupervisorJob() + Dispatchers.IO + BackgroundWork.exceptionHandler)
                            scope.launch {
                                WidgetRefresher.refreshAppWidget(applicationContext, appWidgetId)
                            }
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            )
                            finish()
                        } else {
                            val status = requestPinConfiguredLauncherWidget(applicationContext, normalized)
                            val msg = if (status == PinWidgetStatus.REQUESTED) {
                                "Confirm placement in your launcher prompt."
                            } else {
                                "Your launcher does not support direct pinning. Add EXECUTING widgets from your launcher's Widgets menu."
                            }
                            Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
                            if (status == PinWidgetStatus.REQUESTED) {
                                finish()
                            }
                        }
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_BROWSE_ONLY = "in.evorez.executing.EXTRA_WIDGET_BROWSE_ONLY"
        const val EXTRA_PREFILL_KIND = "in.evorez.executing.EXTRA_WIDGET_PREFILL_KIND"

        fun createBrowseIntent(context: Context, prefillKind: UniversalWidgetKind? = null): Intent =
            Intent(context, ExecutingWidgetConfigureActivity::class.java).apply {
                putExtra(EXTRA_BROWSE_ONLY, true)
                if (prefillKind != null) {
                    putExtra(EXTRA_PREFILL_KIND, prefillKind.name)
                }
            }

        fun createReconfigureIntent(context: Context, appWidgetId: Int): Intent =
            Intent(context, ExecutingWidgetConfigureActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
    }
}

private enum class GalleryStep {
    GALLERY,
    DETAIL
}

private sealed interface GalleryDisplayRow {
    data class CompactPair(
        val first: LauncherWidgetSpec,
        val second: LauncherWidgetSpec?
    ) : GalleryDisplayRow

    data class FullWidth(
        val spec: LauncherWidgetSpec
    ) : GalleryDisplayRow
}

@Composable
private fun WidgetGalleryAndDetailFlow(
    settings: AppSettings,
    isBrowsePinMode: Boolean,
    isReconfiguringExisting: Boolean,
    initialDraftConfig: LauncherWidgetConfig?,
    openDetailInitially: Boolean,
    favorites: Set<UniversalWidgetKind>,
    installedKinds: Set<UniversalWidgetKind>,
    activeGoals: List<GoalEntity>,
    onToggleFavorite: (UniversalWidgetKind) -> Unit,
    onCancel: () -> Unit,
    onConfirmSaveOrPin: (LauncherWidgetConfig) -> Unit
) {
    var step by remember {
        mutableStateOf(if (openDetailInitially && initialDraftConfig != null) GalleryStep.DETAIL else GalleryStep.GALLERY)
    }
    var draftConfig by remember {
        mutableStateOf(
            initialDraftConfig
                ?: LauncherWidgetConfig.defaultFor(
                    UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
                    LauncherWidgetBindingStore.THEME_ORIGIN
                )
        )
    }

    BackHandler {
        if (step == GalleryStep.DETAIL && !isReconfiguringExisting) {
            step = GalleryStep.GALLERY
        } else {
            onCancel()
        }
    }

    if (step == GalleryStep.GALLERY) {
        VisualWidgetGalleryScreen(
            settings = settings,
            favorites = favorites,
            installedKinds = installedKinds,
            onBack = onCancel,
            onToggleFavorite = onToggleFavorite,
            onSelectWidget = { spec ->
                val defaultTheme = if (draftConfig.kind == spec.kind) {
                    draftConfig.themeKey
                } else {
                    LauncherWidgetBindingStore.THEME_ORIGIN
                }
                draftConfig = LauncherWidgetConfig.defaultFor(spec.kind, defaultTheme)
                step = GalleryStep.DETAIL
            }
        )
    } else {
        WidgetDetailCustomizationScreen(
            config = draftConfig,
            settings = settings,
            isBrowsePinMode = isBrowsePinMode,
            isReconfiguringExisting = isReconfiguringExisting,
            isFavorite = draftConfig.kind in favorites,
            activeGoals = activeGoals,
            onBack = {
                if (isReconfiguringExisting) {
                    onCancel()
                } else {
                    step = GalleryStep.GALLERY
                }
            },
            onOpenGallery = { step = GalleryStep.GALLERY },
            onToggleFavorite = { onToggleFavorite(draftConfig.kind) },
            onConfigChange = { draftConfig = it },
            onResetToDefault = {
                draftConfig = LauncherWidgetConfig.defaultFor(
                    kind = draftConfig.kind,
                    themeKey = LauncherWidgetBindingStore.THEME_ORIGIN
                )
            },
            onPrimaryAction = { onConfirmSaveOrPin(draftConfig) }
        )
    }
}

@Composable
private fun VisualWidgetGalleryScreen(
    settings: AppSettings,
    favorites: Set<UniversalWidgetKind>,
    installedKinds: Set<UniversalWidgetKind>,
    onBack: () -> Unit,
    onToggleFavorite: (UniversalWidgetKind) -> Unit,
    onSelectWidget: (LauncherWidgetSpec) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(LauncherGalleryCategory.RECOMMENDED) }
    val colors = ExecutingTheme.colors

    val allSpecs = remember { LauncherWidgetMetadata.allSpecs() }
    val filteredSpecs = remember(searchQuery, selectedCategory, favorites, allSpecs) {
        val q = searchQuery.trim().lowercase()
        allSpecs.filter { spec ->
            val matchesQuery = q.isEmpty() ||
                spec.displayTitle.lowercase().contains(q) ||
                spec.shortSummary.lowercase().contains(q) ||
                spec.kind.origin.label.lowercase().contains(q)
            val matchesCategory = if (q.isNotEmpty()) {
                true
            } else when (selectedCategory) {
                LauncherGalleryCategory.FAVORITES -> spec.kind in favorites
                LauncherGalleryCategory.RECOMMENDED -> spec.isRecommended || LauncherGalleryCategory.RECOMMENDED in spec.categories
                else -> selectedCategory in spec.categories
            }
            matchesQuery && matchesCategory
        }
    }

    val rows = remember(filteredSpecs) {
        val out = mutableListOf<GalleryDisplayRow>()
        val pendingCompact = mutableListOf<LauncherWidgetSpec>()
        filteredSpecs.forEach { spec ->
            if (spec.defaultSize.isCompactCard) {
                pendingCompact += spec
                if (pendingCompact.size == 2) {
                    out += GalleryDisplayRow.CompactPair(pendingCompact[0], pendingCompact[1])
                    pendingCompact.clear()
                }
            } else {
                if (pendingCompact.isNotEmpty()) {
                    out += GalleryDisplayRow.CompactPair(pendingCompact[0], null)
                    pendingCompact.clear()
                }
                out += GalleryDisplayRow.FullWidth(spec)
            }
        }
        if (pendingCompact.isNotEmpty()) {
            out += GalleryDisplayRow.CompactPair(pendingCompact[0], null)
        }
        out
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.a11y_back),
                            tint = colors.textPrimary
                        )
                    }
                    Text(stringResource(R.string.ui_widgets),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${filteredSpecs.size} available",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.ui_search_widgets)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_clear_search))
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(LauncherGalleryCategory.entries, key = { it.name }) { category ->
                        val selected = selectedCategory == category && searchQuery.isBlank()
                        FilterChip(
                            selected = selected,
                            onClick = {
                                searchQuery = ""
                                selectedCategory = category
                            },
                            label = {
                                Text(
                                    text = if (category == LauncherGalleryCategory.FAVORITES && favorites.isNotEmpty()) {
                                        "${category.label} (${favorites.size})"
                                    } else {
                                        category.label
                                    },
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent.copy(alpha = 0.16f),
                                selectedLabelColor = colors.accent
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (selectedCategory == LauncherGalleryCategory.FAVORITES && searchQuery.isBlank()) {
                            "No favorite widgets yet"
                        } else {
                            "No matching widgets found"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (selectedCategory == LauncherGalleryCategory.FAVORITES && searchQuery.isBlank()) {
                            "Tap the heart on any widget preview to save it here."
                        } else {
                            "Try a different search term or category."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(rows) { row ->
                    when (row) {
                        is GalleryDisplayRow.CompactPair -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GalleryWidgetCard(
                                    spec = row.first,
                                    settings = settings,
                                    isFavorite = row.first.kind in favorites,
                                    isInstalled = row.first.kind in installedKinds,
                                    onToggleFavorite = { onToggleFavorite(row.first.kind) },
                                    onClick = { onSelectWidget(row.first) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (row.second != null) {
                                    GalleryWidgetCard(
                                        spec = row.second,
                                        settings = settings,
                                        isFavorite = row.second.kind in favorites,
                                        isInstalled = row.second.kind in installedKinds,
                                        onToggleFavorite = { onToggleFavorite(row.second.kind) },
                                        onClick = { onSelectWidget(row.second) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        is GalleryDisplayRow.FullWidth -> {
                            GalleryWidgetCard(
                                spec = row.spec,
                                settings = settings,
                                isFavorite = row.spec.kind in favorites,
                                isInstalled = row.spec.kind in installedKinds,
                                onToggleFavorite = { onToggleFavorite(row.spec.kind) },
                                onClick = { onSelectWidget(row.spec) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryWidgetCard(
    spec: LauncherWidgetSpec,
    settings: AppSettings,
    isFavorite: Boolean,
    isInstalled: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val previewConfig = remember(spec.kind) {
        LauncherWidgetConfig.defaultFor(spec.kind, LauncherWidgetBindingStore.THEME_ORIGIN)
    }
    val previewSizeTier = spec.defaultSize
    val ratio = previewSizeTier.aspectRatio.coerceIn(0.65f, 3.6f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
        ) {
            LauncherWidgetComposePreview(
                config = previewConfig,
                sizeTier = previewSizeTier,
                settings = settings,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.displayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.shortSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isInstalled) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(stringResource(R.string.ui_installed),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                }
            }
            spec.supportedSizes.forEach { tier ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = tier.gridLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetDetailCustomizationScreen(
    config: LauncherWidgetConfig,
    settings: AppSettings,
    isBrowsePinMode: Boolean,
    isReconfiguringExisting: Boolean,
    isFavorite: Boolean,
    activeGoals: List<GoalEntity>,
    onBack: () -> Unit,
    onOpenGallery: () -> Unit,
    onToggleFavorite: () -> Unit,
    onConfigChange: (LauncherWidgetConfig) -> Unit,
    onResetToDefault: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val spec = remember(config.kind) { LauncherWidgetMetadata.specFor(config.kind) }
    val supportedSizes = spec.supportedSizes.ifEmpty { listOf(LauncherWidgetSizeTier.STANDARD_4X2) }
    val initialPage = supportedSizes.indexOf(spec.defaultSize).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { supportedSizes.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(config.kind) {
        val target = supportedSizes.indexOf(spec.defaultSize).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val resolvedEdition = remember(config.themeKey, config.kind, settings) {
        LauncherWidgetBindingStore.resolveEditionForBinding(config.themeKey, config.kind, settings)
    }
    val accentOptions = remember(resolvedEdition) {
        ThemeAccentCatalog.optionsFor(resolvedEdition)
    }
    val selectedGoalTitle = remember(config.selectedGoalId, activeGoals) {
        activeGoals.firstOrNull { it.id == config.selectedGoalId }?.title
            ?: activeGoals.firstOrNull()?.title
    }
    var previewDarkWallpaper by remember { mutableStateOf(true) }
    var advancedExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    Text(
                        text = spec.displayTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec.shortSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isReconfiguringExisting) {
                    TextButton(onClick = onOpenGallery) {
                        Text(stringResource(R.string.ui_change))
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.a11y_favorite),
                        tint = if (isFavorite) colors.accent else colors.textSecondary
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = colors.surface,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetToDefault,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.a11y_reset))
                    }
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when {
                                isReconfiguringExisting -> "Save Changes"
                                isBrowsePinMode -> "Pin to Home Screen"
                                else -> "Add Widget"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Swipeable Live Preview Stage across supported widget sizes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_live_preview),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    if (config.backgroundOpacity < 0.96f) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = previewDarkWallpaper,
                                onClick = { previewDarkWallpaper = true },
                                label = { Text(stringResource(R.string.ui_dark_bg)) }
                            )
                            FilterChip(
                                selected = !previewDarkWallpaper,
                                onClick = { previewDarkWallpaper = false },
                                label = { Text(stringResource(R.string.ui_light_bg)) }
                            )
                        }
                    } else {
                        Text(stringResource(R.string.ui_swipe_to_inspect_sizes),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val stageBg = when {
                    config.backgroundOpacity >= 0.96f -> Color.Transparent
                    previewDarkWallpaper -> Color(0xFF1A2234)
                    else -> Color(0xFFE7ECF5)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(stageBg)
                        .padding(vertical = 4.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                    ) { page ->
                        val tier = supportedSizes[page]
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewW = tier.previewDpSize.width.coerceAtMost(312.dp)
                            val previewH = tier.previewDpSize.height.coerceAtMost(208.dp)
                            LauncherWidgetComposePreview(
                                config = config,
                                sizeTier = tier,
                                settings = settings,
                                goalTitleOverride = selectedGoalTitle,
                                modifier = Modifier.size(width = previewW, height = previewH)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    supportedSizes.forEachIndexed { idx, tier ->
                        val selected = pagerState.currentPage == idx
                        FilterChip(
                            selected = selected,
                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                            label = { Text("${tier.gridLabel} · ${tier.label}") }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.ui_actual_cell_sizes_and_resize_bounds_depend_on_your_androi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                // Style & Edition Controls
            CustomizationSection(title = "Edition & Appearance") {
                Text(stringResource(R.string.ui_edition_style), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                val themeChoices = listOf(
                    LauncherWidgetBindingStore.THEME_ORIGIN to "Widget Default",
                    LauncherWidgetBindingStore.THEME_FOLLOW_APP to "Follow App",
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
                            selected = config.themeKey.equals(key, ignoreCase = true),
                            onClick = {
                                onConfigChange(
                                    config.copy(
                                        themeKey = key,
                                        accentKey = LauncherWidgetConfig.ACCENT_EDITION_DEFAULT
                                    )
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.ui_light_dark_mode), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherWidgetAppearanceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.appearanceMode.equals(mode.key, ignoreCase = true),
                            onClick = { onConfigChange(config.copy(appearanceMode = mode.key)) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.ui_accent_color_2), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isDefaultAccent = config.accentKey == LauncherWidgetConfig.ACCENT_EDITION_DEFAULT
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isDefaultAccent) colors.accent.copy(alpha = 0.16f) else colors.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (isDefaultAccent) colors.accent else colors.border,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                onConfigChange(config.copy(accentKey = LauncherWidgetConfig.ACCENT_EDITION_DEFAULT))
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.ui_default_2),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDefaultAccent) colors.accent else colors.textPrimary
                        )
                    }
                    accentOptions.forEach { opt ->
                        val selected = config.accentKey == opt.id
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(opt.colorFor(colors.isDark))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else colors.border,
                                    shape = CircleShape
                                )
                                .clickable { onConfigChange(config.copy(accentKey = opt.id)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // Surface & Layout Controls
            CustomizationSection(title = "Transparency & Surface") {
                Text(stringResource(R.string.ui_background_preset), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                val activePreset = LauncherWidgetOpacityPreset.nearestFor(config.backgroundOpacity)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherWidgetOpacityPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = activePreset == preset,
                            onClick = { onConfigChange(config.copy(backgroundOpacity = preset.opacity)) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.ui_background_opacity), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Text("${(config.backgroundOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
                Slider(
                    value = config.backgroundOpacity,
                    onValueChange = { onConfigChange(config.copy(backgroundOpacity = it)) },
                    valueRange = 0.0f..1.0f
                )

                if (config.isFullyTransparent) {
                    Text(stringResource(R.string.ui_0_removes_background_surfaces_and_borders_for_a_clean_wal),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_wallpaper_text_contrast), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetForegroundContrast.entries.forEach { contrast ->
                            FilterChip(
                                selected = config.foregroundContrast.equals(contrast.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(foregroundContrast = contrast.key)) },
                                label = { Text(contrast.label) }
                            )
                        }
                    }
                } else {
                    if (spec.supportsCornerRadius) {
                        val activeRadius = if (config.cornerRadiusDp < 0) 20f else config.cornerRadiusDp.toFloat()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.ui_corner_roundness), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = if (config.cornerRadiusDp < 0) "Auto" else "${config.cornerRadiusDp} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary
                            )
                        }
                        Slider(
                            value = activeRadius,
                            onValueChange = { onConfigChange(config.copy(cornerRadiusDp = it.roundToInt())) },
                            valueRange = 8f..28f
                        )
                    }

                    if (spec.supportsBorderToggle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_show_border), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Switch(
                                checked = config.showBorder,
                                onCheckedChange = { onConfigChange(config.copy(showBorder = it)) }
                            )
                        }
                    }
                }

                if (spec.supportsDensity) {
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.ui_information_density), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetContentDensity.entries.forEach { density ->
                            FilterChip(
                                selected = config.contentDensity.equals(density.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(contentDensity = density.key)) },
                                label = { Text(density.label) }
                            )
                        }
                    }
                }
            }

            // Progressively Disclosed Advanced Customization (6L-F)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { advancedExpanded = !advancedExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_advanced_customization),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(stringResource(R.string.ui_minimal_mode_text_color_title_alignment),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = if (advancedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (advancedExpanded) "Collapse" else "Expand",
                        tint = colors.textSecondary
                    )
                }

                if (advancedExpanded) {
                    Spacer(Modifier.height(12.dp))
                    if (spec.supportsTitleToggle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_show_widget_title), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Switch(
                                checked = config.showTitle,
                                onCheckedChange = { onConfigChange(config.copy(showTitle = it)) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_show_secondary_info), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Switch(
                            checked = config.showSecondaryInfo,
                            onCheckedChange = { onConfigChange(config.copy(showSecondaryInfo = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_minimal_mode), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(stringResource(R.string.ui_focus_on_primary_metric_core_action), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = config.minimalMode,
                            onCheckedChange = { onConfigChange(config.copy(minimalMode = it)) }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_foreground_contrast), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetForegroundContrast.entries.forEach { contrast ->
                            FilterChip(
                                selected = config.foregroundContrast.equals(contrast.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(foregroundContrast = contrast.key)) },
                                label = { Text(contrast.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_foreground_color), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetForegroundColorOption.entries.forEach { fg ->
                            FilterChip(
                                selected = config.foregroundColorKey.equals(fg.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(foregroundColorKey = fg.key)) },
                                label = { Text(fg.label) }
                            )
                        }
                    }

                    if (spec.supportsAlignment) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.ui_content_alignment), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherWidgetContentAlignment.entries.forEach { alignOpt ->
                                FilterChip(
                                    selected = config.contentAlignment.equals(alignOpt.key, ignoreCase = true),
                                    onClick = { onConfigChange(config.copy(contentAlignment = alignOpt.key)) },
                                    label = { Text(alignOpt.label) }
                                )
                            }
                        }
                    }
                }
            }
            } else {
                Text(stringResource(R.string.ui_style_customization_is_off_enable_widget_customization_in),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Progressive Disclosure Content Source Controls
            if (spec.supportsDataSource || spec.supportsGoalPicker || spec.supportsTrackerPicker ||
                spec.supportsQuickActionsPicker || spec.supportsPrivacyOverride
            ) {
                CustomizationSection(title = "Data & Privacy") {
                    if (spec.supportsDataSource) {
                        Text(stringResource(R.string.ui_items_filter), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherWidgetDataSource.entries.forEach { ds ->
                                FilterChip(
                                    selected = config.dataSource.equals(ds.key, ignoreCase = true),
                                    onClick = { onConfigChange(config.copy(dataSource = ds.key)) },
                                    label = { Text(ds.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsTrackerPicker) {
                        Text(stringResource(R.string.ui_tracker_type), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherTrackerOption.entries.forEach { tracker ->
                                FilterChip(
                                    selected = LauncherTrackerOption.fromKey(config.selectedTrackerKey) == tracker,
                                    onClick = { onConfigChange(config.copy(selectedTrackerKey = tracker.key)) },
                                    label = { Text(tracker.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsGoalPicker) {
                        Text(stringResource(R.string.ui_tracked_goal), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = config.selectedGoalId == null,
                                onClick = { onConfigChange(config.copy(selectedGoalId = null)) },
                                label = { Text(stringResource(R.string.ui_top_active_goal)) }
                            )
                            activeGoals.forEach { goal ->
                                FilterChip(
                                    selected = config.selectedGoalId == goal.id,
                                    onClick = { onConfigChange(config.copy(selectedGoalId = goal.id)) },
                                    label = { Text(goal.title, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsQuickActionsPicker) {
                        Text(stringResource(R.string.ui_visible_quick_actions_pick_up_to_4), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherQuickActionOption.entries.forEach { opt ->
                                val selected = opt.id in config.selectedQuickActions
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) {
                                            if (config.selectedQuickActions.size > 1) {
                                                config.selectedQuickActions - opt.id
                                            } else {
                                                config.selectedQuickActions
                                            }
                                        } else {
                                            (config.selectedQuickActions + opt.id).takeLast(4)
                                        }
                                        onConfigChange(config.copy(selectedQuickActions = next))
                                    },
                                    label = { Text(opt.shortLabel) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsPrivacyOverride) {
                        Text(stringResource(R.string.ui_sensitivity_override), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        if (settings.appLockEnabled) {
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.ui_app_lock_is_active_widget_details_stay_masked_on_the_home),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val privacyOptions = listOf(
                                null to "Follow App",
                                true to "Mask Titles",
                                false to "Show Titles"
                            )
                            privacyOptions.forEach { (overrideVal, label) ->
                                FilterChip(
                                    selected = config.hideSensitiveOverride == overrideVal,
                                    onClick = { onConfigChange(config.copy(hideSensitiveOverride = overrideVal)) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CustomizationSection(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}
