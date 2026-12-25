package com.fixohex.aim.optimize

import com.fixohex.aim.shizuku.ShizukuInput

object GameOptimizer {

    fun unlockFps(enable: Boolean) {
        val cmd = if (enable)
            "settings put global peak_refresh_rate 120.0; " +
            "settings put global min_refresh_rate 120.0; " +
            "settings put secure game_mode_fps 120"
        else
            "settings put global peak_refresh_rate 60.0; " +
            "settings put global min_refresh_rate 60.0"
        ShizukuInput.exec(cmd)
    }

    fun optimize() {
        val cmds = listOf(
            "settings put global window_animation_scale 0.5",
            "settings put global transition_animation_scale 0.5",
            "settings put global animator_duration_scale 0.5",
            "setprop debug.hwui.renderer opengl",
            "cmd thermal set 0",
            "am kill-all"
        )
        cmds.forEach { ShizukuInput.exec(it) }
    }
}