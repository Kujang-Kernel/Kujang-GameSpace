package com.kujang.gamespace

import java.io.BufferedReader
import java.io.InputStreamReader

object RootBridge {
    private const val KCAL = "/sys/devices/platform/kcal_ctrl.0"
    private const val KP_MODE = "/sys/kernel/kprofiles/kp_mode"

    fun isRoot(): Boolean = run("id").contains("uid=0")

    fun writeKcal(sat: Int, value: Int): String {
        run("echo $sat > $KCAL/kcal_sat")
        return run("echo $value > $KCAL/kcal_val")
    }

    fun readKcal(): Pair<Int, Int> {
        val sat = run("cat $KCAL/kcal_sat").trim().toIntOrNull() ?: 255
        val value = run("cat $KCAL/kcal_val").trim().toIntOrNull() ?: 255
        return sat to value
    }

    fun setProfile(mode: Int): String = run("echo $mode > $KP_MODE")

    private fun run(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = reader.use { it.readText() }
            process.waitFor()
            output
        } catch (e: Exception) {
            "ERR: ${e.message}"
        }
    }
}
