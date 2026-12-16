package `in`.evorez.executing.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import kotlinx.coroutines.launch

/**
 * Automatically launched by the Android Launcher when placing or reconfiguring
 * an EXECUTING home screen widget. Supports all 26 themed widgets from the in-app
 * Widget Gallery as well as choosing any theme override.
 */
class ExecutingWidgetConfigureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefsRepo = PreferencesRepository(applicationContext)
        val providerClassName = runCatching {
            AppWidgetManager.getInstance(applicationContext).getAppWidgetInfo(appWidgetId)?.provider?.className
        }.getOrNull()
        val existingBinding = LauncherWidgetBindingStore.getBinding(applicationContext, appWidgetId)
        val defaultProviderBinding = LauncherWidgetBindingStore.defaultBindingForProviderClass(providerClassName)

        setContent {
            val scope = rememberCoroutineScope()
            var selectedTheme by remember {
                mutableStateOf(
                    existingBinding?.themeKey
                        ?: defaultProviderBinding?.themeKey
                        ?: LauncherWidgetBindingStore.THEME_ORIGIN
                )
            }
            var selectedKind by remember {
                mutableStateOf<UniversalWidgetKind?>(
                    existingBinding?.kind ?: defaultProviderBinding?.kind
                )
            }
            var originFilter by remember {
                mutableStateOf<WidgetOriginTheme?>(defaultProviderBinding?.kind?.origin)
            }

            LaunchedEffect(Unit) {
                if (existingBinding == null && defaultProviderBinding == null) {
                    selectedTheme = prefsRepo.getSnapshot().launcherWidgetTheme
                }
            }

            val themeOptions = remember {
                listOf(
                    LauncherWidgetBindingStore.THEME_ORIGIN to "Widget's Origin Theme",
                    LauncherWidgetBindingStore.THEME_FOLLOW_APP to "Follow App Theme",
                    "AURA" to "Aura",
                    "MOCHI" to "Mochi (Clay)",
                    "VERTEX" to "Vertex",
                    "NEON" to "Neon",
                    "LUMINA" to "Lumina",
                    "CLASSIC" to "Classic"
                )
            }

            val visibleKinds = remember(originFilter) {
                if (originFilter == null) UniversalWidgetKind.entries
                else UniversalWidgetKind.entries.filter { it.origin == originFilter }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1014))
                    .systemBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF171A21),
                    border = BorderStroke(1.dp, Color(0xFF2B303C))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Launcher Widget Gallery",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF3F5F8)
                        )
                        Text(
                            text = "Pick any themed widget & visual style for your home screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9EA5B3)
                        )

                        Text(
                            text = "THEME STYLE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF9EA5B3)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeOptions.forEach { (key, label) ->
                                val selected = selectedTheme.equals(key, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedTheme = key },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) Color(0xFFEF232C).copy(alpha = 0.22f) else Color(0xFF1F242E),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Color(0xFFEF232C) else Color(0xFF2B303C)
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else Color(0xFFCBD2DF),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "WIDGET FROM GALLERY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF9EA5B3)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val filters: List<WidgetOriginTheme?> = listOf(null) + WidgetOriginTheme.entries
                            filters.forEach { origin ->
                                val active = originFilter == origin
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { originFilter = origin },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) Color(0xFF7364F0).copy(alpha = 0.24f) else Color(0xFF1F242E),
                                    border = BorderStroke(1.dp, if (active) Color(0xFF7364F0) else Color(0xFF2B303C))
                                ) {
                                    Text(
                                        text = origin?.label ?: "All (${UniversalWidgetKind.entries.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) Color.White else Color(0xFF9EA5B3),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visibleKinds, key = { it.name }) { kind ->
                                val selected = selectedKind == kind
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedKind = kind },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) Color(0xFFEF232C).copy(alpha = 0.16f) else Color(0xFF1F242E),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Color(0xFFEF232C) else Color(0xFF2B303C)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${kind.origin.label.uppercase()} · ${kind.title}",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = Color(0xFFF3F5F8)
                                            )
                                            Text(
                                                text = kind.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9EA5B3),
                                                maxLines = 1
                                            )
                                        }
                                        if (selected) {
                                            Text(
                                                text = "Selected",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFFEF232C)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = { finish() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", color = Color(0xFF9EA5B3))
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val chosenKind = selectedKind
                                        if (chosenKind != null) {
                                            LauncherWidgetBindingStore.saveBinding(
                                                applicationContext,
                                                appWidgetId,
                                                chosenKind,
                                                selectedTheme
                                            )
                                        }
                                        if (selectedTheme != LauncherWidgetBindingStore.THEME_ORIGIN) {
                                            prefsRepo.update { it.copy(launcherWidgetTheme = selectedTheme) }
                                        }
                                        WidgetRefresher.refreshAll(applicationContext)
                                        val resultValue = Intent().apply {
                                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                        }
                                        setResult(Activity.RESULT_OK, resultValue)
                                        finish()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFEF232C),
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Apply Widget", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
