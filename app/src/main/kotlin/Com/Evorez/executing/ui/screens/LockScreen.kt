package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.ui.components.EvoLogoMark
import Com.Evorez.executing.ui.theme.LocalLedgerPalette
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import Com.Evorez.executing.ui.theme.LocalDisplayFontFamily

@Composable
fun AppLockScreen(
    onPin: suspend (String) -> Boolean,
    onBiometric: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLedgerPalette.current
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(pin) {
        if (pin.length == 4) {
            val accepted = onPin(pin)
            if (!accepted) {
                error = "Incorrect PIN. Try again or use your device credential."
                pin = ""
            }
        }
    }
    Box(
        modifier = modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            EvoLogoMark(Modifier.size(84.dp, 60.dp))
            Spacer(Modifier.height(8.dp))
            Text("EXECUTING", fontFamily = LocalDisplayFontFamily.current, style = MaterialTheme.typography.displaySmall, color = palette.ink)
            Spacer(Modifier.height(8.dp))
            Text("Ledger locked", style = MaterialTheme.typography.titleLarge, color = palette.ink)
            Spacer(Modifier.height(18.dp))
            Text(
                "●".repeat(pin.length) + "○".repeat(4 - pin.length),
                fontFamily = LocalNumericFontFamily.current,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.ink,
            )
            Spacer(Modifier.height(8.dp))
            if (error.isNotBlank()) {
                Text(error, color = palette.missed, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
            }
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("⌫", "0", " "),
            ).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        Button(
                            onClick = {
                                error = ""
                                when (key) {
                                    "⌫" -> pin = pin.dropLast(1)
                                    " " -> Unit
                                    else -> if (pin.length < 4) pin += key
                                }
                            },
                            enabled = key != " ",
                            modifier = Modifier.weight(1f),
                        ) { Text(key, fontFamily = LocalNumericFontFamily.current) }
                    }
                }
                Spacer(Modifier.height(7.dp))
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBiometric, modifier = Modifier.fillMaxWidth()) {
                Text("Use device credential / biometrics")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "PINs are stored only as a PBKDF2-HMAC-SHA256 hash with a random salt.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
    }
}
