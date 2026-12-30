# Keep enum names/values for SharedPreferences persistence
-keepclassmembers enum com.fokus.launcher.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep AccessibilityService & EdgeGestureOverlayManager intact
-keep class com.fokus.launcher.service.FokusAccessibilityService { *; }
-keep class com.fokus.launcher.service.EdgeGestureOverlayManager { *; }
-keep class com.fokus.launcher.service.EdgeGestureOverlayManager$* { *; }
