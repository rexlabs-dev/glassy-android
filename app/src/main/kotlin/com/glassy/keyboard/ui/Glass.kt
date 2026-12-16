package com.glassy.keyboard.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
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

/** The colours the screens are drawn with. */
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
    /** The fill of small controls that sit on a card. */
    val inset: Color = Color.Transparent,
    /** Text on the accent colour. */
    val onAccent: Color = Color.White,
) {
    /** Text for descriptions and captions. */
    val dim: Color get() = text.copy(alpha = 0.62f)
}

/** Plain, flat colours in the style of an iPhone app: grouped white cards on light grey, or dark grey on black. */
fun glassColors(dark: Boolean) = if (dark) {
    GlassColors(
        backdropTop = Color(0xFF000000), backdropBottom = Color(0xFF000000),
        glowA = Color.Transparent, glowB = Color.Transparent,
        fillTop = Color(0xFF1C1C1E), fillBottom = Color(0xFF1C1C1E),
        edgeTop = Color(0x33545458), edgeBottom = Color(0x33545458),
        accent = Color(0xFF0A84FF), text = Color(0xFFFFFFFF), selected = Color(0xFF2C2C2E),
        good = Color(0xFF30D158), warn = Color(0xFFFF9F0A),
        inset = Color(0xFF2C2C2E),
    )
} else {
    GlassColors(
        backdropTop = Color(0xFFF2F2F7), backdropBottom = Color(0xFFF2F2F7),
        glowA = Color.Transparent, glowB = Color.Transparent,
        fillTop = Color(0xFFFFFFFF), fillBottom = Color(0xFFFFFFFF),
        edgeTop = Color(0x333C3C43), edgeBottom = Color(0x333C3C43),
        accent = Color(0xFF007AFF), text = Color(0xFF000000), selected = Color(0xFFE5E5EA),
        good = Color(0xFF34C759), warn = Color(0xFFFF9500),
        inset = Color(0xFFF2F2F7),
    )
}

/**
 * The colours of the keyboard's own liquid glass look, which the preview on the Appearance page draws.
 * The app screens do not use them.
 */
fun keyboardColors(dark: Boolean) = if (dark) {
    GlassColors(
        backdropTop = Color(0xFF10131A), backdropBottom = Color(0xFF0B0D12),
        glowA = Color(0x552A2F3F), glowB = Color(0x00000000),
        fillTop = Color(0x17FFFFFF), fillBottom = Color(0x0AFFFFFF),
        edgeTop = Color(0x26FFFFFF), edgeBottom = Color(0x12FFFFFF),
        accent = Color(0xFFE8B96A), text = Color(0xFFECEEF3), selected = Color(0x1FFFFFFF),
        good = Color(0xFF7CCB9B), warn = Color(0xFFE8B96A),
    )
} else {
    GlassColors(
        backdropTop = Color(0xFFEEF0F4), backdropBottom = Color(0xFFDFE3EA),
        glowA = Color(0x66C9D3E6), glowB = Color(0x00000000),
        fillTop = Color(0x99FFFFFF), fillBottom = Color(0x66FFFFFF),
        edgeTop = Color(0xCCFFFFFF), edgeBottom = Color(0x66FFFFFF),
        accent = Color(0xFF9A6A10), text = Color(0xFF171B26), selected = Color(0xD9FFFFFF),
        good = Color(0xFF2E8B57), warn = Color(0xFF9A6A10),
    )
}

val LocalGlass = staticCompositionLocalOf { glassColors(dark = false) }

/** A flat card: one solid fill, no border and no shine. */
@Composable
fun Modifier.glass(shape: Shape): Modifier {
    val colors = LocalGlass.current
    return clip(shape).background(colors.fillTop)
}

/** A small control sitting on a card: grey when not chosen, the accent colour when chosen. */
@Composable
fun Modifier.chip(shape: Shape, picked: Boolean): Modifier {
    val colors = LocalGlass.current
    val fill by animateColorAsState(if (picked) colors.accent else colors.inset, tween(180), label = "chip")
    return clip(shape).background(fill)
}

/** Translucent glass in the keyboard's own style, used only to draw the keyboard preview. */
@Composable
fun Modifier.keyGlass(shape: Shape, glass: GlassColors): Modifier {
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
        Brush.verticalGradient(listOf(glass.backdropTop, glass.backdropBottom)),
    )
    drawRect(
        Brush.radialGradient(
            listOf(glass.glowA, Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.04f),
            radius = size.width * 0.95f,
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
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .pressScale(source)
            .chip(RoundedCornerShape(12.dp), accent)
            .semantics { if (selected) this.selected = true }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (accent) glass.onAccent else glass.accent,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

/** Line icons, in a 24 by 24 box. Call sites still pass the old emoji, which only names the icon. */
private val ICON_PATHS = mapOf(
    "🖼" to "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M8.5 10a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3z M21 16l-5-5-9 9",
    "💎" to "M12 3l8 4.5v9L12 21l-8-4.5v-9z",
    "🔤" to "M5 19L12 5l7 14 M8 14h8",
    "⌨" to "M5 6h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z M7 10h.01 M11 10h.01 M15 10h.01 M8 14h8",
    "🔔" to "M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z M10 21h4",
    "🎵" to "M4 10v4 M8 7v10 M12 4v16 M16 8v8 M20 11v2",
    "🔊" to "M4 10v4 M8 7v10 M12 4v16 M16 8v8 M20 11v2",
    "📂" to "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
    "🚀" to "M4 7l2 2 3-3 M12 8h8 M4 16l2 2 3-3 M12 17h8",
    "✍" to "M4 20l1-4L16 5l3 3L8 19z M14 7l3 3",
    "💡" to "M9 18h6 M10 21h4 M12 3a6 6 0 0 0-4 10.5c.7.7 1 1.5 1 2.5h6c0-1 .3-1.8 1-2.5A6 6 0 0 0 12 3z",
    "📳" to "M9 4h6a1.5 1.5 0 0 1 1.5 1.5v13A1.5 1.5 0 0 1 15 20H9a1.5 1.5 0 0 1-1.5-1.5v-13A1.5 1.5 0 0 1 9 4z M4 9v6 M20 9v6",
    "🔒" to "M6 11h12a1 1 0 0 1 1 1v7a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1v-7a1 1 0 0 1 1-1z M8 11V8a4 4 0 0 1 8 0v3",
    "🎨" to "M12 3a9 9 0 1 0 0 18c1.4 0 2-1 1.5-2-.6-1.2.2-2.5 1.5-2.5H17a4 4 0 0 0 4-4A9 9 0 0 0 12 3z M7.5 11h.01 M10 7.5h.01 M14.5 7.5h.01",
)

private fun iconKey(icon: String): String {
    val clean = icon.replace("\uFE0F", "")
    return ICON_PATHS.keys.firstOrNull { clean.startsWith(it) } ?: ""
}

/** A thin line icon drawn from a small path, so it matches the text colour and never looks like an emoji. */
@Composable
fun LineIcon(icon: String, tint: Color, size: Dp = 20.dp) {
    val path = remember(icon) {
        ICON_PATHS[iconKey(icon)]?.let { PathParser().parsePathString(it).toPath() }
    }
    if (path == null) {
        Spacer(Modifier.size(size))
        return
    }
    Canvas(Modifier.size(size).clearAndSetSemantics {}) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, tint, style = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** A small rounded tile holding a line icon, used for the rows of a card. */
@Composable
fun IconBubble(icon: String, size: Dp = 40.dp) {
    val glass = LocalGlass.current
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(glass.accent.copy(alpha = 0.12f))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        LineIcon(icon, glass.accent, size * 0.52f)
    }
}

/** The big title at the top of a page: the title and one line saying what the page is for. */
@Composable
fun PageHeader(icon: String, title: Int, subtitle: Int) {
    val glass = LocalGlass.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(title),
            color = glass.text,
            fontSize = 30.sp,
            letterSpacing = (-0.6).sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(subtitle), color = glass.dim, fontSize = 14.sp)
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

/** The app mark: a plain dark tile with a few keys. */
@Composable
fun GlassLogo(size: Dp = 64.dp) {
    Canvas(Modifier.size(size).clearAndSetSemantics {}) {
        val corner = CornerRadius(this.size.width * 0.225f)
        drawRoundRect(Color(0xFF1C1C1E), cornerRadius = corner)
        val pad = this.size.width * 0.2f
        val gap = this.size.width * 0.06f
        val keyW = (this.size.width - 2 * pad - 2 * gap) / 3
        val keyH = (this.size.height - 2 * pad - 2 * gap) / 3
        for (row in 0 until 3) for (col in 0 until 3) {
            if (row == 2 && col == 1) continue
            val wide = row == 2 && col == 0
            drawRoundRect(
                if (row == 2) Color(0xFFE8B96A) else Color(0xFF8D94A6),
                topLeft = Offset(pad + col * (keyW + gap), pad + row * (keyH + gap)),
                size = Size(if (wide) keyW * 2 + gap else keyW, keyH),
                cornerRadius = CornerRadius(keyW * 0.28f),
            )
        }
    }
}
