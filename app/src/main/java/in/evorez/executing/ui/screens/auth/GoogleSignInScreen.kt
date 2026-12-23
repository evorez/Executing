package `in`.evorez.executing.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.cloud.CloudAccountController
import `in`.evorez.executing.data.cloud.CloudAccountUiState
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.StartupDestination
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingSystemBarsEffect
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun GoogleSignInScreen(
    settings: AppSettings,
    controller: CloudAccountController,
    uiState: CloudAccountUiState,
    onProceedToOnboarding: () -> Unit,
    onProceedToHome: () -> Unit
) {
    val colors = ExecutingTheme.colors
    ExecutingSystemBarsEffect(
        lightStatusBars = !colors.isDark,
        lightNavigationBars = !colors.isDark
    )
    val context = LocalContext.current
    val activityContext = context.findActivityOrSelf()
    val cloud = settings.cloudAccountV1

    LaunchedEffect(uiState.pendingPostAuthNavigation) {
        when (uiState.pendingPostAuthNavigation) {
            StartupDestination.ONBOARDING -> {
                controller.clearPendingNavigation()
                onProceedToOnboarding()
            }
            StartupDestination.HOME -> {
                controller.clearPendingNavigation()
                onProceedToHome()
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = "EXECUTING logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                    )
                }

                Text(
                    text = executingWordmark("EXECUTING"),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )

                Text(
                    text = "Sign in with Google to restore an existing cloud backup automatically or protect your habits, focus, and journal going forward.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                ExecutingCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.CloudQueue, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text(
                                "Private Google Drive app folder only — Executing cannot view your personal Drive files.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text(
                                "Works offline after sign-in. Zero ads, analytics, or third-party tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                        Text(
                            text = uiState.busyLabel.ifBlank { "Please wait..." },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                if (!uiState.statusMessage.isNullOrBlank()) {
                    Text(
                        text = uiState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                if (!uiState.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = colors.danger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(ExecutingRadii.md),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (cloud.isSignedIn) {
                    Text(
                        text = "Signed in as ${cloud.signedInEmail}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                    Button(
                        enabled = !uiState.isBusy,
                        onClick = { controller.requestDriveAuthorizationAndDiscover(activityContext) },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check / Connect Drive Backup")
                    }
                    OutlinedButton(
                        enabled = !uiState.isBusy,
                        onClick = { controller.continueLocalSignedInWithoutDrive() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text("Continue Locally Without Drive")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = !uiState.isBusy,
                            onClick = {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                controller.signInWithGoogle(activityContext, forceAccountChooser = true)
                            }
                        ) {
                            Text("Switch Account", color = colors.textSecondary)
                        }
                        TextButton(
                            enabled = !uiState.isBusy,
                            onClick = { controller.signOut() }
                        ) {
                            Text("Sign Out", color = colors.textSecondary)
                        }
                    }
                } else {
                    OfficialGoogleSignInButton(
                        enabled = !uiState.isBusy && uiState.isOAuthConfigured,
                        isDarkTheme = colors.isDark,
                        onClick = {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            controller.signInWithGoogle(activityContext, forceAccountChooser = false)
                        }
                    )

                    if (uiState.isOAuthConfigured && uiState.isRetryableError) {
                        OutlinedButton(
                            enabled = !uiState.isBusy,
                            onClick = {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                controller.signInWithGoogle(activityContext, forceAccountChooser = true)
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text("Choose Different Google Account")
                        }
                    }

                    if (!uiState.isOAuthConfigured) {
                        if (uiState.allowUnconfiguredDevBypass) {
                            Text(
                                text = "Developer build notice: Google OAuth Web Client ID is not configured yet (see GOOGLE_AUTH_SETUP.md).",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                enabled = !uiState.isBusy,
                                onClick = { controller.bypassUnconfiguredAuthForDev() },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Continue (Unconfigured Dev Build)")
                            }
                        } else {
                            Text(
                                text = "Google Sign-In is not configured in this build yet. Add the Web OAuth Client ID (see GOOGLE_AUTH_SETUP.md).",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.danger,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialGoogleSignInButton(
    enabled: Boolean,
    isDarkTheme: Boolean,
    label: String = "Sign in with Google",
    onClick: () -> Unit
) {
    val containerColor = if (isDarkTheme) Color(0xFF131314) else Color(0xFFFFFFFF)
    val contentColor = if (isDarkTheme) Color(0xFFE3E3E3) else Color(0xFF1F1F1F)
    val borderColor = if (isDarkTheme) Color(0xFF8E918F) else Color(0xFF747775)

    Button(
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.55f),
            disabledContentColor = contentColor.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, borderColor.copy(alpha = if (enabled) 0.7f else 0.35f)),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        GoogleLogoGlyph(modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = contentColor
        )
    }
}

@Composable
private fun GoogleLogoGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue right arc + horizontal bar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

tailrec fun Context.findActivityOrSelf(): Context = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrSelf()
    else -> this
}
