package com.fixohex.aim.root

import java.io.DataOutputStream

object RootManager {

    @Volatile
    private var rootGranted = false
    @Volatile
    private var uid: Int = -1

    fun init() {
        val out = exec("id")
        rootGranted = out.contains("uid=0")
        uid = if (rootGranted) 0 else -1
    }

    fun isReady(): Boolean = rootGranted

    fun getUid(): Int = uid

    fun exec(cmd: String): String {
        return try {
            val process = Runtime.getRuntime().exec("su")
            val os = DataOutputStream(process.outputStream)
            os.writeBytes(cmd + "\n")
            os.writeBytes("exit\n")
            os.flush()

            val output = process.inputStream.bufferedReader().readText()
            val err = process.errorStream.bufferedReader().readText()
            process.waitFor()

            val result = output.ifEmpty { err }
            if (result.contains("uid=0")) {
                rootGranted = true
                uid = 0
            }
            result
        } catch (e: Throwable) {
            rootGranted = false
            ""
        }
    }

    fun execAsync(cmd: String) {
        Thread { exec(cmd) }.start()
    }
}
