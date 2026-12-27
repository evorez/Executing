package `in`.evorez.executing.widget

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                                ?: CoroutineScope(SupervisorJob() + Dispatchers.IO)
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

internal enum class GalleryStep {
    GALLERY,
    DETAIL
}

internal sealed interface GalleryDisplayRow {
    data class CompactPair(
        val first: LauncherWidgetSpec,
        val second: LauncherWidgetSpec?
    ) : GalleryDisplayRow

    data class FullWidth(
        val spec: LauncherWidgetSpec
    ) : GalleryDisplayRow
}

@Composable
internal fun WidgetGalleryAndDetailFlow(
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
internal fun VisualWidgetGalleryScreen(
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
internal fun GalleryWidgetCard(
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
