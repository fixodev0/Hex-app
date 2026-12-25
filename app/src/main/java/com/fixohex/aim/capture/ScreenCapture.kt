package com.fixohex.aim.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread

class ScreenCapture(
    private val context: Context,
    private val projection: MediaProjection,
    private val width: Int,
    private val height: Int,
    private val dpi: Int,
    private val onFrame: (Bitmap) -> Unit
) {
    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var thread: HandlerThread? = null
    private var handler: Handler? = null

    fun start() {
        try {
            thread = HandlerThread("CaptureThread").also { it.start() }
            handler = Handler(thread!!.looper)

            imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)

            virtualDisplay = projection.createVirtualDisplay(
                "FixoHexCapture",
                width, height, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader!!.surface,
                null, handler
            )

            imageReader?.setOnImageAvailableListener({ reader ->
                var image: android.media.Image? = null
                try {
                    image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width

                    val bmpWidth = width + rowPadding / pixelStride
                    val raw = Bitmap.createBitmap(bmpWidth, height, Bitmap.Config.ARGB_8888)
                    raw.copyPixelsFromBuffer(buffer)

                    val cropped = Bitmap.createBitmap(raw, 0, 0, width, height)
                    onFrame(cropped)
                } catch (t: Throwable) {
                    // swallow to prevent crash
                } finally {
                    try { image?.close() } catch (_: Throwable) {}
                }
            }, handler)
        } catch (t: Throwable) {
            stop()
        }
    }

    fun stop() {
        try { virtualDisplay?.release() } catch (_: Throwable) {}
        try { imageReader?.close() } catch (_: Throwable) {}
        try { thread?.quitSafely() } catch (_: Throwable) {}
        virtualDisplay = null
        imageReader = null
        thread = null
    }
}
