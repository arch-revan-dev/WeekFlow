package com.weekflow.app.core.util

import androidx.compose.ui.graphics.Color
import com.weekflow.app.core.designsystem.IosBlue
import java.util.concurrent.ConcurrentHashMap

object ColorParser {

    private const val MAX_CACHE_SIZE = 256
    private val cache = ConcurrentHashMap<String, Color>()

    fun parseHexColor(hex: String?, fallback: Color = IosBlue): Color {
        if (hex.isNullOrBlank()) return fallback
        val trimmed = hex.trim()
        cache[trimmed]?.let { return it }

        val clean = if (trimmed.startsWith("#")) trimmed.substring(1) else trimmed
        val parsed = try {
            when (clean.length) {
                6 -> {
                    val r = clean.substring(0, 2).toInt(16)
                    val g = clean.substring(2, 4).toInt(16)
                    val b = clean.substring(4, 6).toInt(16)
                    Color(r, g, b)
                }
                8 -> {
                    val a = clean.substring(0, 2).toInt(16)
                    val r = clean.substring(2, 4).toInt(16)
                    val g = clean.substring(4, 6).toInt(16)
                    val b = clean.substring(6, 8).toInt(16)
                    Color(r, g, b, a)
                }
                else -> return fallback
            }
        } catch (_: Exception) {
            return fallback
        }
        if (cache.size >= MAX_CACHE_SIZE) {
            cache.clear()
        }
        cache[trimmed] = parsed
        return parsed
    }
}
