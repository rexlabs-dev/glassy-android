package com.glassy.keyboard.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Makes the element a little smaller while it is pressed, a quick and quiet sign that the tap landed. */
@Composable
fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = 0.97f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) pressedScale else 1f, tween(110), label = "press")
    // Read inside the layer so that only drawing, not the whole screen, is redone on each frame.
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * The bar of pages at the bottom, like the tab bar of an iPhone app: a solid bar with a thin line on
 * top, and an icon with a label for each page. The chosen page is in the accent colour.
 */
@Composable
fun TabBar(
    selected: Int,
    items: List<Pair<String, String>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlass.current
    // The colour runs under the system navigation area too, so nothing shows through there.
    Column(modifier.background(glass.fillTop).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(glass.edgeTop))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            items.forEachIndexed { index, (label, icon) ->
                val on = index == selected
                val color = if (on) glass.accent else glass.dim
                Column(
                    Modifier
                        .weight(1f)
                        .semantics { this.selected = on }
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(index) }
                        .padding(top = 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The icon is decoration; the label is what is read out and found by tests.
                    LineIcon(icon, color, 24.dp)
                    Text(label, color = color, fontSize = 11.sp)
                }
            }
        }
    }
}
