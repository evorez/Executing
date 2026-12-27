package `in`.evorez.executing.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavBackStackEntry
import `in`.evorez.executing.ui.components.LocalAnimatedVisibilityScope
import `in`.evorez.executing.ui.theme.ExecutingMotion

private const val SUB_SCREEN_DIM_ALPHA = 0.30f

@Composable
internal fun ScreenTransitionContainer(
    scope: AnimatedContentScope,
    entry: NavBackStackEntry,
    activeEntry: NavBackStackEntry?,
    visibleEntries: List<NavBackStackEntry>,
    primaryTabRoutes: Set<String>,
    prevCommittedRoute: String?,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    var hasBeenVisible by rememberSaveable { mutableStateOf(false) }
    val transition = scope.transition

    LaunchedEffect(transition.currentState) {
        if (transition.currentState == EnterExitState.Visible) {
            hasBeenVisible = true
        }
    }

    val activeRoute = activeEntry?.destination?.route
    val isActiveSubScreen = activeRoute != null && activeRoute !in primaryTabRoutes && activeRoute != Routes.ONBOARDING
    val myIndex = visibleEntries.indexOfLast { it.id == entry.id }
    val activeIndex = visibleEntries.indexOfLast { it.id == activeEntry?.id }
    val hasSubScreenAbove = isActiveSubScreen && activeEntry?.id != entry.id &&
        (myIndex < 0 || activeIndex < 0 || myIndex < activeIndex)
    val isReturningFromSubScreen = hasBeenVisible && (
        (activeEntry != null && activeEntry.id != entry.id && isActiveSubScreen) ||
            (prevCommittedRoute != null && prevCommittedRoute !in primaryTabRoutes && prevCommittedRoute != Routes.ONBOARDING)
        )

    val dimAlpha by transition.animateFloat(
        transitionSpec = { ExecutingMotion.iosSlideTween(reduceMotion) },
        label = "subScreenDim"
    ) { state ->
        when (state) {
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> if (hasSubScreenAbove) SUB_SCREEN_DIM_ALPHA else 0f
            EnterExitState.PreEnter -> if (isReturningFromSubScreen) SUB_SCREEN_DIM_ALPHA else 0f
        }
    }

    CompositionLocalProvider(LocalAnimatedVisibilityScope provides scope) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    if (dimAlpha > 0.001f) {
                        drawRect(Color.Black.copy(alpha = dimAlpha))
                    }
                }
        ) {
            content()
        }
    }
}
