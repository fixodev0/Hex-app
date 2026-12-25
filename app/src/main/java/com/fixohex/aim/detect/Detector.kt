package com.fixohex.aim.detect

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class Detector(context: Context) {

    private val interpreter: Interpreter
    private val inputSize = 640
    private val confidenceThreshold = 0.45f

    var screenCenterX = 0f
    var screenCenterY = 0f

    init {
        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }

        // Assets වල තියෙන model.tflite එක MappedByteBuffer එකක් විදිහට load කරනවා
        val model = loadModelFile(context, "model.tflite")
        interpreter = Interpreter(model, options)
    }

    @Throws(Exception::class)
    private fun loadModelFile(context: Context, modelPath: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    fun detect(bitmap: Bitmap): List<Box> {
        val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)

        val input = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
            .order(ByteOrder.nativeOrder())
        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        for (p in pixels) {
            input.putFloat(((p shr 16) and 0xFF) / 255f)
            input.putFloat(((p shr 8) and 0xFF) / 255f)
            input.putFloat((p and 0xFF) / 255f)
        }
        input.rewind()

        val output = Array(1) { Array(5) { FloatArray(8400) } }
        interpreter.run(input, output)

        val boxes = mutableListOf<Box>()
        val out = output[0]
        for (i in 0 until 8400) {
            val conf = out[4][i]
            if (conf < confidenceThreshold) continue
            val cx = out[0][i] * bitmap.width / inputSize
            val cy = out[1][i] * bitmap.height / inputSize
            val w = out[2][i] * bitmap.width / inputSize
            val h = out[3][i] * bitmap.height / inputSize
            boxes.add(Box(cx, cy, w, h, conf, isHead = true))
        }
        return nms(boxes, 0.45f)
    }

    private fun nms(boxes: List<Box>, iouThreshold: Float): List<Box> {
        val sorted = boxes.sortedByDescending { it.conf }
        val result = mutableListOf<Box>()
        for (b in sorted) {
            if (result.none { iou(it, b) > iouThreshold }) result.add(b)
        }
        return result
    }

    private fun iou(a: Box, b: Box): Float {
        val x1 = maxOf(a.cx - a.w/2, b.cx - b.w/2)
        val y1 = maxOf(a.cy - a.h/2, b.cy - b.h/2)
        val x2 = minOf(a.cx + a.w/2, b.cx + b.w/2)
        val y2 = minOf(a.cy + a.h/2, b.cy + b.h/2)
        val inter = maxOf(0f, x2 - x1) * maxOf(0f, y2 - y1)
        val areaA = a.w * a.h
        val areaB = b.w * b.h
        return inter / (areaA + areaB - inter)
    }

    fun close() {
        try { interpreter.close() } catch (_: Throwable) {}
    }

    data class Box(
        val cx: Float, val cy: Float,
        val w: Float, val h: Float,
        val conf: Float, val isHead: Boolean
    )
}
