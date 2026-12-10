package com.glassy.keyboard.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import com.glassy.keyboard.core.Colors
import com.glassy.keyboard.core.KeyShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glassy.keyboard.R
import com.glassy.keyboard.core.FontLimits
import com.glassy.keyboard.settings.KeyFont
import com.glassy.keyboard.settings.KeyboardSettings
import com.glassy.keyboard.settings.Wallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LookTab(settings: KeyboardSettings, change: ((KeyboardSettings) -> KeyboardSettings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photoFailed by remember { mutableStateOf(false) }
    // Changes when the photo or the imported font is replaced, so the preview reloads it.
    var refresh by remember { mutableIntStateOf(0) }
    // A picked photo waits here until the user has chosen the part to use.
    var pending by remember { mutableStateOf<Bitmap?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val picture = withContext(Dispatchers.IO) { Wallpaper.decodePicked(context, uri) }
                pending = picture
                photoFailed = picture == null
            }
        }
    }
    pending?.let { picture ->
        CropDialog(
            picture,
            onCancel = { pending = null },
            onDone = { part ->
                pending = null
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { Wallpaper.saveCropped(context, picture, part) }
                    if (ok) {
                        refresh++
                        change { it.copy(wallpaper = true) }
                    }
                    photoFailed = !ok
                }
            },
        )
    }

    var hasCustomFont by remember { mutableStateOf(KeyFont.hasCustom(context)) }
    var fontFailed by remember { mutableStateOf(false) }
    var browserMissing by remember { mutableStateOf(false) }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { KeyFont.import(context, uri) }
                hasCustomFont = KeyFont.hasCustom(context)
                if (ok) {
                    refresh++
                    change { it.copy(fontStyle = KeyFont.CUSTOM) }
                }
                fontFailed = !ok
            }
        }
    }

    PageHeader("🎨", R.string.look_title, R.string.look_subtitle)
    KeyboardPreview(settings, refresh)

    Section(R.string.settings_wallpaper, icon = "🖼️", caption = if (settings.wallpaper) R.string.wallpaper_photo else R.string.wallpaper_glass) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                stringResource(R.string.wallpaper_choose),
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f),
                accent = true,
            )
            if (settings.wallpaper) {
                GlassButton(
                    stringResource(R.string.wallpaper_use_glass),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        change { it.copy(wallpaper = false) }
                        scope.launch(Dispatchers.IO) { Wallpaper.delete(context) }
                    },
                )
            }
        }
        if (photoFailed) Caption(stringResource(R.string.wallpaper_failed))
        if (settings.wallpaper) {
            Level(R.string.wallpaper_blur, settings.wallpaperBlur, 0f..1f) { value ->
                change { it.copy(wallpaperBlur = value) }
            }
            Level(R.string.wallpaper_fade, settings.wallpaperFade, 0f..KeyboardSettings.MAX_FADE) { value ->
                change { it.copy(wallpaperFade = value) }
            }
        }
    }

    Section(R.string.settings_mode, icon = "🎨", caption = R.string.mode_caption) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip(stringResource(R.string.mode_glass), !settings.solidLook, { change { it.copy(solidLook = false) } }, Modifier.weight(1f))
            ChoiceChip(stringResource(R.string.mode_plain), settings.solidLook, { change { it.copy(solidLook = true) } }, Modifier.weight(1f))
        }
        SwatchRow(R.string.color_panel, settings.panelColor) { color -> change { it.copy(panelColor = color) } }
        SwatchRow(R.string.color_keys, settings.keyColor) { color -> change { it.copy(keyColor = color) } }
    }

    Section(R.string.settings_shape, icon = "⬜") {
        val names = listOf(
            R.string.shape_rounded, R.string.shape_square, R.string.shape_pill, R.string.shape_cut, R.string.shape_flat,
        )
        names.chunked(3).forEachIndexed { row, group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEachIndexed { column, name ->
                    val shape = row * 3 + column
                    ShapeChip(shape, stringResource(name), settings.keyShape == shape, { change { it.copy(keyShape = shape) } }, Modifier.weight(1f))
                }
                repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    Section(R.string.settings_glass, icon = "💎") {
        Toggle(R.string.setting_clear_glass, R.string.setting_clear_glass_desc, null, settings.clearGlass) { on ->
            change { it.copy(clearGlass = on) }
        }
        if (settings.clearGlass) {
            Level(
                R.string.setting_opacity,
                settings.opacity,
                KeyboardSettings.MIN_OPACITY..KeyboardSettings.MAX_OPACITY,
            ) { value -> change { it.copy(opacity = value) } }
            val blur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                context.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
            Caption(stringResource(if (blur) R.string.blur_supported else R.string.blur_unsupported))
        }
    }

    Section(R.string.settings_font, icon = "🔤", caption = R.string.font_caption) {
        // Each button is written in its own font, so the choice can be seen before it is made.
        val families = remember(hasCustomFont, refresh) {
            KeyFont.FAMILIES.indices.map { FontFamily(ComposeTypeface(KeyFont.typeface(context, it, 500))) } +
                if (hasCustomFont) listOf(FontFamily(ComposeTypeface(KeyFont.typeface(context, KeyFont.CUSTOM, 500)))) else emptyList()
        }
        val names = listOf(
            R.string.font_default, R.string.font_serif, R.string.font_mono,
            R.string.font_narrow, R.string.font_casual, R.string.font_script,
        ) + if (hasCustomFont) listOf(R.string.font_custom) else emptyList()
        names.chunked(3).forEachIndexed { row, group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEachIndexed { column, name ->
                    val style = row * 3 + column
                    FontChip(
                        label = stringResource(name),
                        family = families[style],
                        picked = settings.fontStyle == style,
                        onClick = { change { it.copy(fontStyle = style) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                // Keep the buttons of a short last row the same width as the others.
                repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Level(R.string.font_weight, settings.fontWeight.toFloat(), 300f..900f, valueText = { FontLimits.weight(it).toString() }) { value ->
            change { it.copy(fontWeight = FontLimits.weight(value)) }
        }
        // Opens the site in the phone's browser; this app itself never goes online.
        // Full width and stacked: the long labels would otherwise wrap inside a narrow pill.
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                stringResource(R.string.font_find),
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.dafont.com")))
                    } catch (e: ActivityNotFoundException) {
                        fontFailed = false
                        browserMissing = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            GlassButton(
                stringResource(R.string.font_import),
                onClick = { fontPicker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth(),
                accent = true,
            )
        }
        if (browserMissing) Caption(stringResource(R.string.font_no_browser))
        if (fontFailed) Caption(stringResource(R.string.font_failed))
        Caption(stringResource(R.string.font_note))
    }

    Section(R.string.settings_keys, icon = "⌨️") {
        Toggle(R.string.setting_number_row, R.string.setting_number_row_desc, null, settings.numberRow) { on ->
            change { it.copy(numberRow = on) }
        }
    }
}

/** A choice of font, written in that font. */
@Composable
private fun FontChip(label: String, family: FontFamily, picked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current
    val tint = remember(glass) {
        Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.5f), glass.accent.copy(alpha = 0.22f)))
    }
    val shape = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }
    val glow by animateFloatAsState(if (picked) 1f else 0f, tween(300), label = "picked")
    Box(
        modifier
            .pressScale(source)
            .semantics { selected = picked }
            .glass(shape)
            .background(tint, alpha = glow)
            .clip(shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = family, color = glass.text, fontSize = 16.sp)
    }
}

/** A plain labelled choice. */
@Composable
private fun ChoiceChip(label: String, picked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current
    val tint = remember(glass) {
        Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.5f), glass.accent.copy(alpha = 0.22f)))
    }
    val shape = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }
    val glow by animateFloatAsState(if (picked) 1f else 0f, tween(300), label = "picked")
    Box(
        modifier
            .pressScale(source)
            .semantics { selected = picked }
            .glass(shape)
            .background(tint, alpha = glow)
            .clip(shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = glass.text, fontSize = 15.sp)
    }
}

/** A choice of key shape, with a small key drawn in that shape. */
@Composable
private fun ShapeChip(kind: Int, label: String, picked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalGlass.current
    val tint = remember(glass) {
        Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.5f), glass.accent.copy(alpha = 0.22f)))
    }
    val frame = RoundedCornerShape(16.dp)
    val key: Shape = when (kind) {
        KeyShape.SQUARE -> RoundedCornerShape(2.dp)
        KeyShape.PILL -> RoundedCornerShape(50)
        KeyShape.CHAMFER -> CutCornerShape(7.dp)
        else -> RoundedCornerShape(8.dp)
    }
    val source = remember { MutableInteractionSource() }
    val glow by animateFloatAsState(if (picked) 1f else 0f, tween(300), label = "picked")
    Column(
        modifier
            .pressScale(source)
            .semantics { selected = picked }
            .glass(frame)
            .background(tint, alpha = glow)
            .clip(frame)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val look = Modifier.size(width = 46.dp, height = 28.dp)
        if (kind == KeyShape.FLAT) {
            Box(look, contentAlignment = Alignment.Center) { Text("A", color = glass.text, fontSize = 18.sp) }
        } else {
            Box(look.background(glass.text.copy(alpha = 0.16f), key).border(1.dp, glass.text.copy(alpha = 0.4f), key))
        }
        Text(label, color = glass.text, fontSize = 13.sp)
    }
}

/** A row of colours to pick from, with the standard colour first. */
@Composable
private fun SwatchRow(title: Int, current: Int, onPick: (Int) -> Unit) {
    val glass = LocalGlass.current
    Text(stringResource(title), color = glass.dim, fontSize = 13.sp)
    val standard = stringResource(R.string.color_standard)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (color in listOf(0) + Colors.PALETTE) {
            val picked = current == color
            val fill = if (color == 0) glass.text.copy(alpha = 0.12f) else Color(color)
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .border(if (picked) 3.dp else 1.dp, if (picked) glass.accent else glass.text.copy(alpha = 0.3f), CircleShape)
                    .semantics { selected = picked; if (color == 0) contentDescription = standard }
                    .clickable(role = Role.Button) { onPick(color) },
                contentAlignment = Alignment.Center,
            ) {
                if (color == 0) Text("A", color = glass.text, fontSize = 15.sp)
            }
        }
    }
}
