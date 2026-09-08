package org.tirasweel.kintrelogger.data.model

import androidx.compose.ui.graphics.Color

enum class BodyPart(val displayName: String, val colorHex: Long) {
    CHEST("胸", 0xFFE53935),       // Red
    BACK("背中", 0xFF1E88E5),      // Blue
    LEGS("脚", 0xFF43A047),       // Green
    SHOULDERS("肩", 0xFFFB8C00),  // Orange
    ARMS("腕", 0xFF8E24AA),       // Purple
    ABS("腹筋", 0xFF00ACC1),      // Cyan
    OTHER("その他", 0xFF757575);   // Grey

    val color: Color
        get() = Color(colorHex)

    companion object {
        fun fromString(name: String?): BodyPart {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER
        }
    }
}
