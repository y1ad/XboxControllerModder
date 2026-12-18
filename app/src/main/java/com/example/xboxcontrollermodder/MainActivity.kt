package com.example.xboxcontrollermodder

import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.hardware.input.InputManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class MainActivity : Activity(), InputManager.InputDeviceListener {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private val state = InputState()

    private lateinit var content: FrameLayout
    private val tabViews = ArrayList<TextView>()
    private var currentTab = 0

    private lateinit var mandoPage: View
    private lateinit var controllerView: ControllerView
    private lateinit var deviceTitle: TextView
    private lateinit var deviceInfo: TextView
    private lateinit var readouts: TextView
    private var logText: TextView? = null
    private val log = ArrayList<String>()

    private var activeDevice: InputDevice? = null
    private var motionCount = 0
    private var hz = 0
    private var lastHzTime = 0L
    private var lastOutput = "—"

    private val remapButtons: List<Pair<Int, String>> = listOf(
        KeyEvent.KEYCODE_BUTTON_A to "A",
        KeyEvent.KEYCODE_BUTTON_B to "B",
        KeyEvent.KEYCODE_BUTTON_X to "X",
        KeyEvent.KEYCODE_BUTTON_Y to "Y",
        KeyEvent.KEYCODE_BUTTON_L1 to "LB",
        KeyEvent.KEYCODE_BUTTON_R1 to "RB",
        KeyEvent.KEYCODE_BUTTON_THUMBL to "L3",
        KeyEvent.KEYCODE_BUTTON_THUMBR to "R3",
        KeyEvent.KEYCODE_BUTTON_START to "Menú",
        KeyEvent.KEYCODE_BUTTON_SELECT to "Vista"
    )

    private val ticker = object : Runnable {
        override fun run() {
            val now = SystemClock.uptimeMillis()
            if (now - lastHzTime >= 1000L) {
                hz = (motionCount * 1000L / (now - lastHzTime)).toInt()
                motionCount = 0
                lastHzTime = now
            }
            if (currentTab == 0) {
                updateReadouts()
                controllerView.invalidate()
            }
            handler.postDelayed(this, 33L)
        }
    }

    // ───────────────────────── ciclo de vida ─────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Theme.BG)
        root.setOnApplyWindowInsetsListener { v, ins ->
            v.setPadding(
                ins.systemWindowInsetLeft, ins.systemWindowInsetTop,
                ins.systemWindowInsetRight, ins.systemWindowInsetBottom
            )
            ins
        }

        root.addView(buildHeader())
        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(MATCH, 0, 1f))
        root.addView(buildTabBar())
        setContentView(root)

        mandoPage = buildMando()
        showTab(0)
    }

    override fun onResume() {
        super.onResume()
        val im = getSystemService(INPUT_SERVICE) as InputManager
        im.registerInputDeviceListener(this, handler)
        refreshDevices()
        lastHzTime = SystemClock.uptimeMillis()
        motionCount = 0
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        val im = getSystemService(INPUT_SERVICE) as InputManager
        im.unregisterInputDeviceListener(this)
        handler.removeCallbacks(ticker)
    }

    override fun onInputDeviceAdded(deviceId: Int) { refreshDevices() }
    override fun onInputDeviceRemoved(deviceId: Int) { refreshDevices() }
    override fun onInputDeviceChanged(deviceId: Int) { refreshDevices() }

    // ───────────────────────── entrada ─────────────────────────

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val src = e.source
        val pad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!pad || e.keyCode == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e)

        if (e.repeatCount == 0) {
            noteDevice(e.device)
            val isDown = e.action == KeyEvent.ACTION_DOWN
            val code = e.keyCode
            if (isDown) state.pressed.add(code) else state.pressed.remove(code)
            val mapped = prefs.remap[code]
            val out = if (mapped == null) buttonName(code)
            else if (mapped == 0) "(desactivado)"
            else buttonName(mapped)
            val arrow = if (isDown) "↓" else "↑"
            if (mapped == null) addLog("${buttonName(code)} $arrow")
            else addLog("${buttonName(code)} $arrow  →  $out")
            if (isDown) lastOutput = "${buttonName(code)} → $out"
        }
        return true
    }

    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        val joy = (e.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (joy && e.action == MotionEvent.ACTION_MOVE) {
            noteDevice(e.device)
            state.update(e, prefs)
            motionCount++
            return true
        }
        return super.dispatchGenericMotionEvent(e)
    }

    private fun noteDevice(d: InputDevice?) {
        if (d != null && d.id != activeDevice?.id) {
            activeDevice = d
            updateDeviceCard()
        }
    }

    private fun buttonName(code: Int): String = when (code) {
        KeyEvent.KEYCODE_BUTTON_A -> "A"
        KeyEvent.KEYCODE_BUTTON_B -> "B"
        KeyEvent.KEYCODE_BUTTON_X -> "X"
        KeyEvent.KEYCODE_BUTTON_Y -> "Y"
        KeyEvent.KEYCODE_BUTTON_L1 -> "LB"
        KeyEvent.KEYCODE_BUTTON_R1 -> "RB"
        KeyEvent.KEYCODE_BUTTON_L2 -> "LT"
        KeyEvent.KEYCODE_BUTTON_R2 -> "RT"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
        KeyEvent.KEYCODE_BUTTON_START -> "Menú"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Vista"
        KeyEvent.KEYCODE_BUTTON_MODE -> "Xbox"
        KeyEvent.KEYCODE_DPAD_UP -> "D-pad ↑"
        KeyEvent.KEYCODE_DPAD_DOWN -> "D-pad ↓"
        KeyEvent.KEYCODE_DPAD_LEFT -> "D-pad ←"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "D-pad →"
        else -> KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
    }

    // ───────────────────────── dispositivos ─────────────────────────

    private fun controllers(): List<InputDevice> =
        InputDevice.getDeviceIds().toList()
            .mapNotNull { InputDevice.getDevice(it) }
            .filter {
                (it.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (it.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            }

    private fun refreshDevices() {
        val list = controllers()
        val cur = activeDevice
        if (list.none { it.id == cur?.id }) {
            activeDevice = list.firstOrNull()
        }
        updateDeviceCard()
    }

    private fun cycleDevice() {
        val list = controllers()
        if (list.size < 2) return
        val idx = list.indexOfFirst { it.id == activeDevice?.id }
        activeDevice = list[(idx + 1) % list.size]
        updateDeviceCard()
    }

    private fun hex(v: Int): String = String.format(Locale.US, "%04X", v)

    private fun updateDeviceCard() {
        val d = activeDevice
        if (d == null) {
            deviceTitle.text = "Sin mando detectado"
            deviceInfo.text = "Conéctalo por Bluetooth o USB y mueve un stick."
            return
        }
        deviceTitle.text = d.name
        val sb = StringBuilder()
        sb.append("ID ${d.id} · VID ${hex(d.vendorId)} · PID ${hex(d.productId)}")
        sb.append("\nEjes: ${d.motionRanges.size}")
        val bat = batteryText(d)
        if (bat != null) sb.append(" · $bat")
        val v = vibratorOf(d)
        sb.append(" · Vibración: ${if (v != null && v.hasVibrator()) "sí" else "no"}")
        deviceInfo.text = sb.toString()
    }

    private fun batteryText(d: InputDevice): String? {
        if (Build.VERSION.SDK_INT < 31) return null
        val b = d.batteryState
        if (!b.isPresent) return null
        val c = b.capacity
        return if (c.isNaN()) "Batería: ?" else "Batería ${(c * 100).toInt()}%"
    }

    @Suppress("DEPRECATION")
    private fun vibratorOf(d: InputDevice): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) d.vibratorManager.defaultVibrator else d.vibrator

    private fun rumble(strong: Boolean) {
        val d = activeDevice
        val v = if (d != null) vibratorOf(d) else null
        if (v == null || !v.hasVibrator()) {
            toast("Este mando no expone vibración a Android (por Bluetooth suele pasar).")
            return
        }
        val amp = if (v.hasAmplitudeControl()) (if (strong) 255 else 90) else VibrationEffect.DEFAULT_AMPLITUDE
        v.vibrate(VibrationEffect.createOneShot(if (strong) 600L else 300L, amp))
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    // ───────────────────────── registro ─────────────────────────

    private fun addLog(s: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        log.add(0, "$t  $s")
        while (log.size > 80) log.removeAt(log.size - 1)
        logText?.text = log.joinToString("\n")
    }

    private fun f(v: Float): String = String.format(Locale.US, "%+.2f", v)

    private fun updateReadouts() {
        val s = state
        readouts.text = "L   ${f(s.lx)} ${f(s.ly)}\n" +
            "R   ${f(s.rx)} ${f(s.ry)}\n" +
            "LT  ${f(s.lt)}   RT ${f(s.rt)}\n" +
            "Salida: $lastOutput\n" +
            "Eventos/s: $hz"
    }

    // ───────────────────────── UI: piezas ─────────────────────────

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.typeface = Typeface.DEFAULT_BOLD
        return t
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = Theme.rounded(Theme.CARD, dpf(16f), Theme.STROKE, dp(1))
        c.setPadding(dp(16), dp(14), dp(16), dp(14))
        return c
    }

    private fun lp(top: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(MATCH, WRAP)
        p.topMargin = top
        return p
    }

    private fun button(text: String, onClick: () -> Unit): TextView {
        val b = TextView(this)
        b.text = text
        b.gravity = Gravity.CENTER
        b.textSize = 14f
        b.setTextColor(Theme.BG)
        b.typeface = Typeface.DEFAULT_BOLD
        b.setPadding(dp(12), dp(12), dp(12), dp(12))
        b.background = Theme.rounded(Theme.ACCENT, dpf(12f))
        b.setOnClickListener { onClick() }
        return b
    }

    private fun page(vararg views: View): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(8), dp(16), dp(16))
        for (v in views) col.addView(v, lp(dp(12)))
        val sv = ScrollView(this)
        sv.addView(col)
        sv.isFillViewport = true
        return sv
    }

    private fun sliderRow(
        title: String, lo: Float, hi: Float, initial: Float,
        fmt: (Float) -> String, onChange: (Float) -> Unit
    ): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        val head = label("", 15f, Theme.TEXT)
        head.text = "$title: ${fmt(initial)}"
        val sb = SeekBar(this)
        sb.max = 100
        sb.progress = ((initial - lo) / (hi - lo) * 100f).toInt()
        sb.progressTintList = ColorStateList.valueOf(Theme.ACCENT)
        sb.thumbTintList = ColorStateList.valueOf(Theme.ACCENT)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = lo + (hi - lo) * p / 100f
                head.text = "$title: ${fmt(v)}"
                if (fromUser) onChange(v)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        row.addView(head)
        row.addView(sb, lp(dp(6)))
        return row
    }

    private fun switchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(label(title, 15f, Theme.TEXT))
        texts.addView(label(sub, 12f, Theme.MUTED))
        row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))
        val sw = Switch(this)
        sw.isChecked = checked
        sw.setOnCheckedChangeListener { _, b -> onChange(b) }
        row.addView(sw)
        return row
    }

    // ───────────────────────── UI: estructura ─────────────────────────

    private fun buildHeader(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(20), dp(16), dp(20), dp(4))
        col.addView(label("Xbox Controller Modder", 24f, Theme.TEXT, true))
        col.addView(label("Prueba, calibra y remapea tu mando · v0.2", 13f, Theme.MUTED))
        return col
    }

    private fun buildTabBar(): View {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.setBackgroundColor(Theme.CARD)
        val names = listOf("🎮\nMando", "🎚\nAjustes", "🔀\nMapeo", "📜\nRegistro")
        names.forEachIndexed { i, n ->
            val t = TextView(this)
            t.text = n
            t.gravity = Gravity.CENTER
            t.textSize = 12f
            t.setPadding(0, dp(10), 0, dp(10))
            t.setOnClickListener { showTab(i) }
            tabViews.add(t)
            bar.addView(t, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
        return bar
    }

    private fun showTab(i: Int) {
        currentTab = i
        content.removeAllViews()
        val page = when (i) {
            0 -> mandoPage
            1 -> buildSettings()
            2 -> buildRemap()
            else -> buildLog()
        }
        content.addView(page, FrameLayout.LayoutParams(MATCH, MATCH))
        tabViews.forEachIndexed { k, t ->
            t.setTextColor(if (k == i) Theme.ACCENT else Theme.MUTED)
            t.typeface = if (k == i) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    private fun buildMando(): View {
        deviceTitle = label("Buscando mando…", 18f, Theme.TEXT, true)
        deviceInfo = label("", 13f, Theme.MUTED)
        deviceInfo.setPadding(0, dp(4), 0, 0)
        val hint = label("Toca para cambiar de mando", 11f, Theme.MUTED)
        hint.setPadding(0, dp(6), 0, 0)

        val devCard = card()
        devCard.addView(deviceTitle)
        devCard.addView(deviceInfo)
        devCard.addView(hint)
        devCard.setOnClickListener { cycleDevice() }

        controllerView = ControllerView(this)
        controllerView.state = state
        controllerView.deadzone = prefs.deadzone
        val padCard = card()
        padCard.addView(controllerView, LinearLayout.LayoutParams(MATCH, WRAP))

        readouts = label("", 14f, Theme.TEXT)
        readouts.typeface = Typeface.MONOSPACE
        val readCard = card()
        readCard.addView(label("Entrada en vivo", 12f, Theme.MUTED))
        readCard.addView(readouts, lp(dp(6)))

        val rumbleRow = LinearLayout(this)
        rumbleRow.orientation = LinearLayout.HORIZONTAL
        val lpL = LinearLayout.LayoutParams(0, WRAP, 1f)
        lpL.rightMargin = dp(6)
        val lpR = LinearLayout.LayoutParams(0, WRAP, 1f)
        lpR.leftMargin = dp(6)
        rumbleRow.addView(button("Vibración suave") { rumble(false) }, lpL)
        rumbleRow.addView(button("Vibración fuerte") { rumble(true) }, lpR)

        updateDeviceCard()
        return page(devCard, padCard, readCard, rumbleRow)
    }

    private fun buildSettings(): View {
        val dz = sliderRow("Zona muerta", 0f, 0.40f, prefs.deadzone, { "${(it * 100).toInt()}%" }) {
            prefs.deadzone = it
            controllerView.deadzone = it
        }
        val sens = sliderRow("Sensibilidad", 0.5f, 1.5f, prefs.sensitivity, { "${(it * 100).toInt()}%" }) {
            prefs.sensitivity = it
        }
        val sliders = card()
        sliders.addView(dz)
        sliders.addView(sens, lp(dp(20)))

        val sw1 = switchRow("Invertir Y del stick derecho", "Útil para cámaras estilo avión", prefs.invertY) {
            prefs.invertY = it
        }
        val sw2 = switchRow("Intercambiar sticks", "Izquierdo ↔ derecho", prefs.swapSticks) {
            prefs.swapSticks = it
        }
        val switches = card()
        switches.addView(sw1)
        switches.addView(sw2, lp(dp(16)))

        val tip = label(
            "Estos ajustes se aplican a la vista en vivo de esta app. Android no permite reprogramar el mando para otros juegos sin root.",
            12f, Theme.MUTED
        )
        val reset = button("Restablecer valores") {
            prefs.resetSettings()
            controllerView.deadzone = prefs.deadzone
            showTab(1)
        }
        return page(sliders, switches, tip, reset)
    }

    private fun buildRemap(): View {
        val intro = label(
            "Reasigna botones dentro de esta app. El resultado se ve en «Salida» (pestaña Mando) y en el Registro. Android no permite remapear para otros juegos sin root.",
            13f, Theme.MUTED
        )
        val list = card()
        val map = prefs.remap
        for ((code, name) in remapButtons) {
            val target = map[code]
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(10), 0, dp(10))
            row.setOnClickListener { pickTarget(code, name) }
            row.addView(label(name, 16f, Theme.TEXT, true), LinearLayout.LayoutParams(0, WRAP, 1f))
            val tName = if (target == null) "sin cambios" else if (target == 0) "desactivado" else buttonName(target)
            row.addView(label("→ $tName", 15f, if (target == null) Theme.MUTED else Theme.ACCENT))
            list.addView(row)
        }
        val reset = button("Quitar todos los mapeos") {
            prefs.remap = HashMap()
            showTab(2)
        }
        return page(intro, list, reset)
    }

    private fun pickTarget(code: Int, name: String) {
        val options = remapButtons + Pair(0, "Desactivado")
        val names = options.map { it.second }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("«$name» enviará…")
            .setItems(names) { _, which ->
                val tgt = options[which].first
                val m = HashMap(prefs.remap)
                if (tgt == code) m.remove(code) else m[code] = tgt
                prefs.remap = m
                showTab(2)
            }
            .show()
    }

    private fun buildLog(): View {
        val t = label(
            if (log.isEmpty()) "Aún no hay eventos. Pulsa botones del mando." else log.joinToString("\n"),
            13f, Theme.TEXT
        )
        t.typeface = Typeface.MONOSPACE
        logText = t
        val clear = button("Limpiar registro") {
            log.clear()
            logText?.text = "Registro vacío."
        }
        val logCard = card()
        logCard.addView(t)
        return page(clear, logCard)
    }
}
