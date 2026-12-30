package com.fokus.launcher.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val category: Int = -1,
    val accentColorArgb: Int = 0xFFE2E8F0.toInt(),
    val secondaryColorArgb: Int = 0xFF94A3B8.toInt(),
    val glyphKey: String = "",
    val orbVariant: Int = 0,
    val iconBitmap: ImageBitmap? = null,
    val monochromeBitmap: ImageBitmap? = null
) {
    val id: String = "$packageName/$activityName"

    val firstLetter: Char = run {
        val ch = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
        if (ch in 'A'..'Z') ch else '#'
    }
}
