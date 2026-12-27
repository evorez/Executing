package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.domain.model.AnimationIntensity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.ui.theme.MotionConstraintReason
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.domain.engine.CapabilityPreviewKind
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.ui.components.premium.EditionCompactThumbnail
import `in`.evorez.executing.ui.components.premium.FullScreenEditionPreview
import `in`.evorez.executing.ui.components.premium.PremiumFeatureCard
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import `in`.evorez.executing.ui.navigation.LiquidGlassLiveState
import `in`.evorez.executing.ui.theme.ColorVibrancyEngine
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.isThemeDefaultAccent
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import `in`.evorez.executing.ui.theme.withResetEditionCustomization
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class EditionOptionMeta(
    val edition: AppEdition,
    val title: String,
    val gradientColors: List<Color>,
    val borderColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val lightInk: Boolean
)

@Composable
