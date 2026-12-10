package com.glassy.keyboard.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glassy.keyboard.R
import com.glassy.keyboard.core.ActivationStatus
import com.glassy.keyboard.settings.KeyboardSettings
import com.glassy.keyboard.settings.SettingsStore
import kotlinx.coroutines.launch

private val TABS = listOf(
    R.string.nav_test to "⌨️",
    R.string.nav_sound to "🔊",
    R.string.nav_look to "🎨",
)

// Room kept at the bottom of every page so the last card can scroll above the floating bar.
private val NAV_SPACE = 96.dp

/** The app: a glass backdrop, three pages that slide, and a floating glass bar to choose them. */
@Composable
fun AppScreen(status: ActivationStatus) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val saved by store.flow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { TABS.size }
    val change: ((KeyboardSettings) -> KeyboardSettings) -> Unit = { edit -> scope.launch { store.update(edit) } }

    val dark = isSystemInDarkTheme()
    val glass = remember(dark) { glassColors(dark) }
    val scheme = remember(dark) {
        if (dark) {
            darkColorScheme(primary = glass.accent, onSurface = glass.text, onSurfaceVariant = glass.text.copy(alpha = 0.7f))
        } else {
            lightColorScheme(primary = glass.accent, onSurface = glass.text, onSurfaceVariant = glass.text.copy(alpha = 0.7f))
        }
    }
    val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val labels = TABS.map { (label, icon) -> stringResource(label) to icon }

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalGlass provides glass, LocalContentColor provides glass.text) {
            Box(Modifier.fillMaxSize()) {
                GlassBackdrop()
                // All three pages are prepared ahead of time, so nothing is built while one slides in.
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize().statusBarsPadding(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp + NAV_SPACE + navigation),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val settings = saved
                        when (page) {
                            0 -> TestTab(status, settings, change)
                            1 -> if (settings != null) SoundTab(settings, change)
                            else -> if (settings != null) LookTab(settings, change)
                        }
                    }
                }
                LiquidNavBar(
                    // The lens follows the pages while they slide, by hand or by a tap.
                    position = { pager.currentPage + pager.currentPageOffsetFraction },
                    // targetPage changes at once when a button is tapped or a swipe is released.
                    selected = pager.targetPage,
                    items = labels,
                    onSelect = { index ->
                        scope.launch {
                            pager.animateScrollToPage(index, animationSpec = tween(560, easing = FastOutSlowInEasing))
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = navigation + 12.dp),
                )
            }
        }
    }
}
