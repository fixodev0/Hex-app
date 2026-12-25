package com.fixohex.aim.root

object RootInput {

    fun drag(dx: Float, dy: Float) {
        if (!RootManager.isReady()) return
        val x1 = 540
        val y1 = 1200
        val x2 = (x1 + dx).toInt()
        val y2 = (y1 + dy).toInt()
        RootManager.execAsync("input swipe $x1 $y1 $x2 $y2 8")
    }

    fun tap(x: Int, y: Int) {
        if (!RootManager.isReady()) return
        RootManager.execAsync("input tap $x $y")
    }

    fun exec(cmd: String) {
        RootManager.execAsync(cmd)
    }
}
