package com.fixohex.aim.shizuku

import rikka.shizuku.Shizuku

object ShizukuInput {

    fun drag(dx: Float, dy: Float) {
        if (!ShizukuManager.isReady()) return
        try {
            val x1 = 540
            val y1 = 1200
            val x2 = (x1 + dx).toInt()
            val y2 = (y1 + dy).toInt()
            exec("input swipe $x1 $y1 $x2 $y2 8")
        } catch (_: Throwable) {}
    }

    fun tap(x: Int, y: Int) {
        if (!ShizukuManager.isReady()) return
        try {
            exec("input tap $x $y")
        } catch (_: Throwable) {}
    }

    fun exec(cmd: String) {
        try {
            Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null).waitFor()
        } catch (_: Throwable) {}
    }
}