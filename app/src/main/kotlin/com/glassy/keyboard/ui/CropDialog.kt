package com.glassy.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.glassy.keyboard.R
import com.glassy.keyboard.core.Crop
import com.glassy.keyboard.core.CropRect
import android.graphics.Bitmap

/** Roughly the shape of the keyboard, so the chosen part fits it. */
const val CROP_ASPECT = 1.3f

/**
 * Shows a picked photo inside a keyboard-shaped frame. Drag to move it and pinch to zoom,
 * then [onDone] receives the part inside the frame.
 */
@Composable
fun CropDialog(picture: Bitmap, onCancel: () -> Unit, onDone: (CropRect) -> Unit) {
    val glass = LocalGlass.current
    val image = remember(picture) { picture.asImageBitmap() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var centerX by remember { mutableFloatStateOf(picture.width / 2f) }
    var centerY by remember { mutableFloatStateOf(picture.height / 2f) }
    var frame by remember { mutableStateOf(Size(1f, 1f)) }

    fun current() = Crop.rect(picture.width, picture.height, CROP_ASPECT, zoom, centerX, centerY)

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.88f)).padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.crop_hint), color = Color.White, modifier = Modifier.padding(bottom = 12.dp))
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(CROP_ASPECT)
                    .clip(RoundedCornerShape(24.dp))
                    .pointerInput(picture) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            val before = current()
                            zoom = (zoom * zoomChange).coerceIn(1f, Crop.MAX_ZOOM)
                            // Dragging right moves the picture right, so the view moves left in the picture.
                            centerX -= pan.x * before.width / frame.width
                            centerY -= pan.y * before.height / frame.height
                            // Settle the centre inside the picture.
                            val now = current()
                            centerX = (now.left + now.right) / 2
                            centerY = (now.top + now.bottom) / 2
                        }
                    },
            ) {
                frame = size
                val part = current()
                drawImage(
                    image,
                    srcOffset = IntOffset(part.left.toInt(), part.top.toInt()),
                    srcSize = IntSize(part.width.toInt().coerceAtLeast(1), part.height.toInt().coerceAtLeast(1)),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                )
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton(stringResource(R.string.crop_cancel), onClick = onCancel)
                GlassButton(stringResource(R.string.crop_apply), onClick = { onDone(current()) }, accent = true)
            }
        }
    }
}
