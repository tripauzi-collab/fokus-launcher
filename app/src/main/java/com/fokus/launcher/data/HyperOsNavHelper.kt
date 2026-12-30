package com.fokus.launcher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Helper for Xiaomi HyperOS system-wide 3-button nav bar hiding (`force_fsg_nav_bar`).
 * Requires one-time non-root ADB / Shizuku permission:
 *   pm grant com.fokus.launcher android.permission.WRITE_SECURE_SETTINGS
 */
object HyperOsNavHelper {

    const val GRANT_PERMISSION_CMD =
        "pm grant com.fokus.launcher android.permission.WRITE_SECURE_SETTINGS"

    const val DIRECT_HIDE_CMD =
        "settings put global force_fsg_nav_bar 1"

    private const val KEY_FORCE_FSG_NAV_BAR = "force_fsg_nav_bar"

    fun hasWriteSecureSettings(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isGlobalNavBarHidden(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, KEY_FORCE_FSG_NAV_BAR, 0) == 1
        }.getOrDefault(false)
    }

    fun setGlobalNavBarHidden(context: Context, hidden: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
            Settings.Global.putInt(
                context.contentResolver,
                KEY_FORCE_FSG_NAV_BAR,
                if (hidden) 1 else 0
            )
        }.getOrDefault(false)
    }
}
