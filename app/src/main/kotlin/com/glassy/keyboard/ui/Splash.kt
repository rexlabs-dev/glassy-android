package com.glassy.keyboard.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassy.keyboard.core.ActivationStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The app: a welcome animation first (when [showSplash]), then the main screen. The main screen
 * is built while the welcome text is still playing, so it is ready when the welcome fades out.
 */
@Composable
fun AppRoot(status: ActivationStatus, showSplash: Boolean) {
    // Saved, so turning the phone does not play the welcome again.
    var splash by rememberSaveable { mutableStateOf(showSplash) }
    var mainReady by rememberSaveable { mutableStateOf(!showSplash) }
    val dark = isSystemInDarkTheme()
    Box(Modifier.fillMaxSize()) {
        if (mainReady) AppScreen(status)
        if (splash) {
            CompositionLocalProvider(LocalGlass provides glassColors(dark)) {
                SplashScreen(onMainReady = { mainReady = true }, onDone = { splash = false })
            }
        }
    }
}

private const val WELCOME = "WELCOME"

/** The icon pops up and rings of glass spread out, then WELCOME rises letter by letter. */
@Composable
fun SplashScreen(onMainReady: () -> Unit, onDone: () -> Unit) {
    val glass = LocalGlass.current
    val pop = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val second = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 120f)) }
        launch {
            delay(150)
            ring.animateTo(1f, tween(1400, easing = LinearEasing))
        }
        launch {
            delay(1250)
            second.animateTo(1f, tween(500))
        }
        // Build the main screen while the text plays, then fade the welcome out.
        delay(900)
        onMainReady()
        delay(1500)
        exit.animateTo(1f, tween(500))
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exit.value
                scaleX = 1f + 0.1f * exit.value
                scaleY = 1f + 0.1f * exit.value
            }
            .drawBehind { drawGlassBackdrop(glass) }
            // The screen below must not react to touches while the welcome is showing.
            .pointerInput(Unit) {},
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f - 40.dp.toPx())
            // Glow behind the icon, and two rings of glass that spread and fade.
            drawCircle(
                Brush.radialGradient(
                    listOf(glass.accent.copy(alpha = 0.45f * pop.value.coerceIn(0f, 1f)), Color.Transparent),
                    center = center,
                    radius = 190.dp.toPx(),
                ),
                radius = 190.dp.toPx(),
                center = center,
            )
            for (delayed in listOf(0f, 0.28f)) {
                val t = ((ring.value - delayed) / (1f - delayed)).coerceIn(0f, 1f)
                if (t > 0f && t < 1f) {
                    drawCircle(
                        glass.edgeTop.copy(alpha = (1f - t) * 0.7f),
                        radius = (60f + 150f * t).dp.toPx(),
                        center = center,
                        style = Stroke(width = (2f * (1f - t) + 0.5f).dp.toPx()),
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    rotationZ = (1f - pop.value.coerceIn(0f, 1f)) * -14f
                    alpha = (pop.value * 4f).coerceIn(0f, 1f)
                },
            ) { GlassLogo(124.dp) }
            Spacer(Modifier.height(36.dp))
            Row(
                Modifier.semantics(mergeDescendants = true) { contentDescription = WELCOME },
                horizontalArrangement = Arrangement.Center,
            ) {
                WELCOME.forEachIndexed { index, letter ->
                    val rise = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        delay(700L + index * 60L)
                        rise.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 260f))
                    }
                    Text(
                        letter.toString(),
                        color = glass.text,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp,
                        modifier = Modifier.graphicsLayer {
                            alpha = rise.value.coerceIn(0f, 1f)
                            translationY = (1f - rise.value) * 28.dp.toPx()
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "to GLASSY KEYBOARD",
                color = glass.dim,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = second.value
                    translationY = (1f - second.value) * 10.dp.toPx()
                },
            )
        }
    }
}
