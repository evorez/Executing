package com.executing.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.executing.app.core.PresetQuotes
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.theme.LocalAppFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch

@Composable
fun MantraCard(
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
) {
    val settings by container.settings.settings.collectAsState(initial = Settings())
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "LIFE SIMULATION / MANTRA",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(tokens.cardElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { editing = true }
                    .padding(16.dp),
            ) {
                Text(
                    text = "“${settings.quoteText}”",
                    fontFamily = LocalAppFontFamily.current,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap to edit your personal rules / mantra",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                )
            }
        }
    }
    if (editing) {
        var quote by rememberSaveable(settings.quoteText) { mutableStateOf(settings.quoteText) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Edit life simulation") },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = quote,
                        onValueChange = { quote = it },
                        label = { Text("Personal mantra") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Notebook presets", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    PresetQuotes.ALL.forEach { preset ->
                        SmallAction(
                            text = preset,
                            onClick = { quote = preset },
                            tone = PillTone.LAVENDER,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch { container.settings.setQuoteText(quote) }
                    editing = false
                }) { Text("Save mantra") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
        )
    }
}
