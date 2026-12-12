package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.EvoLogoMark
import Com.Evorez.executing.ui.components.ledgerContainer
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalDisplayFontFamily
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EvoLogoMark(Modifier.size(92.dp, 66.dp))
            Spacer(Modifier.height(10.dp))
            Text("EXECUTING", fontFamily = LocalDisplayFontFamily.current, style = MaterialTheme.typography.displaySmall, color = tokens.textPrimary)
            Spacer(Modifier.height(5.dp))
            Text(
                "Your private, offline daily execution ledger.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(22.dp))
            EvoCard {
                Column(Modifier.fillMaxWidth()) {
                Text(
                    "Choose your first page",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                Text(
                    "One choice, no account, no setup wizard. Everything you choose stays editable and deletable.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        busy = true
                        scope.launch { container.repository.seedFullDisciplineTemplate() }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Load Full Discipline Template") }
                Spacer(Modifier.height(8.dp))
                Text(
                    "18 numbered habits (Wake up 5:00 AM is value-capable), the full 5:00 AM–11:15 PM 16-block weekday plan, an editable weekend template, weekly output counters and starter ₹ goals. No sample logs are created.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        busy = true
                        scope.launch { container.repository.startBlankLedger() }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Start with Blank Ledger") }
                Spacer(Modifier.height(8.dp))
                Text(
                    "A completely clean slate: add your own habits, time blocks, counters and goals when you are ready.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "No network permission · no analytics · no ads · your data stays on this device",
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                color = tokens.textSecondary,
            )
        }
        }
    }
}
