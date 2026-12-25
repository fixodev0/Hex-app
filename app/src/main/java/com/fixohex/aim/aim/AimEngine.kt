package com.fixohex.aim.aim

import com.fixohex.aim.detect.Detector
import com.fixohex.aim.shizuku.ShizukuInput
import kotlin.math.abs
import kotlin.random.Random

class AimEngine(
    private val detector: Detector
) {
    private var headRatio = 0.65f
    private val snapCeiling = 140f
    private val reactionMin = 90L
    private val reactionMax = 180L
    @Volatile private var running = false
    @Volatile private var latest: List<Detector.Box> = emptyList()

    fun setHeadRatio(r: Float) { headRatio = r.coerceIn(0.60f, 0.70f) }

    fun updateDetections(boxes: List<Detector.Box>) {
        latest = boxes
    }

    fun start() {
        running = true
        Thread {
            while (running) {
                val detections = latest
                if (detections.isEmpty()) { Thread.sleep(16); continue }
                val target = pickTarget(detections)
                if (target != null) aimAt(target)
                Thread.sleep(16)
            }
        }.start()
    }

    private fun pickTarget(list: List<Detector.Box>): Detector.Box? {
        val head = list.filter { it.isHead }
        val body = list.filter { !it.isHead }
        val useHead = Random.nextFloat() < headRatio
        return if (useHead && head.isNotEmpty()) head.first()
               else body.firstOrNull() ?: head.firstOrNull()
    }

    private fun aimAt(box: Detector.Box) {
        val dx = box.cx - detector.screenCenterX
        val dy = box.cy - detector.screenCenterY
        if (abs(dx) < 4f && abs(dy) < 4f) return

        Thread.sleep(Random.nextLong(reactionMin, reactionMax))

        val stepX = dx.coerceIn(-snapCeiling, snapCeiling)
        val stepY = dy.coerceIn(-snapCeiling, snapCeiling)

        val jx = stepX + Random.nextFloat() * 3f - 1.5f
        val jy = stepY + Random.nextFloat() * 3f - 1.5f

        ShizukuInput.drag(jx, jy)
    }

    fun stop() { running = false }
}