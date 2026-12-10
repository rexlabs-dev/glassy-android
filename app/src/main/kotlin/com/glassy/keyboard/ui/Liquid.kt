package com.glassy.keyboard.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Squeezes the element a little while it is pressed and lets it spring back, like a drop of liquid. */
@Composable
fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = 0.93f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "press",
    )
    // Read inside the layer so that only drawing, not the whole screen, is redone on each frame.
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * A switch whose round thumb stretches into a pill while it moves: the front edge runs ahead
 * and the back edge follows a moment later.
 */
@Composable
fun LiquidSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val glass = LocalGlass.current
    val target = if (checked) 1f else 0f
    val front = remember { Animatable(target) }
    val back = remember { Animatable(target) }
    LaunchedEffect(checked) {
        launch { front.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 650f)) }
        launch { back.animateTo(target, spring(dampingRatio = 0.8f, stiffness = 170f)) }
    }
    val source = remember { MutableInteractionSource() }
    Canvas(
        Modifier
            .size(width = 56.dp, height = 32.dp)
            .pressScale(source, 0.94f)
            .toggleable(value = checked, interactionSource = source, indication = null, role = Role.Switch, onValueChange = onChange),
    ) {
        val inset = 3.dp.toPx()
        val thumb = size.height - 2 * inset
        val travel = size.width - thumb - 2 * inset
        val on = front.value.coerceIn(0f, 1f)
        val corner = CornerRadius(size.height / 2)
        drawRoundRect(lerp(glass.text.copy(alpha = 0.14f), glass.accent, on), cornerRadius = corner)
        drawRoundRect(
            lerp(glass.text.copy(alpha = 0.45f), glass.accent, on),
            cornerRadius = corner,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        val a = minOf(front.value, back.value)
        val b = maxOf(front.value, back.value)
        val left = inset + a * travel
        val right = inset + thumb + b * travel
        // A soft shadow, then the white bead itself.
        drawRoundRect(
            Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(left, inset + 1.5.dp.toPx()),
            size = Size(right - left, thumb),
            cornerRadius = CornerRadius(thumb / 2),
        )
        drawRoundRect(
            Color.White,
            topLeft = Offset(left, inset),
            size = Size(right - left, thumb),
            cornerRadius = CornerRadius(thumb / 2),
        )
    }
}

/**
 * The floating glass bar with a jelly indicator under the chosen tab. The indicator is two edges on
 * springs: the edge it moves toward runs fast and overshoots, the other edge lags behind, so it
 * stretches while moving, gets thinner, then wobbles and settles like jelly. It follows the chosen tab,
 * not the page animation, so it stays smooth even if the pages are busy.
 */
@Composable
fun LiquidNavBar(
    position: () -> Float,
    selected: Int,
    items: List<Pair<String, String>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlass.current
    val shape = RoundedCornerShape(32.dp)
    val left = remember { Animatable(selected.toFloat()) }
    val right = remember { Animatable(selected + 1f) }
    LaunchedEffect(selected) {
        val movingRight = selected + 1f > right.value
        val fast = spring<Float>(dampingRatio = 0.42f, stiffness = 420f)
        val slow = spring<Float>(dampingRatio = 0.5f, stiffness = 150f)
        launch { left.animateTo(selected.toFloat(), if (movingRight) slow else fast) }
        launch { right.animateTo(selected + 1f, if (movingRight) fast else slow) }
    }
    Box(modifier) {
        // A mostly solid base under the glass, so the cards scrolling behind do not show through the text.
        Box(
            Modifier
                .matchParentSize()
                .background(glass.backdropBottom.copy(alpha = 0.92f), shape)
                .glass(shape),
        )
        Box(Modifier.fillMaxWidth().padding(6.dp)) {
            Canvas(Modifier.matchParentSize()) {
                val tab = size.width / items.size
                val l = left.value
                val r = right.value
                val width = (r - l).coerceAtLeast(0.3f) * tab
                // Longer than a normal tab means it is stretched: make it thinner, like squeezed jelly.
                val stretch = ((r - l) - 1f).coerceIn(0f, 1.5f)
                val height = size.height * (1f - 0.16f * minOf(1f, stretch))
                val top = (size.height - height) / 2f
                drawRoundRect(
                    glass.selected,
                    topLeft = Offset(l * tab, top),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(height / 2),
                )
                drawRoundRect(
                    glass.edgeTop.copy(alpha = 0.6f),
                    topLeft = Offset(l * tab, top),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(height / 2),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            Row(Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, (label, icon) ->
                    val source = remember { MutableInteractionSource() }
                    // How much of this tab the lens covers, from 0 to 1.
                    val cover by remember {
                        derivedStateOf {
                            (minOf(index + 1f, right.value) - maxOf(index.toFloat(), left.value)).coerceIn(0f, 1f)
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .pressScale(source, 0.9f)
                            .graphicsLayer {
                                val scale = 1f + 0.18f * cover
                                scaleX = scale
                                scaleY = scale
                                // The icon hops up a little when the jelly arrives under it.
                                translationY = -3.dp.toPx() * cover
                            }
                            .semantics { this.selected = index == selected }
                            .clickable(interactionSource = source, indication = null, role = Role.Tab) { onSelect(index) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // The icon is decoration; the label is what is read out and found by tests.
                        Text(icon, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {})
                        Text(
                            label,
                            color = lerp(glass.text, glass.accent, cover),
                            fontSize = 12.sp,
                            fontWeight = if (cover > 0.5f) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
