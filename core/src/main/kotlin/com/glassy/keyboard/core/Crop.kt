package com.glassy.keyboard.core

/** A rectangle inside the picture, in picture pixels. */
data class CropRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
}

/** Which part of a picture is shown when the user moves and zooms it inside a frame. */
object Crop {
    const val MAX_ZOOM = 4f

    /**
     * The part of an [imageWidth] x [imageHeight] picture seen through a frame of
     * [frameAspect] (width divided by height). At zoom 1 it is the largest such part;
     * zooming in shows less. [centerX] and [centerY] are moved just enough to stay inside the picture.
     */
    fun rect(
        imageWidth: Int,
        imageHeight: Int,
        frameAspect: Float,
        zoom: Float,
        centerX: Float,
        centerY: Float,
    ): CropRect {
        val z = zoom.coerceIn(1f, MAX_ZOOM)
        val fullWidth: Float
        val fullHeight: Float
        if (imageWidth.toFloat() / imageHeight > frameAspect) {
            fullHeight = imageHeight.toFloat()
            fullWidth = fullHeight * frameAspect
        } else {
            fullWidth = imageWidth.toFloat()
            fullHeight = fullWidth / frameAspect
        }
        val w = fullWidth / z
        val h = fullHeight / z
        val cx = centerX.coerceIn(w / 2, imageWidth - w / 2)
        val cy = centerY.coerceIn(h / 2, imageHeight - h / 2)
        return CropRect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
    }
}
