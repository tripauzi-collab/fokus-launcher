package com.fokus.launcher.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val iconBitmap: ImageBitmap? = null
) {
    val id: String = "$packageName/$activityName"

    val firstLetter: Char = run {
        val ch = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
        if (ch in 'A'..'Z') ch else '#'
    }
}
