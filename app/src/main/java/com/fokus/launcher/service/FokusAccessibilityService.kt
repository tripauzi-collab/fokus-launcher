package com.fokus.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent

class FokusAccessibilityService : AccessibilityService() {

    private var edgeGestureManager: EdgeGestureOverlayManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        edgeGestureManager = EdgeGestureOverlayManager(
            context = this,
            onBack = { performBack() },
            onHome = { performHome() },
            onRecents = { performRecents() }
        )
        syncOverlayFromPrefs()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Unused — service only performs explicit user-triggered global actions & passive edge gestures.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        edgeGestureManager?.detach()
        edgeGestureManager = null
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        edgeGestureManager?.detach()
        edgeGestureManager = null
        instance = null
        super.onDestroy()
    }

    fun syncOverlayFromPrefs() {
        val prefs = getSharedPreferences("fokus_launcher_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("edge_nav_gestures", true)
        val edgeWidthDp = prefs.getFloat("edge_gesture_sensitivity", 20f)
        setEdgeGesturesConfig(enabled, edgeWidthDp)
    }

    fun setEdgeGesturesConfig(enabled: Boolean, edgeWidthDp: Float) {
        val manager = edgeGestureManager ?: return
        if (enabled) {
            manager.attach(edgeWidthDp)
        } else {
            manager.detach()
        }
    }

    fun setLauncherEdgeSuppression(suppressRight: Boolean, suppressBottom: Boolean) {
        edgeGestureManager?.setLauncherEdgeSuppression(
            suppressRight = suppressRight,
            suppressBottom = suppressBottom
        )
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun performLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun performExpandNotifications(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    }

    companion object {
        @Volatile
        var instance: FokusAccessibilityService? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }
}
