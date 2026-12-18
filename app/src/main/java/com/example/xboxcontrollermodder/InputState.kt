package com.example.xboxcontrollermodder

import android.view.MotionEvent
import kotlin.math.hypot
import kotlin.math.max

class InputState {
    val pressed = HashSet<Int>()

    // Valores crudos (antes de zona muerta / sensibilidad)
    var rawLx = 0f
    var rawLy = 0f
    var rawRx = 0f
    var rawRy = 0f

    // Valores procesados
    var lx = 0f
    var ly = 0f
    var rx = 0f
    var ry = 0f
    var lt = 0f
    var rt = 0f
    var hatX = 0f
    var hatY = 0f

    fun update(e: MotionEvent, p: Prefs) {
        val hasRx = e.device?.getMotionRange(MotionEvent.AXIS_RX) != null
        var x1 = e.getAxisValue(MotionEvent.AXIS_X)
        var y1 = e.getAxisValue(MotionEvent.AXIS_Y)
        var x2 = if (hasRx) e.getAxisValue(MotionEvent.AXIS_RX) else e.getAxisValue(MotionEvent.AXIS_Z)
        var y2 = if (hasRx) e.getAxisValue(MotionEvent.AXIS_RY) else e.getAxisValue(MotionEvent.AXIS_RZ)

        if (p.swapSticks) {
            val tx = x1
            val ty = y1
            x1 = x2
            y1 = y2
            x2 = tx
            y2 = ty
        }
        if (p.invertY) y2 = -y2

        rawLx = x1
        rawLy = y1
        rawRx = x2
        rawRy = y2

        val dz = p.deadzone
        val sens = p.sensitivity
        val l = shape(x1, y1, dz, sens)
        val r = shape(x2, y2, dz, sens)
        lx = l.first
        ly = l.second
        rx = r.first
        ry = r.second

        lt = max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER), e.getAxisValue(MotionEvent.AXIS_BRAKE))
        rt = max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER), e.getAxisValue(MotionEvent.AXIS_GAS))
        hatX = e.getAxisValue(MotionEvent.AXIS_HAT_X)
        hatY = e.getAxisValue(MotionEvent.AXIS_HAT_Y)
    }

    private fun shape(x: Float, y: Float, dz: Float, sens: Float): Pair<Float, Float> {
        val mag = hypot(x, y)
        if (mag <= dz || mag == 0f) return Pair(0f, 0f)
        val scaled = ((mag - dz) / (1f - dz)).coerceIn(0f, 1f)
        val out = (scaled * sens).coerceIn(0f, 1f)
        return Pair(x / mag * out, y / mag * out)
    }
}
