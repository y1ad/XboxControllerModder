package com.example.xboxcontrollermodder

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.KeyEvent
import android.view.View

class ControllerView(context: Context) : View(context) {
    var state: InputState = InputState()
    var deadzone: Float = 0.1f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dpf(1.5f)
    }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val r1 = RectF()
    private val r2 = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (w * 0.62f).toInt())
    }

    private fun down(k: Int): Boolean = state.pressed.contains(k)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val s = state

        // Cuerpo
        r1.set(w * 0.04f, h * 0.20f, w * 0.96f, h * 0.97f)
        fill.color = Theme.CARD_HI
        c.drawRoundRect(r1, h * 0.25f, h * 0.25f, fill)
        line.color = Theme.STROKE
        c.drawRoundRect(r1, h * 0.25f, h * 0.25f, line)

        // Gatillos y bumpers
        pill(c, w * 0.08f, h * 0.01f, w * 0.32f, h * 0.09f, false, "LT", s.lt)
        pill(c, w * 0.68f, h * 0.01f, w * 0.92f, h * 0.09f, false, "RT", s.rt)
        pill(c, w * 0.08f, h * 0.11f, w * 0.32f, h * 0.19f, down(KeyEvent.KEYCODE_BUTTON_L1), "LB", -1f)
        pill(c, w * 0.68f, h * 0.11f, w * 0.92f, h * 0.19f, down(KeyEvent.KEYCODE_BUTTON_R1), "RB", -1f)

        // Sticks
        stick(c, w * 0.24f, h * 0.42f, w * 0.095f, s.rawLx, s.rawLy, s.lx, s.ly, down(KeyEvent.KEYCODE_BUTTON_THUMBL))
        stick(c, w * 0.62f, h * 0.72f, w * 0.095f, s.rawRx, s.rawRy, s.rx, s.ry, down(KeyEvent.KEYCODE_BUTTON_THUMBR))

        // D-pad
        dpad(c, w * 0.38f, h * 0.72f, w * 0.085f)

        // ABXY
        val fx = w * 0.78f
        val fy = h * 0.42f
        val d = w * 0.07f
        val fr = w * 0.042f
        face(c, fx, fy + d, fr, Theme.ACCENT, "A", down(KeyEvent.KEYCODE_BUTTON_A))
        face(c, fx + d, fy, fr, Theme.RED, "B", down(KeyEvent.KEYCODE_BUTTON_B))
        face(c, fx - d, fy, fr, Theme.BLUE, "X", down(KeyEvent.KEYCODE_BUTTON_X))
        face(c, fx, fy - d, fr, Theme.YELLOW, "Y", down(KeyEvent.KEYCODE_BUTTON_Y))

        // Centro
        small(c, w * 0.435f, h * 0.44f, w * 0.022f, down(KeyEvent.KEYCODE_BUTTON_SELECT))
        small(c, w * 0.565f, h * 0.44f, w * 0.022f, down(KeyEvent.KEYCODE_BUTTON_START))
        small(c, w * 0.5f, h * 0.33f, w * 0.03f, down(KeyEvent.KEYCODE_BUTTON_MODE))
    }

    private fun pill(c: Canvas, l: Float, t: Float, r: Float, b: Float, on: Boolean, label: String, frac: Float) {
        val rad = (b - t) / 2f
        r1.set(l, t, r, b)
        fill.color = if (on) Theme.ACCENT else Theme.BG
        c.drawRoundRect(r1, rad, rad, fill)
        if (frac > 0.02f) {
            r2.set(l, t, l + (r - l) * frac.coerceAtMost(1f), b)
            fill.color = Theme.ACCENT
            c.drawRoundRect(r2, rad, rad, fill)
        }
        line.color = Theme.STROKE
        c.drawRoundRect(r1, rad, rad, line)
        txt.color = if (on || frac > 0.5f) Theme.BG else Theme.MUTED
        txt.textSize = (b - t) * 0.62f
        c.drawText(label, (l + r) / 2f, (t + b) / 2f + txt.textSize * 0.35f, txt)
    }

    private fun stick(
        c: Canvas, cx: Float, cy: Float, r: Float,
        rawX: Float, rawY: Float, px: Float, py: Float, on: Boolean
    ) {
        fill.color = Theme.BG
        c.drawCircle(cx, cy, r, fill)
        line.color = Theme.STROKE
        c.drawCircle(cx, cy, r, line)
        line.color = Theme.MUTED
        c.drawCircle(cx, cy, r * deadzone, line)
        fill.color = Theme.MUTED
        c.drawCircle(cx + rawX * r * 0.7f, cy + rawY * r * 0.7f, r * 0.12f, fill)
        fill.color = if (on) Theme.YELLOW else Theme.ACCENT
        c.drawCircle(cx + px * r * 0.7f, cy + py * r * 0.7f, r * 0.30f, fill)
    }

    private fun dpad(c: Canvas, cx: Float, cy: Float, a: Float) {
        val up = state.hatY < -0.5f || down(KeyEvent.KEYCODE_DPAD_UP)
        val dn = state.hatY > 0.5f || down(KeyEvent.KEYCODE_DPAD_DOWN)
        val lf = state.hatX < -0.5f || down(KeyEvent.KEYCODE_DPAD_LEFT)
        val rt = state.hatX > 0.5f || down(KeyEvent.KEYCODE_DPAD_RIGHT)
        val t = a * 0.36f
        arm(c, cx - t, cy - t, cx + t, cy + t, false)
        arm(c, cx - t, cy - a, cx + t, cy - t, up)
        arm(c, cx - t, cy + t, cx + t, cy + a, dn)
        arm(c, cx - a, cy - t, cx - t, cy + t, lf)
        arm(c, cx + t, cy - t, cx + a, cy + t, rt)
    }

    private fun arm(c: Canvas, l: Float, t: Float, r: Float, b: Float, on: Boolean) {
        r1.set(l, t, r, b)
        val rad = (r - l).coerceAtMost(b - t) * 0.25f
        fill.color = if (on) Theme.ACCENT else Theme.BG
        c.drawRoundRect(r1, rad, rad, fill)
        line.color = Theme.STROKE
        c.drawRoundRect(r1, rad, rad, line)
    }

    private fun face(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, letter: String, on: Boolean) {
        fill.color = if (on) color else Theme.BG
        c.drawCircle(cx, cy, r, fill)
        line.color = color
        c.drawCircle(cx, cy, r, line)
        txt.color = if (on) Theme.BG else color
        txt.textSize = r
        c.drawText(letter, cx, cy + txt.textSize * 0.35f, txt)
    }

    private fun small(c: Canvas, cx: Float, cy: Float, r: Float, on: Boolean) {
        fill.color = if (on) Theme.ACCENT else Theme.BG
        c.drawCircle(cx, cy, r, fill)
        line.color = Theme.STROKE
        c.drawCircle(cx, cy, r, line)
    }
}
