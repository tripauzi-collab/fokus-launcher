package com.fokus.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class FokusAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var edgeGestureManager: EdgeGestureOverlayManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        runCatching {
            edgeGestureManager = EdgeGestureOverlayManager(
                serviceContext = this,
                onBack = { performBack() },
                onHome = { performHome() },
                onRecents = { performRecents() }
            )
            // Defer overlay attach until AccessibilityManager finishes binding cleanly
            mainHandler.post {
                runCatching { syncOverlayFromPrefs() }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Unused — service only performs explicit user-triggered global actions & passive edge gestures.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { edgeGestureManager?.detach() }
        edgeGestureManager = null
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { edgeGestureManager?.detach() }
        edgeGestureManager = null
        instance = null
        super.onDestroy()
    }

    fun syncOverlayFromPrefs() {
        runCatching {
            val prefs = getSharedPreferences("fokus_launcher_prefs", Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean("edge_nav_gestures", true)
            val edgeWidthDp = prefs.getFloat("edge_gesture_sensitivity", 20f)
            setEdgeGesturesConfig(enabled, edgeWidthDp)
        }
    }

    fun setEdgeGesturesConfig(enabled: Boolean, edgeWidthDp: Float) {
        runCatching {
            val manager = edgeGestureManager ?: return
            if (enabled) {
                manager.attach(edgeWidthDp)
            } else {
                manager.detach()
            }
        }
    }

    fun setLauncherEdgeSuppression(
        suppressLeft: Boolean,
        suppressRight: Boolean,
        suppressBottom: Boolean
    ) {
        runCatching {
            edgeGestureManager?.setLauncherEdgeSuppression(
                suppressLeft = suppressLeft,
                suppressRight = suppressRight,
                suppressBottom = suppressBottom
            )
        }
    }

    fun performBack(): Boolean = runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }.getOrDefault(false)

    fun performHome(): Boolean = runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }.getOrDefault(false)

    fun performRecents(): Boolean = runCatching { performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)

    fun performLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) }.getOrDefault(false)
        } else {
            false
        }
    }

    fun performExpandNotifications(): Boolean {
        return runCatching { performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) }.getOrDefault(false)
    }

    companion object {
        @Volatile
        var instance: FokusAccessibilityService? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }
}
