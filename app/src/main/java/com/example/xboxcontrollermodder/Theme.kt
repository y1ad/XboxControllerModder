package com.example.xboxcontrollermodder

import android.content.Context
import android.graphics.drawable.GradientDrawable

object Theme {
    val BG = 0xFF0E1116.toInt()
    val CARD = 0xFF181D25.toInt()
    val CARD_HI = 0xFF222936.toInt()
    val STROKE = 0xFF2B3342.toInt()
    val TEXT = 0xFFE8ECF2.toInt()
    val MUTED = 0xFF8C97A8.toInt()
    val ACCENT = 0xFF5DC21E.toInt()
    val RED = 0xFFE5484D.toInt()
    val BLUE = 0xFF3E8BFF.toInt()
    val YELLOW = 0xFFF5C518.toInt()

    fun rounded(color: Int, radiusPx: Float, strokeColor: Int = 0, strokePx: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusPx
            if (strokePx > 0) setStroke(strokePx, strokeColor)
        }
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density
