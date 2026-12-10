package com.glassy.keyboard.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The colours of the simulated liquid glass look, for light and dark theme. */
@Immutable
class GlassColors(
    val backdropTop: Color,
    val backdropBottom: Color,
    val glowA: Color,
    val glowB: Color,
    val fillTop: Color,
    val fillBottom: Color,
    val edgeTop: Color,
    val edgeBottom: Color,
    val accent: Color,
    val text: Color,
    val selected: Color,
    val good: Color,
    val warn: Color,
) {
    /** Text for descriptions and captions. */
    val dim: Color get() = text.copy(alpha = 0.68f)
}

fun glassColors(dark: Boolean) = if (dark) {
    GlassColors(
        backdropTop = Color(0xFF1B2142), backdropBottom = Color(0xFF2B1A45),
        glowA = Color(0x665B7CFA), glowB = Color(0x55A45BE0),
        fillTop = Color(0x2EFFFFFF), fillBottom = Color(0x0FFFFFFF),
        edgeTop = Color(0x80FFFFFF), edgeBottom = Color(0x1FFFFFFF),
        accent = Color(0xFF9DB0FF), text = Color(0xFFFFFFFF), selected = Color(0x40FFFFFF),
        good = Color(0xFF6EE7A8), warn = Color(0xFFFFC857),
    )
} else {
    GlassColors(
        backdropTop = Color(0xFFD9E4FF), backdropBottom = Color(0xFFE9DAFB),
        glowA = Color(0x99B9C8FF), glowB = Color(0x80E3B9F5),
        fillTop = Color(0xB3FFFFFF), fillBottom = Color(0x66FFFFFF),
        edgeTop = Color(0xF2FFFFFF), edgeBottom = Color(0x66FFFFFF),
        accent = Color(0xFF4F6BED), text = Color(0xFF1B1E33), selected = Color(0x99FFFFFF),
        good = Color(0xFF16A363), warn = Color(0xFFD98A00),
    )
}

val LocalGlass = staticCompositionLocalOf { glassColors(dark = false) }

/** A translucent pane with a bright edge, like the keyboard's glass. */
@Composable
fun Modifier.glass(shape: Shape): Modifier {
    val glass = LocalGlass.current
    val fill = remember(glass) { Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom)) }
    val edge = remember(glass) { Brush.verticalGradient(listOf(glass.edgeTop, glass.edgeBottom)) }
    return clip(shape).background(fill).border(1.dp, edge, shape)
}

/** Gradient with two soft colour glows. It is drawn once and not redrawn while scrolling. */
@Composable
fun GlassBackdrop() {
    val glass = LocalGlass.current
    Box(Modifier.fillMaxSize().drawBehind { drawGlassBackdrop(glass) })
}

fun DrawScope.drawGlassBackdrop(glass: GlassColors) {
    drawRect(
        Brush.linearGradient(
            listOf(glass.backdropTop, glass.backdropBottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
    drawRect(
        Brush.radialGradient(
            listOf(glass.glowA, Color.Transparent),
            center = Offset(size.width * 0.15f, size.height * 0.2f),
            radius = size.width * 0.8f,
        ),
    )
    drawRect(
        Brush.radialGradient(
            listOf(glass.glowB, Color.Transparent),
            center = Offset(size.width * 0.9f, size.height * 0.85f),
            radius = size.width * 0.9f,
        ),
    )
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Boolean = false,
    selected: Boolean = false,
) {
    val glass = LocalGlass.current
    val tint = remember(glass) {
        Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.5f), glass.accent.copy(alpha = 0.25f)))
    }
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(source)
            .glass(RoundedCornerShape(50))
            .then(if (accent) Modifier.background(tint) else Modifier)
            .semantics { if (selected) this.selected = true }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = glass.text, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

/** A round glass badge holding an emoji, used as the icon of a card or a row. */
@Composable
fun IconBubble(icon: String, size: Dp = 40.dp) {
    val glass = LocalGlass.current
    val fill = remember(glass) {
        Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.38f), glass.accent.copy(alpha = 0.14f)))
    }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, glass.edgeTop.copy(alpha = 0.6f), CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, fontSize = (size.value * 0.46f).sp)
    }
}

/** The big title at the top of a page: icon, title and one line saying what the page is for. */
@Composable
fun PageHeader(icon: String, title: Int, subtitle: Int) {
    val glass = LocalGlass.current
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBubble(icon, size = 56.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                stringResource(title),
                color = glass.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(subtitle), color = glass.dim, fontSize = 14.sp)
        }
    }
}

/** A small glass pill with a coloured dot, for a status such as "active keyboard". */
@Composable
fun StatusPill(text: String, dot: Color, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current
    Row(
        modifier.glass(RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        Text(text, color = glass.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** The app mark: a glass tile with a few keys. */
@Composable
fun GlassLogo(size: Dp = 64.dp) {
    val glass = LocalGlass.current
    Canvas(Modifier.size(size).clearAndSetSemantics {}) {
        val corner = CornerRadius(this.size.width * 0.28f)
        drawRoundRect(
            Brush.linearGradient(
                listOf(glass.accent, glass.accent.copy(alpha = 0.55f)),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height),
            ),
            cornerRadius = corner,
        )
        drawRoundRect(Color.White.copy(alpha = 0.55f), cornerRadius = corner, style = Stroke(width = 2.dp.toPx()))
        val pad = this.size.width * 0.2f
        val gap = this.size.width * 0.06f
        val keyW = (this.size.width - 2 * pad - 2 * gap) / 3
        val keyH = (this.size.height - 2 * pad - 2 * gap) / 3
        for (row in 0 until 3) for (col in 0 until 3) {
            if (row == 2 && col == 1) continue
            val wide = row == 2 && col == 0
            drawRoundRect(
                Color.White.copy(alpha = if (row == 2) 0.75f else 0.5f),
                topLeft = Offset(pad + col * (keyW + gap), pad + row * (keyH + gap)),
                size = Size(if (wide) keyW * 2 + gap else keyW, keyH),
                cornerRadius = CornerRadius(keyW * 0.28f),
            )
        }
    }
}
