package com.fixohex.aim.root

object RootManager {

    @Volatile
    private var rootGranted = false
    @Volatile
    private var uid: Int = -1

    fun init() {
        val out = exec("id")
        rootGranted = out.contains("uid=0")
        if (rootGranted) uid = 0
    }

    fun isReady(): Boolean = rootGranted

    fun getUid(): Int = uid

    fun exec(cmd: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
            val output = process.inputStream.bufferedReader().readText()
            val err = process.errorStream.bufferedReader().readText()
            process.waitFor()
            if (output.contains("uid=0") || output.isNotEmpty()) {
                rootGranted = true
                uid = 0
            }
            output.ifEmpty { err }
        } catch (e: Throwable) {
            rootGranted = false
            ""
        }
    }

    fun execAsync(cmd: String) {
        Thread { exec(cmd) }.start()
    }
}
