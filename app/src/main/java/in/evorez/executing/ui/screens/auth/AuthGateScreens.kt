package `in`.evorez.executing.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.auth.AuthErrorReason
import `in`.evorez.executing.auth.AuthState
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Shown while the persisted session is being resolved, or while the authenticated workspace
 * is being opened. It is intentionally contentless: never render the dashboard, a profile or
 * any private value before authentication is resolved.
 */
@Composable
fun AuthSplashScreen() {
    val colors = ExecutingTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = executingWordmark("Executing"),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(18.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = colors.accent,
                strokeWidth = 2.dp
            )
        }
    }
}

/**
 * The mandatory account gate. There is no guest option, no "skip" and no way past this screen
 * without a successful Google authentication — [onSignIn] is the only actionable control.
 */
@Composable
fun SignInScreen(
    authState: AuthState,
    isConfigured: Boolean,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val signingIn = authState is AuthState.SigningIn
    val errorState = authState as? AuthState.AuthenticationError

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = executingWordmark("Executing"),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Your private execution workspace",
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "Sign in with Google to continue",
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Executing needs a Google account so your habits, journal and " +
                        "backups stay yours alone. One account can be active at a time, and " +
                        "you stay signed in on this device until you sign out.",
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onSignIn,
            enabled = !signingIn && isConfigured,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(ExecutingRadii.pill),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            if (signingIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colors.onAccent,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.height(0.dp))
                Text(text = "  Signing in…")
            } else {
                Text(text = "Continue with Google")
            }
        }

        if (!isConfigured) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "This build has no Google OAuth client id configured. Sign-in is " +
                    "unavailable until it is added — the app will not fall back to guest mode.",
                color = colors.warning,
                textAlign = TextAlign.Center
            )
        }

        if (errorState != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = errorState.message,
                color = colors.danger,
                textAlign = TextAlign.Center
            )
            if (errorState.reason != AuthErrorReason.CANCELLED) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onSignIn) {
                    Text(text = "Try again", color = colors.accent)
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "Your data stays on this device. Backups are yours; nothing is uploaded " +
                "to our servers.",
            color = colors.textTertiary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Compact confirmation used by the single sign-out action in Settings.
 */
@Composable
fun SignOutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(text = "Sign out of Executing?") },
        text = {
            Text(
                text = "Your local data remains protected on this device and is restored when " +
                    "you sign back in with the same Google account. You will need to sign in " +
                    "again to access it."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Sign Out", color = colors.danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = colors.textSecondary)
            }
        }
    )
}

/**
 * Settings row for the one and only sign-out action. Kept here so the confirmation dialog and
 * the action cannot drift apart.
 */
@Composable
fun SettingsSignOutRow(
    accountLabel: String?,
    onSignOut: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var showConfirmation by remember { mutableStateOf(false) }

    Column {
        if (!accountLabel.isNullOrBlank()) {
            Text(
                text = "Signed in as $accountLabel",
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
        TextButton(
            onClick = { showConfirmation = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Sign Out", color = colors.danger)
        }
    }

    if (showConfirmation) {
        SignOutConfirmationDialog(
            onConfirm = {
                showConfirmation = false
                onSignOut()
            },
            onDismiss = { showConfirmation = false }
        )
    }
}
