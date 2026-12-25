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
    private val confidenceThreshold = 0.25f

    var screenCenterX = 0f
    var screenCenterY = 0f
    var lastDebug = ""

    init {
        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }
        val model = loadModelFile(context, "model.tflite")
        interpreter = Interpreter(model, options)
    }

    private fun loadModelFile(context: Context, modelPath: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    fun detect(bitmap: Bitmap): List<Box> {
        return try {
            val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)

            // input tensor shape එක check කරනවා (float32 ද uint8 ද කියලා)
            val inputTensor = interpreter.getInputTensor(0)
            val inputType = inputTensor.dataType()

            val input: ByteBuffer
            if (inputType == org.tensorflow.lite.DataType.UINT8 || inputType == org.tensorflow.lite.DataType.INT8) {
                input = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3)
                    .order(ByteOrder.nativeOrder())
                val pixels = IntArray(inputSize * inputSize)
                resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
                for (p in pixels) {
                    input.put(((p shr 16) and 0xFF).toByte())
                    input.put(((p shr 8) and 0xFF).toByte())
                    input.put((p and 0xFF).toByte())
                }
            } else {
                input = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
                    .order(ByteOrder.nativeOrder())
                val pixels = IntArray(inputSize * inputSize)
                resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
                for (p in pixels) {
                    input.putFloat(((p shr 16) and 0xFF) / 255f)
                    input.putFloat(((p shr 8) and 0xFF) / 255f)
                    input.putFloat((p and 0xFF) / 255f)
                }
            }
            input.rewind()

            // Output tensor shape එක dynamic ලෙස හදාගන්නවා
            val outTensor = interpreter.getOutputTensor(0)
            val outShape = outTensor.shape()
            lastDebug = "in:${inputType} out:${outShape.joinToString("x")}"

            val boxes = mutableListOf<Box>()

            if (outShape.size == 3 && outShape[1] == 5 && outShape[2] == 8400) {
                // Standard YOLOv8: [1, 5, 8400]
                val output = Array(1) { Array(5) { FloatArray(8400) } }
                interpreter.run(input, output)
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
            } else if (outShape.size == 3 && outShape[1] == 8400 && outShape[2] == 5) {
                // Transposed: [1, 8400, 5]
                val output = Array(1) { Array(8400) { FloatArray(5) } }
                interpreter.run(input, output)
                val out = output[0]
                for (i in 0 until 8400) {
                    val conf = out[i][4]
                    if (conf < confidenceThreshold) continue
                    val cx = out[i][0] * bitmap.width / inputSize
                    val cy = out[i][1] * bitmap.height / inputSize
                    val w = out[i][2] * bitmap.width / inputSize
                    val h = out[i][3] * bitmap.height / inputSize
                    boxes.add(Box(cx, cy, w, h, conf, isHead = true))
                }
            } else {
                // Unknown shape — run with ByteBuffer output and log
                lastDebug = "UNKNOWN out:${outShape.joinToString("x")}"
            }

            return nms(boxes, 0.45f)
        } catch (t: Throwable) {
            lastDebug = "ERR:${t.message?.take(30)}"
            emptyList()
        }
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
