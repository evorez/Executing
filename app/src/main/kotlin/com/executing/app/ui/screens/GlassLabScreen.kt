package com.executing.app.ui.screens

import android.content.Context
import android.graphics.RuntimeShader
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.glass.GlassBackdropHost
import com.executing.app.ui.glass.GlassEngineMode
import com.executing.app.ui.glass.FrameTimeSummary
import com.executing.app.ui.glass.formatFrameMillis
import com.executing.app.ui.glass.l2Glass
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.glass.resolveGlassEngineStatus
import com.executing.app.ui.glass.summarizeFrameTimes
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.ExecutingTokens
import com.executing.app.ui.theme.GlassTokens
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class SpecimenMode {
    BLUR,
    SATURATED,
    LENS,
}

/**
 * Hidden native rendering lab. It deliberately uses the same backdrop host and glass
 * modifiers as the app, so the tests expose the real path instead of a mock preview.
 */
@Composable
fun GlassLabScreen(
    settings: UiSettings,
    effectiveGlassQuality: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val context = LocalContext.current
    val hardware = rememberHardwareAccelerated()
    val batterySaver = remember(context) {
        runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode
        }.getOrDefault(false)
    }
    val animatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val refreshRate = remember(context) {
        if (Build.VERSION.SDK_INT >= 30) {
            runCatching { context.display?.refreshRate }.getOrNull()
        } else {
            null
        }
    }
    val shaderProbe = remember {
        if (Build.VERSION.SDK_INT >= 33) probeRuntimeShader() else false
    }
    val ledgerHealth by rememberLedgerHealth()
    val engine = resolveGlassEngineStatus(
        requestedQuality = settings.glassQuality,
        effectiveQuality = effectiveGlassQuality,
        sdkInt = Build.VERSION.SDK_INT,
        hardwareAccelerated = hardware,
        batterySaver = batterySaver,
        // P1 intentionally has no pill lens; P2 flips this only after the lens ships.
        lensEnabled = false,
    )
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = EvoTokens.ScreenPadding)
            .padding(
                top = EvoTokens.Space8,
                bottom = EvoTokens.ScrollEndClearance + EvoTokens.Space24,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(LucideIcons.ChevronLeft, contentDescription = "Back to Appearance", tint = tokens.textPrimary)
            }
            Column {
                Text(
                    "Glass lab",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                )
                Text(
                    "Native rendering diagnostics · no mock blur",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                )
            }
        }

        LabSection("Active engine") {
            LabValue("Mode", engine.mode, emphasize = true)
            LabValue("Reason", engine.reason)
            LabValue("Requested", GlassQuality.label(settings.glassQuality))
            LabValue("Effective", GlassQuality.label(effectiveGlassQuality))
            LabValue("Renderer", "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
            LabValue("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
            LabValue("Hardware canvas", if (hardware) "Yes" else "No")
            LabValue("Display", refreshRate?.let { "${it.toInt()} Hz" } ?: "Unknown")
        }

        LabSection("Capabilities") {
            CapabilityRow("RenderEffect blur", Build.VERSION.SDK_INT >= 31, "API 31+")
            CapabilityRow("Hardware acceleration", hardware, "Required for backdrop capture")
            CapabilityRow("AGSL RuntimeShader", shaderProbe, "API 33+")
            CapabilityRow(
                "App backdrop capture",
                hardware && Build.VERSION.SDK_INT >= 31 && effectiveGlassQuality == GlassQuality.FULL,
                "FULL quality + hardware + API 31+",
            )
            CapabilityRow("Battery saver", !batterySaver, if (batterySaver) "On" else "Off")
            LabValue("Animator scale", "${animatorScale}×")
            LabValue(
                "Reduced transparency",
                "No public Android API; not silently assumed",
            )
            LabValue("Backdrop layer budget", "4 max · lab uses 3 + optional header")
            Text(
                "The specimens force the native FULL path so hardware can be tested even when your saved app setting is Lite. Active engine above reports the app’s real setting.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
        }

        LabSection("Ledger safety · read only") {
            if (ledgerHealth == null) {
                Text(
                    "Reading the existing Room file…",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                )
            } else {
                val health = ledgerHealth!!
                LabValue("Package / store", "com.executing.app · executing_ledger.db")
                LabValue("Room file", if (health.exists) "Present · ${health.sizeBytes / 1024} KB incl. WAL" else "Missing")
                LabValue("Rows", "${health.habits} habits · ${health.logs} logs · ${health.notes} notes")
                LabValue("Planner rows", "${health.blocks} daily · ${health.templates} templates")
                LabValue("Drink water rows", "${health.drinkWaterRows} exact · ${health.drinkWaterAnyRows} incl. template")
                LabValue("Mood notes · Dec 9/10", "${health.moodDays} / 2")
                LabValue("HY 08:00 rows", health.hyBlocks.toString())
                Text(
                    "This diagnostic only reads Room. It never seeds, resets, repairs or deletes a row. Counts include archived habits and templates so a UI filter cannot masquerade as data loss.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                )
            }
        }

        LabSection("Backdrop blur") {
            Text(
                "Watch the hard stripe edges inside the pill. In the plain test the only operations are an 18dp blur over a live capture — no saturation, tint, rim, grain, or lens.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
            var saturated by rememberSaveable { mutableStateOf(false) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { saturated = false },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(if (!saturated) "● Plain blur" else "Plain blur") }
                OutlinedButton(
                    onClick = { saturated = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(if (saturated) "● Blur + saturation" else "Blur + saturation") }
            }
            GlassSpecimen(
                mode = if (saturated) SpecimenMode.SATURATED else SpecimenMode.BLUR,
                blurRadiusDp = 18f,
                saturation = if (saturated) 1.7f else 1f,
                refraction = 0f,
            )
            Text(
                if (saturated) {
                    "Expected: same blurred edges with stronger colour separation (saturation 1.7)."
                } else {
                    "Expected: hard stripe edges become soft. If this pill stays sharp on your phone, STOP and report — the native blur path is not working."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        }

        LabSection("AGSL lens refraction") {
            Text(
                "Convex displacement at the pill bezel with subtle channel separation. This is a capability test only; the production lens arrives in P2.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
            GlassSpecimen(
                mode = SpecimenMode.LENS,
                blurRadiusDp = 18f,
                saturation = 1.65f,
                refraction = settings.refraction.coerceIn(0f, 1f),
            )
            Text(
                if (Build.VERSION.SDK_INT >= 33 && shaderProbe) {
                    "Expected: edge stripes bend inward while the centre stays comparatively calm."
                } else {
                    "AGSL is unavailable on this Android/API. This pane honestly falls back instead of claiming refraction."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        }

        LabSection("Active-pill scroll frame times") {
            Text(
                "Runs a five-second automatic scroll with the same floating pill over moving text. Frame intervals include app + glass compositing; report the p50/p95 shown on your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
            ScrollFrameSpecimen()
        }

        Text(
            "Step 0 root cause fixed in this build: GlassBackdropHost now records the real content node. Previously it recorded an empty sibling, so every pill sampled transparency and sharp screen content remained visible. The database also no longer uses destructive migration fallback.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
    }
}

@Composable
private fun GlassSpecimen(
    mode: SpecimenMode,
    blurRadiusDp: Float,
    saturation: Float,
    refraction: Float,
) {
    val base = LocalExecutingTokens.current
    val tokens = remember(base, blurRadiusDp, saturation, refraction) {
        base.copy(
            glass = GlassTokens(
                requestedQuality = GlassQuality.FULL,
                effectiveQuality = GlassQuality.FULL,
                blurRadiusDp = blurRadiusDp,
                // Isolate blur/saturation/lens: decoration belongs to the production
                // pill, not to a capability test.
                tintAlpha = 0f,
                rimBrightness = 0f,
                refraction = refraction,
                saturation = saturation,
                noise = 0f,
                isTranslucent = true,
            ),
        )
    }
    val shape = RoundedCornerShape(20.dp)
    GlassBackdropHost(
        captureEnabled = true,
        modifier = Modifier
            .fillMaxWidth()
            .height(178.dp)
            .clip(shape),
        content = {
            Canvas(Modifier.fillMaxSize()) { drawStripes(mode) }
        },
        floating = {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .l3Glass(
                        CircleShape,
                        tokens = tokens,
                        lens = mode == SpecimenMode.LENS,
                    ),
            )
        },
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStripes(mode: SpecimenMode) {
    val stripeWidth = 12.dp.toPx()
    val grey = listOf(EvoTokens.SpecimenGreyLight, EvoTokens.SpecimenGreyDark)
    val colour = listOf(
        EvoTokens.SpecimenRed,
        EvoTokens.SpecimenTeal,
        EvoTokens.SpecimenYellow,
        EvoTokens.SpecimenIndigo,
        EvoTokens.SpecimenGreen,
        EvoTokens.SpecimenPink,
    )
    drawRect(color = if (mode == SpecimenMode.BLUR) grey[1] else EvoTokens.SpecimenGreyDark)
    var x = 0f
    var index = 0
    while (x < size.width) {
        val palette = if (mode == SpecimenMode.BLUR) grey else colour
        drawRect(
            color = palette[index % palette.size],
            topLeft = Offset(x, 0f),
            size = Size(stripeWidth, size.height),
        )
        x += stripeWidth
        index++
    }
}

@Composable
private fun ScrollFrameSpecimen() {
    val tokens = LocalExecutingTokens.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val samples = remember { mutableListOf<Long>() }
    var run by remember { mutableStateOf(0) }
    var sampling by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<FrameTimeSummary?>(null) }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        sampling = true
        summary = null
        samples.clear()
        // Warm layout, font caches and the first scroll before collecting.
        delay(350)
        val frameJob = launch {
            var previous = 0L
            while (isActive) {
                withFrameNanos { now ->
                    if (previous != 0L) samples += now - previous
                    previous = now
                }
            }
        }
        val scrollJob = launch {
            while (isActive && scroll.maxValue == 0) delay(40)
            while (isActive) {
                scroll.animateScrollTo(
                    value = scroll.maxValue,
                    animationSpec = tween(durationMillis = 900, easing = LinearEasing),
                )
                scroll.animateScrollTo(
                    value = 0,
                    animationSpec = tween(durationMillis = 900, easing = LinearEasing),
                )
            }
        }
        delay(5_000)
        frameJob.cancel()
        scrollJob.cancel()
        summary = summarizeFrameTimes(samples)
        sampling = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassBackdropHost(
            captureEnabled = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(208.dp)
                .clip(RoundedCornerShape(20.dp)),
            content = {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    repeat(34) { index ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .background(if (index % 2 == 0) EvoTokens.SpecimenRowDark else EvoTokens.SpecimenRowLight)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "SCROLL ROW ${index + 1} · moving content beneath the active pill",
                                color = if (index % 2 == 0) EvoTokens.SpecimenTextDark else EvoTokens.SpecimenGreyDark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            },
            floating = {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                        .l3Glass(CircleShape, tokens = tokens, lens = false),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "ACTIVE PILL",
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { run += 1 },
                enabled = !sampling,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(if (sampling) "Sampling…" else "Run 5 s scroll test") }
            Spacer(Modifier.weight(1f))
            val result = summary
            if (result != null) {
                Text(
                    "p50 ${formatFrameMillis(result.p50Millis)} · p95 ${formatFrameMillis(result.p95Millis)}",
                    fontFamily = NumericFont,
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (summary != null) {
            Text(
                "${summary!!.count} frames · target p95 below 20 ms for a 60 fps-class budget",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
        }
    }
}

private data class LedgerHealth(
    val exists: Boolean,
    val sizeBytes: Long,
    val habits: Int,
    val logs: Int,
    val notes: Int,
    val blocks: Int,
    val templates: Int,
    val drinkWaterRows: Int,
    val drinkWaterAnyRows: Int,
    val moodDays: Int,
    val hyBlocks: Int,
)

@Composable
private fun rememberLedgerHealth(): androidx.compose.runtime.State<LedgerHealth?> {
    val container = ledgerContainer()
    val context = LocalContext.current
    return produceState<LedgerHealth?>(initialValue = null, container) {
        value = withContext(Dispatchers.IO) {
            val dao = container.database.dao()
            val habits = dao.allHabits()
            val notes = dao.allNotes()
            val dailyBlocks = dao.allTimeBlocks()
            val templates = dao.allTemplates()
            val year = LocalDate.now().year
            val requestedMoodDays = setOf(
                LocalDate.of(year, 12, 9).toEpochDay(),
                LocalDate.of(year, 12, 10).toEpochDay(),
            )
            val database = context.getDatabasePath("executing_ledger.db")
            LedgerHealth(
                exists = database.exists(),
                sizeBytes = listOf(
                    database,
                    java.io.File(database.path + "-wal"),
                    java.io.File(database.path + "-shm"),
                ).filter { it.exists() }.sumOf { it.length() },
                habits = habits.size,
                logs = dao.allHabitLogs().size,
                notes = notes.size,
                blocks = dailyBlocks.size,
                templates = templates.size,
                drinkWaterRows = habits.count { habit ->
                    habit.title.trim().equals("Drink water", ignoreCase = true)
                },
                drinkWaterAnyRows = habits.count { habit ->
                    habit.title.startsWith("Drink Water", ignoreCase = true)
                },
                moodDays = notes.count { note ->
                    note.epochDay in requestedMoodDays && note.moodScore != null
                },
                hyBlocks = dailyBlocks.count { block ->
                    block.title.contains("HY", ignoreCase = true) && block.startTime == "08:00"
                } + templates.count { block ->
                    block.title.contains("HY", ignoreCase = true) && block.startTime == "08:00"
                },
            )
        }
    }
}

@Composable
private fun LabSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .l2Glass(RoundedCornerShape(tokens.radii.medium))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textPrimary,
        )
        content()
    }
}

@Composable
private fun LabValue(label: String, value: String, emphasize: Boolean = false) {
    val tokens = LocalExecutingTokens.current
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        Text(
            value,
            modifier = Modifier.weight(0.58f),
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            color = if (emphasize) {
                when (value) {
                    GlassEngineMode.FULL -> tokens.success
                    GlassEngineMode.BLUR -> tokens.textPrimary
                    else -> tokens.warning
                }
            } else {
                tokens.textSecondary
            },
        )
    }
}

@Composable
private fun CapabilityRow(label: String, supported: Boolean, detail: String) {
    val tokens = LocalExecutingTokens.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )
        Text(
            if (supported) "YES" else "NO",
            fontFamily = NumericFont,
            style = MaterialTheme.typography.labelMedium,
            color = if (supported) tokens.success else tokens.warning,
        )
        Spacer(Modifier.padding(horizontal = 5.dp))
        Text(
            detail,
            modifier = Modifier.weight(1.15f),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
    }
}

@Composable
private fun rememberHardwareAccelerated(): Boolean {
    val view = LocalView.current
    var hardware by remember(view) { mutableStateOf(view.isHardwareAccelerated) }
    DisposableEffect(view) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            hardware = view.isHardwareAccelerated
        }
        view.addOnLayoutChangeListener(listener)
        hardware = view.isHardwareAccelerated
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }
    return hardware
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun probeRuntimeShader(): Boolean = runCatching {
    RuntimeShader(
        """
        uniform shader content;
half4 main(float2 coord) {
            return content.eval(coord);
        }
        """.trimIndent(),
    )
}.isSuccess