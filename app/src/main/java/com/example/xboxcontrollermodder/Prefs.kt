package com.example.xboxcontrollermodder

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("modder", Context.MODE_PRIVATE)

    var deadzone: Float
        get() = sp.getFloat("deadzone", 0.10f)
        set(v) { sp.edit().putFloat("deadzone", v).apply() }

    var sensitivity: Float
        get() = sp.getFloat("sensitivity", 1.0f)
        set(v) { sp.edit().putFloat("sensitivity", v).apply() }

    var invertY: Boolean
        get() = sp.getBoolean("invertY", false)
        set(v) { sp.edit().putBoolean("invertY", v).apply() }

    var swapSticks: Boolean
        get() = sp.getBoolean("swapSticks", false)
        set(v) { sp.edit().putBoolean("swapSticks", v).apply() }

    /** keyCode origen -> keyCode destino (0 = desactivado) */
    var remap: Map<Int, Int>
        get() {
            val out = HashMap<Int, Int>()
            val raw = sp.getString("remap", "") ?: ""
            for (part in raw.split(",")) {
                val p = part.split(":")
                if (p.size == 2) {
                    val a = p[0].toIntOrNull()
                    val b = p[1].toIntOrNull()
                    if (a != null && b != null) out[a] = b
                }
            }
            return out
        }
        set(v) {
            val s = v.entries.joinToString(",") { "${it.key}:${it.value}" }
            sp.edit().putString("remap", s).apply()
        }

    fun resetSettings() {
        sp.edit().remove("deadzone").remove("sensitivity").remove("invertY").remove("swapSticks").apply()
    }
}
