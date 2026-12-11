package com.kujang.gamespace

import java.io.BufferedReader
import java.io.InputStreamReader

object RootBridge {
    private const val KCAL = "/sys/devices/platform/kcal_ctrl.0"
    private const val KP_MODE = "/sys/kernel/kprofiles/kp_mode"
    private const val SESSION = "/data/data/io.chaldeaprjkt.gamespace/shared_prefs/persisted_session.xml"
    private const val PROP = "persist.sys.power_mode_perf"
    private const val TOUCHBOOST = "persist.sys.touchboost_enable"
    private const val AX_TOUCHBOOST = "persist.sys.ax_touch_boost"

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

    /** GameSpace-like toggle: kp_mode + perf prop + touchboost props. */
    fun setMode(mode: Int): String {
        val perf = if (mode == 3) "1" else "0"
        setProfile(mode)
        setProp(PROP, perf)
        setProp(TOUCHBOOST, perf)
        setProp(AX_TOUCHBOOST, perf)
        appendLog("mode=$mode -> kp_mode=$mode perf=$perf touchboost=$perf")
        return "mode=$mode set"
    }

    fun readProp(): String = run("getprop $PROP").trim().ifBlank { "0" }

    fun setProp(name: String, value: String): String = run("setprop $name $value")

    fun currentApp(): String? {
        val out = run("dumpsys activity activities | grep -m1 topResumedActivity")
        val m = Regex("u\\d+\\s+([\\w.]+)/").find(out)
        return m?.groupValues?.get(1)
    }

    fun sessionPackage(): String? {
        val xml = run("cat $SESSION 2>/dev/null")
        val m = Regex("name=\"packageName\"\\s+value=\"([^\"]+)\"").find(xml)
            ?: Regex("value=\"([^\"]+)\"\\s+name=\"packageName\"").find(xml)
        return m?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
    }

    fun bridgeModuleInstalled(): Boolean =
        run("test -d /data/adb/modules/kujang_gs_kp_bridge && echo yes").trim() == "yes"

    fun appendLog(line: String) {
        run("echo '$line' >> /data/user/0/com.kujang.gamespace/files/bridge.log")
    }

    internal fun run(command: String): String {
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
