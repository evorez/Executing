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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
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
import kotlinx.coroutines.launch

/**
 * Automatically launched by the Android Launcher when placing or tapping-to-configure
 * an EXECUTING homescreen widget. No launcher widget clutter inside the main app settings.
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

        setContent {
            val scope = rememberCoroutineScope()
            var selectedTheme by remember { mutableStateOf("FOLLOW_APP") }

            LaunchedEffect(Unit) {
                selectedTheme = prefsRepo.getSnapshot().launcherWidgetTheme
            }

            val options = remember {
                listOf(
                    "FOLLOW_APP" to "Follow App Theme",
                    "CLASSIC" to "Classic",
                    "VERTEX" to "Vertex",
                    "NEON" to "Neon",
                    "LUMINA" to "Lumina",
                    "MOCHI" to "Mochi (Clay)",
                    "AURA" to "Aura",
                    "VANGUARD" to "Vanguard (Comic)",
                    "IRON_REALM" to "Iron Realm (Fantasy)"
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1014))
                    .systemBarsPadding()
                    .padding(20.dp),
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
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Launcher Widget Style",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF3F5F8)
                        )
                        Text(
                            text = "Choose how this widget looks on your home screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9EA5B3)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            options.forEach { (key, label) ->
                                val selected = selectedTheme.equals(key, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedTheme = key },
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
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = Color(0xFFF3F5F8)
                                        )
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

                        Spacer(modifier = Modifier.height(4.dp))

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
                                        prefsRepo.update { it.copy(launcherWidgetTheme = selectedTheme) }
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
