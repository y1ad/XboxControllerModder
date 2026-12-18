package com.example.xboxcontrollermodder

import android.app.Activity
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var events: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 36, 28, 24) }
        status = TextView(this).apply { textSize = 22f; text = "Xbox Controller Modder" }
        details = TextView(this).apply { textSize = 16f; setPadding(0, 20, 0, 20) }
        events = TextView(this).apply { textSize = 15f; text = "Pulsa botones o mueve los sticks para probarlos.\n" }
        root.addView(status)
        root.addView(details)
        root.addView(events)
        setContentView(ScrollView(this).apply { addView(root) })
        refreshDevices()
    }

    override fun onResume() { super.onResume(); refreshDevices() }

    private fun refreshDevices() {
        val controllers = InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }
            .filter { (it.sources and (InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_JOYSTICK)) != 0 }
        details.text = if (controllers.isEmpty()) {
            "No se detecta un mando. Conéctalo desde Ajustes > Bluetooth y vuelve aquí."
        } else controllers.joinToString("\n\n") {
            "${it.name}\nID: ${it.id}\nDescriptor: ${it.descriptor}\nBluetooth/USB: Android lo presenta como dispositivo de entrada"
        }
        status.text = if (controllers.isEmpty()) "Control no detectado" else "Control detectado (${controllers.size})"
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        events.text = "Botón: ${KeyEvent.keyCodeToString(keyCode)}\nDispositivo: ${event.device?.name ?: "Desconocido"}\n\n" + events.text.take(2500)
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
            val d = event.device
            val lines = mutableListOf<String>()
            d?.motionRanges?.forEach { range ->
                val value = event.getAxisValue(range.axis)
                lines.add("${MotionEvent.axisToString(range.axis)}: ${"%.2f".format(value)}")
            }
            events.text = "Ejes:\n${lines.distinct().joinToString("\n")}\n\n" + events.text.take(1800)
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}
