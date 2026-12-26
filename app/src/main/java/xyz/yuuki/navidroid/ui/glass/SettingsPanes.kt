package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.encode
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.isWide

/** Whether Settings fits as its list beside what's open of it. */
@Composable
fun hasPanes(): Boolean {
    val c = LocalConfiguration.current
    val side = if (!isTablet()) 90 else if (c.screenWidthDp > c.screenHeightDp) 324 else 104
    return isWide() && c.screenWidthDp - side >= 600
}

/** Settings as on an iPad: its list, and beside it the last of [page]'s inner pages. [content] draws a route. */
@Composable
fun SettingsPanes(stack: PageStack, page: Page, content: @Composable (Route) -> Unit) {
    val edges = LocalEdges.current
    val front = LocalFront.current
    val open = page.inner.ifEmpty { listOf(Route.Playback) } // the category, then what was opened from it
    // Narrower where the width is scarce: what's open needs it more.
    val list = edges.start + ((pageWidth() - edges.start) * .42f).coerceIn(260.dp, 300.dp)
    val rest = pageWidth() - list
    // Each category keeps its own place; it all goes with the page.
    val kept = rememberSaveableStateHolder()
    var was by remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        was.drop(1).filter { it !in open }.forEach { kept.removeState(it.encode()) } // a deeper page starts afresh
        was = open
    }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.width(list)) {
            CompositionLocalProvider(
                // A Page of its own, or its title would be the bar's.
                LocalPage provides remember { Page(page.key, Route.Settings) }, LocalBeside provides Beside(open = open.first()),
                LocalEdges provides edges.copy(end = 0.dp), LocalPane provides list,
            ) { kept.SaveableStateProvider("list") { content(Route.Settings) } }
        }
        // Another category fades in over the one there was; a deeper page comes from the side, and goes back to it.
        AnimatedContent(
            open, Modifier.weight(1f).fillMaxHeight().clipToBounds(), contentKey = { it.last() }, label = "settings",
            transitionSpec = {
                val slide = tween<IntOffset>(260)
                val moves = when {
                    targetState.first() != initialState.first() -> fadeIn(tween(180)) togetherWith ExitTransition.KeepUntilTransitionsFinished
                    targetState.size > initialState.size -> slideInHorizontally(slide) { it } togetherWith slideOutHorizontally(slide) { -it / 3 }
                    else -> (slideInHorizontally(slide) { -it / 3 } togetherWith slideOutHorizontally(slide) { it }).apply { targetContentZIndex = -1f }
                }
                moves using null
            },
        ) { shown ->
            val route = shown.last()
            val here = transition.targetState == EnterExitState.Visible
            // The one going is no longer there to go back from: a second tap would leave Settings.
            val beside = remember { Beside(back = if (shown.size > 1) ({ if (stack.pages.lastOrNull()?.inner?.lastOrNull() == route) stack.back() }) else null, from = list) }
            Box(if (here) Modifier else Modifier.clearAndSetSemantics {}) {
                CompositionLocalProvider(
                    LocalPage provides remember { Page("${shown.lastIndex}:${route.encode()}", route) }, LocalBeside provides beside, LocalFront provides (front && here),
                    LocalEdges provides edges.copy(start = 0.dp), LocalPane provides rest,
                ) { kept.SaveableStateProvider(route.encode()) { content(route) } }
            }
        }
    }
}
