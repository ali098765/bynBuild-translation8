package com.motarjama.app.overlay

import android.content.Context

/** Adapter: only what the floating window reads. */
enum class CaptionMode { TRANSLATION, BOTH, ORIGINAL }

class AppSettings(context: Context) {
    private val cfg = context.getSharedPreferences("overlay", Context.MODE_PRIVATE)
    var captionMode = CaptionMode.TRANSLATION
    val fontSize = 18
    val bgOpacity = 0.7f
    val normalizedTargetLanguage get() = cfg.getString("lang", "ar")!!
    val normalizedPairLanguage: String? = null
    val isAutoTwoWay = false
    val canSwapDirection = true
    fun directionLabel() = "→ " + Languages.shortNameFor(normalizedTargetLanguage)
    var overlayX = cfg.getFloat("x", Float.NaN).let { if (it.isNaN()) Int.MIN_VALUE else it.toInt() }
    var overlayY = cfg.getFloat("y", Float.NaN).let { if (it.isNaN()) Int.MIN_VALUE else it.toInt() }
    var overlayWidth = cfg.getFloat("w", Float.NaN).let { if (it.isNaN()) Int.MIN_VALUE else it.toInt() }
    var overlayHeight = cfg.getFloat("h", Float.NaN).let { if (it.isNaN()) Int.MIN_VALUE else it.toInt() }
    fun saveMode() = cfg.edit().putFloat("mode", captionMode.ordinal.toFloat()).apply()

    companion object {
        fun saveOverlayGeometry(context: Context, x: Int, y: Int, width: Int, height: Int) {
            val c = context.getSharedPreferences("overlay", Context.MODE_PRIVATE).edit()
            listOf("x" to x, "y" to y, "w" to width, "h" to height).forEach { c.putFloat(it.first, it.second.toFloat()) }
            c.apply()
        }
    }
}
