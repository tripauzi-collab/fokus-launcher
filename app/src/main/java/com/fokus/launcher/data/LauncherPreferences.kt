package com.fokus.launcher.data

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class LauncherTemplate(
    val label: String,
    val subtitle: String
) {
    COASTLINE_NOIR(
        label = "Coastline Noir",
        subtitle = "Widget vertikal IT'S <HARI> besar, pantai gelap, pintasan super clean"
    ),
    CRIMSON_CARBON(
        label = "Crimson Carbon",
        subtitle = "Karbon 3D gelap, tanggal 31ˢᵗ besar, hari merah + bulan outline"
    ),
    NORDIC_FOG(
        label = "Nordic Fog",
        subtitle = "Hutan kabut monokrom, jam hitam raksasa & kontrol musik super clean"
    ),
    NOIR_SIGNAL(
        label = "Noir Signal",
        subtitle = "Gelombang aluminium gelap aksen amber, jam solid-outline monumental & grid Swiss"
    ),
    KYOTO_PAPER(
        label = "Kyoto Paper",
        subtitle = "Poster editorial kabut sumi-e terang, tanggal raksasa, kapsul jam & timeline 24 jam"
    ),
    CHRONO_NOIR(
        label = "Chrono Noir",
        subtitle = "Brushed titanium AMOLED pekat, dial kronograf Bauhaus presisi & indikator baterai"
    ),
    DYNAMIC_SKY(
        label = "Horizon Sky",
        subtitle = "Atmosfer langit dinamis real-time (subuh → pagi → siang → senja → malam AMOLED), 0% GPU standby"
    ),
    IOS_GLASS(
        label = "Liquid Glass",
        subtitle = "Gaya iPhone iOS 26 — jam vertikal kaca refraktif raksasa di atas lipatan obsidian-jingga (super clean)"
    ),
    POMODORO_PORTRAIT(
        label = "Lumina Pomodoro",
        subtitle = "Portrait — dial jam 60-tick champagne hangat & kontrol melingkar tenang, 100% bebas aplikasi"
    ),
    POMODORO_LANDSCAPE(
        label = "Analog Klasik Pomodoro",
        subtitle = "Landscape — jam meja mekanik klasik dengan bezel emas antik, angka serif & jarum Dauphine (geser atas tetap konsisten)"
    );

    val isPomodoro: Boolean
        get() = this == POMODORO_PORTRAIT || this == POMODORO_LANDSCAPE

    val isLandscape: Boolean
        get() = this == POMODORO_LANDSCAPE
}

enum class HomeFavoritesStyle(val label: String, val subtitle: String) {
    HIDDEN(
        label = "Bersih Total (Default)",
        subtitle = "Layar utama 100% bersih tanpa titik maupun pintasan aplikasi"
    ),
    DOTS(
        label = "Titik Minimalis",
        subtitle = "Titik-titik presisi kecil di bawah — ketuk titik untuk buka aplikasi favorit"
    ),
    CLASSIC(
        label = "Klasik (Daftar / Ikon)",
        subtitle = "Tampilkan ikon atau daftar teks aplikasi favorit di layar utama"
    )
}

enum class PomodoroPhase(val label: String) {
    FOCUS("FOKUS"),
    SHORT_BREAK("ISTIRAHAT"),
    LONG_BREAK("ISTIRAHAT PANJANG")
}

enum class IconStyle(val label: String, val subtitle: String) {
    ORBIT_DOTS(
        label = "Orbit Bulat • Animasi",
        subtitle = "Bola & cincin orbit minimalis dengan warna khas tiap app + animasi halus"
    ),
    LINE_VECTOR(
        label = "Garis Minimalis • Vector",
        subtitle = "Ikon garis tipis vector murni super tajam — rapi & bebas bentuk pecah"
    ),
    GLASS_CAPSULE(
        label = "Kapsul Kaca • Dark Glass",
        subtitle = "Logo asli dikemas rapi dalam kapsul kaca gelap seragam + aura warna"
    ),
    MONO_BADGE(
        label = "Monokrom Bersih",
        subtitle = "Lencana lingkaran gelap minimalis dengan simbol putih murni seragam"
    ),
    ORIGINAL(
        label = "Asli Rapi",
        subtitle = "Ikon warna asli dipotong seragam dalam bingkai squircle halus"
    )
}

enum class FontPreset(val label: String, val vibe: String) {
    JAKARTA("Plus Jakarta Sans", "Modern & Bersih"),
    SORA("Sora", "Geometris Tegas"),
    SPACE_GROTESK("Space Grotesk", "Minimalis Tech"),
    MONTSERRAT("Montserrat", "Editorial Klasik"),
    OSWALD("Oswald", "Tinggi Condensed"),
    MONOSPACE("Monospace", "Gaya Terminal")
}

enum class FontWeightPreset(val label: String, val weight: FontWeight) {
    REGULAR("Normal", FontWeight.Normal),
    MEDIUM("Sedang", FontWeight.Medium),
    SEMIBOLD("Tebal", FontWeight.SemiBold),
    BOLD("Sangat Tebal", FontWeight.Bold)
}

enum class ThemeMode(val label: String) {
    AMOLED("AMOLED Hitam"),
    DARK("Gelap"),
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang")
}

enum class AccentPreset(val label: String, val hex: Long) {
    MONO("Monokrom", 0xFFF5F3EF),
    CRIMSON("Merah Crimson", 0xFFE53935),
    AMBER("Emas Hangat", 0xFFE0A96D),
    SKY("Biru Langit", 0xFF38BDF8),
    SAGE("Hijau Sage", 0xFF4ADE80)
}

enum class GestureSlot(val key: String) {
    SWIPE_UP("swipe_up"),
    SWIPE_DOWN("swipe_down"),
    DOUBLE_TAP("double_tap"),
    BOTTOM_SWIPE_LEFT("bottom_swipe_left"),
    BOTTOM_SWIPE_RIGHT("bottom_swipe_right"),
    CORNER_BOTTOM_LEFT("corner_bottom_left"),
    CORNER_BOTTOM_RIGHT("corner_bottom_right"),
    CORNER_TOP_LEFT("corner_top_left"),
    CORNER_TOP_RIGHT("corner_top_right")
}

enum class GestureAction(val label: String) {
    LAUNCH_APP("Buka Aplikasi Langsung..."),
    QUICK_GOOGLE_SEARCH("Cari Cepat di Google"),
    OPEN_GOOGLE_LENS("Scan Kamera / Google Lens (QRIS)"),
    OPEN_VOICE_SEARCH("Pencarian Suara Google"),
    LOCK_SCREEN("Kunci Layar (Lock Screen)"),
    TOGGLE_FLASHLIGHT("Nyalakan / Matikan Senter"),
    OPEN_CAMERA("Buka Kamera"),
    OPEN_DRAWER("Buka App Drawer"),
    OPEN_SEARCH("Buka Fokus Spotlight"),
    EXPAND_NOTIFICATIONS("Tarik Notifikasi"),
    MEDIA_PLAY_PAUSE("Putar / Jeda Musik"),
    MEDIA_NEXT("Lagu Berikutnya"),
    OPEN_WIFI_SETTINGS("Pengaturan Wi-Fi"),
    OPEN_BLUETOOTH_SETTINGS("Pengaturan Bluetooth"),
    OPEN_HOTSPOT_SETTINGS("Pengaturan Hotspot"),
    OPEN_DND_SETTINGS("Mode Hening / Suara (DND)"),
    OPEN_FOCUS_HUB("Buka Pomodoro Portrait (Lumina)"),
    OPEN_POMODORO_LANDSCAPE("Buka Pomodoro Landscape (Analog Klasik)"),
    SWITCH_NEXT_TEMPLATE("Ganti Template Berikutnya"),
    OPEN_SETTINGS("Buka Pengaturan"),
    NONE("Tidak Ada")
}

@Immutable
data class FocusTask(
    val id: String,
    val text: String,
    val done: Boolean = false
)

@Immutable
data class LauncherSettings(
    val template: LauncherTemplate = LauncherTemplate.COASTLINE_NOIR,
    val homeFavoritesStyle: HomeFavoritesStyle = HomeFavoritesStyle.HIDDEN,
    val iconStyle: IconStyle = IconStyle.ORBIT_DOTS,
    val animateIcons: Boolean = true,
    val fontPreset: FontPreset = FontPreset.SORA,
    val fontWeightPreset: FontWeightPreset = FontWeightPreset.BOLD,
    val menuFontSizeSp: Float = 18.0f,
    val iconSizeDp: Float = 44.0f,
    val heroScale: Float = 1.12f,
    val clockScale: Float = 1.22f,
    val dateScale: Float = 1.10f,
    val hideStatusBar: Boolean = true,
    val hideNavBar: Boolean = true,
    val edgeNavGesturesEnabled: Boolean = true,
    val edgeGestureSensitivityDp: Float = 20.0f,
    val hideGlobalNavBar: Boolean = false,
    val swipeSwitchTemplate: Boolean = true,
    val sortFrequentPerLetter: Boolean = true,
    val favoritePackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val customAppLabels: Map<String, String> = emptyMap(),
    val appLaunchCounts: Map<String, Int> = emptyMap(),
    val recentGoogleQueries: List<String> = emptyList(),
    val mindfulPackages: Set<String> = emptySet(),
    val mindfulPauseSeconds: Int = 4,
    val mindfulSavedDate: String = "",
    val mindfulSavedCount: Int = 0,
    val focusTasks: List<FocusTask> = emptyList(),
    val focusTimerEndMillis: Long = 0L,
    val focusTimerPausedRemainingMs: Long = 0L,
    val focusTimerTotalMinutes: Int = 25,
    val focusTimerIsBreak: Boolean = false,
    val focusTimerPhase: PomodoroPhase = PomodoroPhase.FOCUS,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroShortBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val pomodoroDailyGoal: Int = 4,
    val pomodoroAutoStartBreak: Boolean = false,
    val pomodoroKeepScreenOn: Boolean = false,
    val pomodoroVibrateOnFinish: Boolean = true,
    val pomodoroFocusLabel: String = "",
    val focusSessionsDate: String = "",
    val focusSessionsCount: Int = 0,
    val userName: String = "FOKUS",
    val locationTag: String = "INDONESIA",
    val useBuiltInWallpaper: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val accentPreset: AccentPreset = AccentPreset.MONO,
    val showAppIcons: Boolean = true,
    val use24HourClock: Boolean = true,
    val wallpaperDimAlpha: Float = 0.0f,
    val swipeUpAction: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
    val bottomSwipeAction: GestureAction = GestureAction.QUICK_GOOGLE_SEARCH,
    val bottomSwipeRightAction: GestureAction = GestureAction.QUICK_GOOGLE_SEARCH,
    val cornerShortcutsEnabled: Boolean = true,
    val bottomLeftCornerAction: GestureAction = GestureAction.OPEN_GOOGLE_LENS,
    val bottomRightCornerAction: GestureAction = GestureAction.TOGGLE_FLASHLIGHT,
    val topLeftCornerAction: GestureAction = GestureAction.NONE,
    val topRightCornerAction: GestureAction = GestureAction.NONE,
    val gestureAppPackages: Map<String, String> = emptyMap(),
    val musicCapsuleEnabled: Boolean = true,
    val chargingCapsuleEnabled: Boolean = true,
    val silentStatusWhisperEnabled: Boolean = true,
    val pinnedWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
) {
    fun actionFor(slot: GestureSlot): GestureAction = when (slot) {
        GestureSlot.SWIPE_UP -> swipeUpAction
        GestureSlot.SWIPE_DOWN -> swipeDownAction
        GestureSlot.DOUBLE_TAP -> doubleTapAction
        GestureSlot.BOTTOM_SWIPE_LEFT -> bottomSwipeAction
        GestureSlot.BOTTOM_SWIPE_RIGHT -> bottomSwipeRightAction
        GestureSlot.CORNER_BOTTOM_LEFT -> bottomLeftCornerAction
        GestureSlot.CORNER_BOTTOM_RIGHT -> bottomRightCornerAction
        GestureSlot.CORNER_TOP_LEFT -> topLeftCornerAction
        GestureSlot.CORNER_TOP_RIGHT -> topRightCornerAction
    }

    fun appPackageFor(slot: GestureSlot): String? = gestureAppPackages[slot.key]
}

class LauncherPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("fokus_launcher_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun load(): LauncherSettings {
        val favsRaw = prefs.getString(KEY_FAVORITES, "") ?: ""
        val favs = favsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val hidden = prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()
        val mindful = prefs.getStringSet(KEY_MINDFUL_PKGS, emptySet())?.toSet() ?: emptySet()

        var doubleTap = enumValueOrDefault(prefs.getString(KEY_DOUBLE_TAP, null), GestureAction.LOCK_SCREEN)
        if (!prefs.getBoolean(KEY_MIGRATED_V21_LOCK, false)) {
            if (doubleTap == GestureAction.OPEN_SEARCH) {
                doubleTap = GestureAction.LOCK_SCREEN
            }
            prefs.edit()
                .putString(KEY_DOUBLE_TAP, doubleTap.name)
                .putBoolean(KEY_MIGRATED_V21_LOCK, true)
                .apply()
        }

        // Smoothly migrate removed templates into current flagship templates
        val savedTemplateRaw = prefs.getString(KEY_TEMPLATE, null)
        val template = when (savedTemplateRaw) {
            "OBSIDIAN_PEAK" -> LauncherTemplate.NOIR_SIGNAL
            "KYOTO_MONOLITH", "CUPERTINO_GLASS" -> LauncherTemplate.KYOTO_PAPER
            "ECLIPSE_HORIZON", "TITANIUM_DECK" -> LauncherTemplate.CHRONO_NOIR
            "FOCUS_STUDIO" -> LauncherTemplate.POMODORO_PORTRAIT
            else -> enumValueOrDefault(savedTemplateRaw, LauncherTemplate.COASTLINE_NOIR)
        }

        // One-time upgrade to the new Orbit Bulat animated icon engine for v2.5.0
        var iconStyle = enumValueOrDefault(prefs.getString(KEY_ICON_STYLE, null), IconStyle.ORBIT_DOTS)
        if (!prefs.getBoolean(KEY_MIGRATED_V25_ICONS, false)) {
            iconStyle = IconStyle.ORBIT_DOTS
            prefs.edit()
                .putString(KEY_ICON_STYLE, iconStyle.name)
                .putBoolean(KEY_MIGRATED_V25_ICONS, true)
                .apply()
        }

        // One-time migration for v3.4.0: ultra-clean Home screen without bottom dots or app shortcuts
        var homeFavStyle = enumValueOrDefault(
            prefs.getString(KEY_HOME_FAV_STYLE, null),
            HomeFavoritesStyle.HIDDEN
        )
        if (!prefs.getBoolean(KEY_MIGRATED_V34_CLEAN_HOME, false)) {
            homeFavStyle = HomeFavoritesStyle.HIDDEN
            prefs.edit()
                .putString(KEY_HOME_FAV_STYLE, homeFavStyle.name)
                .putBoolean(KEY_MIGRATED_V34_CLEAN_HOME, true)
                .apply()
        }

        val savedIsBreak = prefs.getBoolean(KEY_FOCUS_TIMER_IS_BREAK, false)
        val savedPhase = enumValueOrDefault(
            prefs.getString(KEY_FOCUS_TIMER_PHASE, null),
            if (savedIsBreak) PomodoroPhase.SHORT_BREAK else PomodoroPhase.FOCUS
        )

        val savedBottomSwipeLeft = enumValueOrDefault(
            prefs.getString(KEY_BOTTOM_SWIPE, null),
            GestureAction.QUICK_GOOGLE_SEARCH
        )
        val savedBottomSwipeRight = enumValueOrDefault(
            prefs.getString(KEY_BOTTOM_SWIPE_RIGHT, null),
            savedBottomSwipeLeft
        )

        return LauncherSettings(
            template = template,
            homeFavoritesStyle = homeFavStyle,
            iconStyle = iconStyle,
            animateIcons = prefs.getBoolean(KEY_ANIMATE_ICONS, true),
            fontPreset = enumValueOrDefault(prefs.getString(KEY_FONT_PRESET, null), FontPreset.SORA),
            fontWeightPreset = enumValueOrDefault(prefs.getString(KEY_FONT_WEIGHT, null), FontWeightPreset.BOLD),
            menuFontSizeSp = prefs.getFloat(KEY_MENU_FONT_SP, 18.0f).coerceIn(12f, 32f),
            iconSizeDp = prefs.getFloat(KEY_ICON_SIZE_DP, 44.0f).coerceIn(24f, 58f),
            heroScale = prefs.getFloat(KEY_HERO_SCALE, 1.12f).coerceIn(0.75f, 1.50f),
            clockScale = prefs.getFloat(KEY_CLOCK_SCALE, 1.22f).coerceIn(0.70f, 1.80f),
            dateScale = prefs.getFloat(KEY_DATE_SCALE, 1.10f).coerceIn(0.70f, 1.70f),
            hideStatusBar = prefs.getBoolean(KEY_HIDE_STATUS_BAR, true),
            hideNavBar = prefs.getBoolean(KEY_HIDE_NAV_BAR, true),
            edgeNavGesturesEnabled = prefs.getBoolean(KEY_EDGE_NAV_GESTURES, true),
            edgeGestureSensitivityDp = prefs.getFloat(KEY_EDGE_SENSITIVITY, 20.0f).coerceIn(14f, 32f),
            hideGlobalNavBar = prefs.getBoolean(KEY_HIDE_GLOBAL_NAV_BAR, false),
            swipeSwitchTemplate = prefs.getBoolean(KEY_SWIPE_SWITCH_TEMPLATE, true),
            sortFrequentPerLetter = prefs.getBoolean(KEY_SORT_FREQUENT_PER_LETTER, true),
            favoritePackages = favs,
            hiddenPackages = hidden,
            customAppLabels = decodeStringMap(prefs.getString(KEY_CUSTOM_LABELS, null)),
            appLaunchCounts = decodeIntMap(prefs.getString(KEY_LAUNCH_COUNTS, null)),
            recentGoogleQueries = decodeStringList(prefs.getString(KEY_RECENT_GOOGLE, null)),
            mindfulPackages = mindful,
            mindfulPauseSeconds = prefs.getInt(KEY_MINDFUL_SECONDS, 4).coerceIn(3, 8),
            mindfulSavedDate = prefs.getString(KEY_MINDFUL_SAVED_DATE, "") ?: "",
            mindfulSavedCount = prefs.getInt(KEY_MINDFUL_SAVED_COUNT, 0).coerceAtLeast(0),
            focusTasks = decodeFocusTasks(prefs.getString(KEY_FOCUS_TASKS, null)),
            focusTimerEndMillis = prefs.getLong(KEY_FOCUS_TIMER_END, 0L),
            focusTimerPausedRemainingMs = prefs.getLong(KEY_FOCUS_TIMER_PAUSED_MS, 0L).coerceAtLeast(0L),
            focusTimerTotalMinutes = prefs.getInt(KEY_FOCUS_TIMER_MINS, 25).coerceIn(1, 120),
            focusTimerIsBreak = savedPhase != PomodoroPhase.FOCUS,
            focusTimerPhase = savedPhase,
            pomodoroFocusMinutes = prefs.getInt(KEY_POMO_FOCUS_MINS, 25).coerceIn(1, 120),
            pomodoroShortBreakMinutes = prefs.getInt(KEY_POMO_SHORT_BREAK_MINS, 5).coerceIn(1, 60),
            pomodoroLongBreakMinutes = prefs.getInt(KEY_POMO_LONG_BREAK_MINS, 15).coerceIn(5, 60),
            pomodoroDailyGoal = prefs.getInt(KEY_POMO_DAILY_GOAL, 4).coerceIn(1, 12),
            pomodoroAutoStartBreak = prefs.getBoolean(KEY_POMO_AUTO_BREAK, false),
            pomodoroKeepScreenOn = prefs.getBoolean(KEY_POMO_KEEP_SCREEN_ON, false),
            pomodoroVibrateOnFinish = prefs.getBoolean(KEY_POMO_VIBRATE, true),
            pomodoroFocusLabel = prefs.getString(KEY_POMO_LABEL, "") ?: "",
            focusSessionsDate = prefs.getString(KEY_FOCUS_SESSIONS_DATE, "") ?: "",
            focusSessionsCount = prefs.getInt(KEY_FOCUS_SESSIONS_COUNT, 0).coerceAtLeast(0),
            userName = prefs.getString(KEY_USER_NAME, "FOKUS") ?: "FOKUS",
            locationTag = prefs.getString(KEY_LOCATION_TAG, "INDONESIA") ?: "INDONESIA",
            useBuiltInWallpaper = prefs.getBoolean(KEY_BUILTIN_WALLPAPER, true),
            themeMode = enumValueOrDefault(prefs.getString(KEY_THEME, null), ThemeMode.AMOLED),
            accentPreset = enumValueOrDefault(prefs.getString(KEY_ACCENT, null), AccentPreset.MONO),
            showAppIcons = prefs.getBoolean(KEY_SHOW_ICONS, true),
            use24HourClock = prefs.getBoolean(KEY_24H_CLOCK, true),
            wallpaperDimAlpha = prefs.getFloat(KEY_DIM_ALPHA, 0.0f),
            swipeUpAction = enumValueOrDefault(prefs.getString(KEY_SWIPE_UP, null), GestureAction.OPEN_DRAWER),
            swipeDownAction = enumValueOrDefault(prefs.getString(KEY_SWIPE_DOWN, null), GestureAction.EXPAND_NOTIFICATIONS),
            doubleTapAction = doubleTap,
            bottomSwipeAction = savedBottomSwipeLeft,
            bottomSwipeRightAction = savedBottomSwipeRight,
            cornerShortcutsEnabled = prefs.getBoolean(KEY_CORNER_SHORTCUTS, true),
            bottomLeftCornerAction = enumValueOrDefault(prefs.getString(KEY_CORNER_BOTTOM_LEFT, null), GestureAction.OPEN_GOOGLE_LENS),
            bottomRightCornerAction = enumValueOrDefault(prefs.getString(KEY_CORNER_BOTTOM_RIGHT, null), GestureAction.TOGGLE_FLASHLIGHT),
            topLeftCornerAction = enumValueOrDefault(prefs.getString(KEY_CORNER_TOP_LEFT, null), GestureAction.NONE),
            topRightCornerAction = enumValueOrDefault(prefs.getString(KEY_CORNER_TOP_RIGHT, null), GestureAction.NONE),
            gestureAppPackages = decodeStringMap(prefs.getString(KEY_GESTURE_APPS, null)),
            musicCapsuleEnabled = prefs.getBoolean(KEY_MUSIC_CAPSULE, true),
            chargingCapsuleEnabled = prefs.getBoolean(KEY_CHARGING_CAPSULE, true),
            silentStatusWhisperEnabled = prefs.getBoolean(KEY_SILENT_STATUS_WHISPER, true),
            pinnedWidgetId = prefs.getInt(KEY_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        )
    }

    private fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_TEMPLATE, next.template.name)
            .putString(KEY_HOME_FAV_STYLE, next.homeFavoritesStyle.name)
            .putString(KEY_ICON_STYLE, next.iconStyle.name)
            .putBoolean(KEY_ANIMATE_ICONS, next.animateIcons)
            .putString(KEY_FONT_PRESET, next.fontPreset.name)
            .putString(KEY_FONT_WEIGHT, next.fontWeightPreset.name)
            .putFloat(KEY_MENU_FONT_SP, next.menuFontSizeSp)
            .putFloat(KEY_ICON_SIZE_DP, next.iconSizeDp)
            .putFloat(KEY_HERO_SCALE, next.heroScale)
            .putFloat(KEY_CLOCK_SCALE, next.clockScale)
            .putFloat(KEY_DATE_SCALE, next.dateScale)
            .putBoolean(KEY_HIDE_STATUS_BAR, next.hideStatusBar)
            .putBoolean(KEY_HIDE_NAV_BAR, next.hideNavBar)
            .putBoolean(KEY_EDGE_NAV_GESTURES, next.edgeNavGesturesEnabled)
            .putFloat(KEY_EDGE_SENSITIVITY, next.edgeGestureSensitivityDp)
            .putBoolean(KEY_HIDE_GLOBAL_NAV_BAR, next.hideGlobalNavBar)
            .putBoolean(KEY_SWIPE_SWITCH_TEMPLATE, next.swipeSwitchTemplate)
            .putBoolean(KEY_SORT_FREQUENT_PER_LETTER, next.sortFrequentPerLetter)
            .putString(KEY_FAVORITES, next.favoritePackages.joinToString(","))
            .putStringSet(KEY_HIDDEN, next.hiddenPackages)
            .putString(KEY_CUSTOM_LABELS, encodeStringMap(next.customAppLabels))
            .putString(KEY_LAUNCH_COUNTS, encodeIntMap(next.appLaunchCounts))
            .putString(KEY_RECENT_GOOGLE, encodeStringList(next.recentGoogleQueries))
            .putStringSet(KEY_MINDFUL_PKGS, next.mindfulPackages)
            .putInt(KEY_MINDFUL_SECONDS, next.mindfulPauseSeconds)
            .putString(KEY_MINDFUL_SAVED_DATE, next.mindfulSavedDate)
            .putInt(KEY_MINDFUL_SAVED_COUNT, next.mindfulSavedCount)
            .putString(KEY_FOCUS_TASKS, encodeFocusTasks(next.focusTasks))
            .putLong(KEY_FOCUS_TIMER_END, next.focusTimerEndMillis)
            .putLong(KEY_FOCUS_TIMER_PAUSED_MS, next.focusTimerPausedRemainingMs)
            .putInt(KEY_FOCUS_TIMER_MINS, next.focusTimerTotalMinutes)
            .putBoolean(KEY_FOCUS_TIMER_IS_BREAK, next.focusTimerIsBreak)
            .putString(KEY_FOCUS_TIMER_PHASE, next.focusTimerPhase.name)
            .putInt(KEY_POMO_FOCUS_MINS, next.pomodoroFocusMinutes)
            .putInt(KEY_POMO_SHORT_BREAK_MINS, next.pomodoroShortBreakMinutes)
            .putInt(KEY_POMO_LONG_BREAK_MINS, next.pomodoroLongBreakMinutes)
            .putInt(KEY_POMO_DAILY_GOAL, next.pomodoroDailyGoal)
            .putBoolean(KEY_POMO_AUTO_BREAK, next.pomodoroAutoStartBreak)
            .putBoolean(KEY_POMO_KEEP_SCREEN_ON, next.pomodoroKeepScreenOn)
            .putBoolean(KEY_POMO_VIBRATE, next.pomodoroVibrateOnFinish)
            .putString(KEY_POMO_LABEL, next.pomodoroFocusLabel)
            .putString(KEY_FOCUS_SESSIONS_DATE, next.focusSessionsDate)
            .putInt(KEY_FOCUS_SESSIONS_COUNT, next.focusSessionsCount)
            .putString(KEY_USER_NAME, next.userName)
            .putString(KEY_LOCATION_TAG, next.locationTag)
            .putBoolean(KEY_BUILTIN_WALLPAPER, next.useBuiltInWallpaper)
            .putString(KEY_THEME, next.themeMode.name)
            .putString(KEY_ACCENT, next.accentPreset.name)
            .putBoolean(KEY_SHOW_ICONS, next.showAppIcons)
            .putBoolean(KEY_24H_CLOCK, next.use24HourClock)
            .putFloat(KEY_DIM_ALPHA, next.wallpaperDimAlpha)
            .putString(KEY_SWIPE_UP, next.swipeUpAction.name)
            .putString(KEY_SWIPE_DOWN, next.swipeDownAction.name)
            .putString(KEY_DOUBLE_TAP, next.doubleTapAction.name)
            .putString(KEY_BOTTOM_SWIPE, next.bottomSwipeAction.name)
            .putString(KEY_BOTTOM_SWIPE_RIGHT, next.bottomSwipeRightAction.name)
            .putBoolean(KEY_CORNER_SHORTCUTS, next.cornerShortcutsEnabled)
            .putString(KEY_CORNER_BOTTOM_LEFT, next.bottomLeftCornerAction.name)
            .putString(KEY_CORNER_BOTTOM_RIGHT, next.bottomRightCornerAction.name)
            .putString(KEY_CORNER_TOP_LEFT, next.topLeftCornerAction.name)
            .putString(KEY_CORNER_TOP_RIGHT, next.topRightCornerAction.name)
            .putString(KEY_GESTURE_APPS, encodeStringMap(next.gestureAppPackages))
            .putBoolean(KEY_MUSIC_CAPSULE, next.musicCapsuleEnabled)
            .putBoolean(KEY_CHARGING_CAPSULE, next.chargingCapsuleEnabled)
            .putBoolean(KEY_SILENT_STATUS_WHISPER, next.silentStatusWhisperEnabled)
            .putInt(KEY_WIDGET_ID, next.pinnedWidgetId)
            .apply()
    }

    fun cycleTemplate(delta: Int) {
        val entries = LauncherTemplate.entries
        val currentIdx = entries.indexOf(_settings.value.template).coerceAtLeast(0)
        val nextIdx = ((currentIdx + delta) % entries.size + entries.size) % entries.size
        applyTemplate(entries[nextIdx])
    }

    /**
     * Applies a template's visual theme while STRICTLY preserving user toggles like showAppIcons & homeFavoritesStyle!
     */
    fun applyTemplate(template: LauncherTemplate) = update { current ->
        val accent = when (template) {
            LauncherTemplate.CRIMSON_CARBON, LauncherTemplate.CHRONO_NOIR -> AccentPreset.CRIMSON
            LauncherTemplate.NOIR_SIGNAL, LauncherTemplate.IOS_GLASS -> AccentPreset.AMBER
            LauncherTemplate.DYNAMIC_SKY -> AccentPreset.SKY
            LauncherTemplate.POMODORO_PORTRAIT, LauncherTemplate.POMODORO_LANDSCAPE -> AccentPreset.SAGE
            else -> AccentPreset.MONO
        }
        current.copy(
            template = template,
            themeMode = ThemeMode.AMOLED,
            accentPreset = accent,
            useBuiltInWallpaper = true,
            wallpaperDimAlpha = 0.0f
        )
    }

    fun toggleFavorite(packageName: String) = update { current ->
        val nextFavs = if (packageName in current.favoritePackages) {
            current.favoritePackages - packageName
        } else {
            (current.favoritePackages + packageName).take(8)
        }
        current.copy(favoritePackages = nextFavs)
    }

    fun moveFavorite(fromIndex: Int, toIndex: Int) = update { current ->
        val list = current.favoritePackages.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
            return@update current
        }
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        current.copy(favoritePackages = list)
    }

    fun moveFavoriteByDelta(packageName: String, delta: Int) = update { current ->
        val list = current.favoritePackages.toMutableList()
        val idx = list.indexOf(packageName)
        if (idx < 0) return@update current
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return@update current
        val moved = list.removeAt(idx)
        list.add(target, moved)
        current.copy(favoritePackages = list)
    }

    fun setHidden(packageName: String, hidden: Boolean) = update { current ->
        val nextHidden = if (hidden) current.hiddenPackages + packageName else current.hiddenPackages - packageName
        val nextFavs = if (hidden) current.favoritePackages - packageName else current.favoritePackages
        current.copy(hiddenPackages = nextHidden, favoritePackages = nextFavs)
    }

    fun setCustomAppLabel(packageName: String, customLabel: String?) = update { current ->
        val cleaned = customLabel?.trim().orEmpty()
        val next = current.customAppLabels.toMutableMap()
        if (cleaned.isEmpty()) {
            next.remove(packageName)
        } else {
            next[packageName] = cleaned.take(36)
        }
        current.copy(customAppLabels = next)
    }

    fun recordAppLaunch(packageName: String) = update { current ->
        val next = current.appLaunchCounts.toMutableMap()
        val prev = next[packageName] ?: 0
        next[packageName] = (prev + 1).coerceAtMost(99999)
        current.copy(appLaunchCounts = next)
    }

    fun resetAppLaunchCounts() = update { it.copy(appLaunchCounts = emptyMap()) }

    fun recordGoogleQuery(query: String) = update { current ->
        val cleaned = query.trim().take(80)
        if (cleaned.isEmpty()) return@update current
        val next = listOf(cleaned) + current.recentGoogleQueries.filterNot { it.equals(cleaned, ignoreCase = true) }
        current.copy(recentGoogleQueries = next.take(5))
    }

    fun clearGoogleQueries() = update { it.copy(recentGoogleQueries = emptyList()) }

    fun toggleMindfulPackage(packageName: String) = update { current ->
        val next = if (packageName in current.mindfulPackages) {
            current.mindfulPackages - packageName
        } else {
            current.mindfulPackages + packageName
        }
        current.copy(mindfulPackages = next)
    }

    fun setMindfulPauseSeconds(seconds: Int) = update {
        it.copy(mindfulPauseSeconds = seconds.coerceIn(3, 8))
    }

    fun recordMindfulSave(todayIso: String) = update { current ->
        val nextCount = if (current.mindfulSavedDate == todayIso) current.mindfulSavedCount + 1 else 1
        current.copy(
            mindfulSavedDate = todayIso,
            mindfulSavedCount = nextCount
        )
    }

    fun addFocusTask(text: String) = update { current ->
        val cleaned = text.trim().take(80)
        if (cleaned.isEmpty() || current.focusTasks.size >= 6) return@update current
        val next = current.focusTasks + FocusTask(id = UUID.randomUUID().toString(), text = cleaned, done = false)
        current.copy(focusTasks = next)
    }

    fun toggleFocusTask(taskId: String) = update { current ->
        val next = current.focusTasks.map { if (it.id == taskId) it.copy(done = !it.done) else it }
        current.copy(focusTasks = next)
    }

    fun deleteFocusTask(taskId: String) = update { current ->
        current.copy(focusTasks = current.focusTasks.filterNot { it.id == taskId })
    }

    fun clearCompletedFocusTasks() = update { current ->
        current.copy(focusTasks = current.focusTasks.filterNot { it.done })
    }

    fun selectFocusDuration(minutes: Int, isBreak: Boolean = false) = update { current ->
        val clamped = minutes.coerceIn(1, 120)
        val phase = if (isBreak) PomodoroPhase.SHORT_BREAK else PomodoroPhase.FOCUS
        current.copy(
            focusTimerEndMillis = 0L,
            focusTimerPausedRemainingMs = 0L,
            focusTimerTotalMinutes = clamped,
            focusTimerIsBreak = isBreak,
            focusTimerPhase = phase
        )
    }

    fun selectPomodoroPhase(phase: PomodoroPhase) = update { current ->
        val mins = when (phase) {
            PomodoroPhase.FOCUS -> current.pomodoroFocusMinutes
            PomodoroPhase.SHORT_BREAK -> current.pomodoroShortBreakMinutes
            PomodoroPhase.LONG_BREAK -> current.pomodoroLongBreakMinutes
        }.coerceIn(1, 120)
        current.copy(
            focusTimerEndMillis = 0L,
            focusTimerPausedRemainingMs = 0L,
            focusTimerTotalMinutes = mins,
            focusTimerIsBreak = phase != PomodoroPhase.FOCUS,
            focusTimerPhase = phase
        )
    }

    fun nudgePomodoroMinutes(delta: Int) = update { current ->
        val isIdle = current.focusTimerEndMillis <= 0L && current.focusTimerPausedRemainingMs <= 0L
        if (!isIdle) return@update current
        when (current.focusTimerPhase) {
            PomodoroPhase.FOCUS -> {
                val next = (current.focusTimerTotalMinutes + delta).coerceIn(1, 120)
                current.copy(
                    focusTimerTotalMinutes = next,
                    pomodoroFocusMinutes = next
                )
            }
            PomodoroPhase.SHORT_BREAK -> {
                val next = (current.focusTimerTotalMinutes + delta).coerceIn(1, 60)
                current.copy(
                    focusTimerTotalMinutes = next,
                    pomodoroShortBreakMinutes = next
                )
            }
            PomodoroPhase.LONG_BREAK -> {
                val next = (current.focusTimerTotalMinutes + delta).coerceIn(5, 60)
                current.copy(
                    focusTimerTotalMinutes = next,
                    pomodoroLongBreakMinutes = next
                )
            }
        }
    }

    fun startFocusTimer(minutes: Int, isBreak: Boolean = false) = update { current ->
        val clamped = minutes.coerceIn(1, 120)
        val phase = if (isBreak) {
            if (current.focusTimerPhase == PomodoroPhase.LONG_BREAK) PomodoroPhase.LONG_BREAK
            else PomodoroPhase.SHORT_BREAK
        } else {
            PomodoroPhase.FOCUS
        }
        current.copy(
            focusTimerEndMillis = System.currentTimeMillis() + clamped * 60_000L,
            focusTimerPausedRemainingMs = 0L,
            focusTimerTotalMinutes = clamped,
            focusTimerIsBreak = isBreak,
            focusTimerPhase = phase
        )
    }

    fun pauseFocusTimer() = update { current ->
        val remaining = (current.focusTimerEndMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        if (remaining <= 0L) {
            current.copy(focusTimerEndMillis = 0L, focusTimerPausedRemainingMs = 0L)
        } else {
            current.copy(focusTimerEndMillis = 0L, focusTimerPausedRemainingMs = remaining)
        }
    }

    fun resumeFocusTimer() = update { current ->
        val remaining = current.focusTimerPausedRemainingMs
        if (remaining <= 0L) {
            val mins = current.focusTimerTotalMinutes.coerceIn(1, 120)
            current.copy(
                focusTimerEndMillis = System.currentTimeMillis() + mins * 60_000L,
                focusTimerPausedRemainingMs = 0L
            )
        } else {
            current.copy(
                focusTimerEndMillis = System.currentTimeMillis() + remaining,
                focusTimerPausedRemainingMs = 0L
            )
        }
    }

    fun stopFocusTimer() = update { current ->
        val mins = when (current.focusTimerPhase) {
            PomodoroPhase.FOCUS -> current.pomodoroFocusMinutes
            PomodoroPhase.SHORT_BREAK -> current.pomodoroShortBreakMinutes
            PomodoroPhase.LONG_BREAK -> current.pomodoroLongBreakMinutes
        }.coerceIn(1, 120)
        current.copy(
            focusTimerEndMillis = 0L,
            focusTimerPausedRemainingMs = 0L,
            focusTimerTotalMinutes = mins
        )
    }

    fun recordFocusSessionCompleted(todayIso: String) = update { current ->
        val wasFocus = current.focusTimerPhase == PomodoroPhase.FOCUS
        if (wasFocus) {
            val nextCount = if (current.focusSessionsDate == todayIso) current.focusSessionsCount + 1 else 1
            val goal = current.pomodoroDailyGoal.coerceIn(1, 12)
            val nextPhase = if (nextCount % goal == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
            val nextMins = if (nextPhase == PomodoroPhase.LONG_BREAK) {
                current.pomodoroLongBreakMinutes
            } else {
                current.pomodoroShortBreakMinutes
            }.coerceIn(1, 60)
            val nextEnd = if (current.pomodoroAutoStartBreak) {
                System.currentTimeMillis() + nextMins * 60_000L
            } else {
                0L
            }
            current.copy(
                focusTimerEndMillis = nextEnd,
                focusTimerPausedRemainingMs = 0L,
                focusTimerTotalMinutes = nextMins,
                focusTimerIsBreak = true,
                focusTimerPhase = nextPhase,
                focusSessionsDate = todayIso,
                focusSessionsCount = nextCount
            )
        } else {
            val focusMins = current.pomodoroFocusMinutes.coerceIn(1, 120)
            current.copy(
                focusTimerEndMillis = 0L,
                focusTimerPausedRemainingMs = 0L,
                focusTimerTotalMinutes = focusMins,
                focusTimerIsBreak = false,
                focusTimerPhase = PomodoroPhase.FOCUS
            )
        }
    }

    fun setPomodoroFocusMinutes(mins: Int) = update { current ->
        val clamped = mins.coerceIn(1, 120)
        val idleOnFocus = current.focusTimerEndMillis <= 0L &&
            current.focusTimerPausedRemainingMs <= 0L &&
            current.focusTimerPhase == PomodoroPhase.FOCUS
        current.copy(
            pomodoroFocusMinutes = clamped,
            focusTimerTotalMinutes = if (idleOnFocus) clamped else current.focusTimerTotalMinutes
        )
    }

    fun setPomodoroShortBreakMinutes(mins: Int) = update { current ->
        val clamped = mins.coerceIn(1, 60)
        val idleOnShort = current.focusTimerEndMillis <= 0L &&
            current.focusTimerPausedRemainingMs <= 0L &&
            current.focusTimerPhase == PomodoroPhase.SHORT_BREAK
        current.copy(
            pomodoroShortBreakMinutes = clamped,
            focusTimerTotalMinutes = if (idleOnShort) clamped else current.focusTimerTotalMinutes
        )
    }

    fun setPomodoroLongBreakMinutes(mins: Int) = update { current ->
        val clamped = mins.coerceIn(5, 60)
        val idleOnLong = current.focusTimerEndMillis <= 0L &&
            current.focusTimerPausedRemainingMs <= 0L &&
            current.focusTimerPhase == PomodoroPhase.LONG_BREAK
        current.copy(
            pomodoroLongBreakMinutes = clamped,
            focusTimerTotalMinutes = if (idleOnLong) clamped else current.focusTimerTotalMinutes
        )
    }

    fun setPomodoroDailyGoal(goal: Int) = update { it.copy(pomodoroDailyGoal = goal.coerceIn(1, 12)) }
    fun setPomodoroAutoStartBreak(enabled: Boolean) = update { it.copy(pomodoroAutoStartBreak = enabled) }
    fun setPomodoroKeepScreenOn(enabled: Boolean) = update { it.copy(pomodoroKeepScreenOn = enabled) }
    fun setPomodoroVibrateOnFinish(enabled: Boolean) = update { it.copy(pomodoroVibrateOnFinish = enabled) }
    fun setPomodoroFocusLabel(label: String) = update { it.copy(pomodoroFocusLabel = label.take(40)) }
    fun resetFocusSessionsToday() = update { it.copy(focusSessionsCount = 0) }
    fun setHomeFavoritesStyle(style: HomeFavoritesStyle) = update { it.copy(homeFavoritesStyle = style) }

    fun setIconStyle(style: IconStyle) = update { it.copy(iconStyle = style) }
    fun setAnimateIcons(animate: Boolean) = update { it.copy(animateIcons = animate) }
    fun setFontPreset(preset: FontPreset) = update { it.copy(fontPreset = preset) }
    fun setFontWeightPreset(preset: FontWeightPreset) = update { it.copy(fontWeightPreset = preset) }
    fun setMenuFontSizeSp(sp: Float) = update { it.copy(menuFontSizeSp = sp.coerceIn(12f, 32f)) }
    fun setIconSizeDp(dp: Float) = update { it.copy(iconSizeDp = dp.coerceIn(24f, 58f)) }
    fun setHeroScale(scale: Float) = update { it.copy(heroScale = scale.coerceIn(0.75f, 1.50f)) }
    fun setClockScale(scale: Float) = update { it.copy(clockScale = scale.coerceIn(0.70f, 1.80f)) }
    fun setDateScale(scale: Float) = update { it.copy(dateScale = scale.coerceIn(0.70f, 1.70f)) }
    fun resetTypographyScales() = update {
        it.copy(
            heroScale = 1.12f,
            clockScale = 1.22f,
            dateScale = 1.10f,
            menuFontSizeSp = 18.0f
        )
    }
    fun setHideStatusBar(hide: Boolean) = update { it.copy(hideStatusBar = hide) }
    fun setHideNavBar(hide: Boolean) = update { it.copy(hideNavBar = hide) }
    fun setEdgeNavGesturesEnabled(enabled: Boolean) = update { it.copy(edgeNavGesturesEnabled = enabled) }
    fun setEdgeGestureSensitivityDp(dp: Float) = update { it.copy(edgeGestureSensitivityDp = dp.coerceIn(14f, 32f)) }
    fun setHideGlobalNavBar(hide: Boolean) = update { it.copy(hideGlobalNavBar = hide) }
    fun setSwipeSwitchTemplate(enabled: Boolean) = update { it.copy(swipeSwitchTemplate = enabled) }
    fun setSortFrequentPerLetter(enabled: Boolean) = update { it.copy(sortFrequentPerLetter = enabled) }
    fun setUserName(name: String) = update { it.copy(userName = name.take(24)) }
    fun setLocationTag(tag: String) = update { it.copy(locationTag = tag.take(30)) }
    fun setUseBuiltInWallpaper(use: Boolean) = update { it.copy(useBuiltInWallpaper = use) }
    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setAccentPreset(accent: AccentPreset) = update { it.copy(accentPreset = accent) }
    fun setShowAppIcons(show: Boolean) = update { it.copy(showAppIcons = show) }
    fun setUse24HourClock(use24h: Boolean) = update { it.copy(use24HourClock = use24h) }
    fun setWallpaperDimAlpha(alpha: Float) = update { it.copy(wallpaperDimAlpha = alpha.coerceIn(0f, 0.9f)) }
    fun setSwipeUpAction(action: GestureAction) = update { it.copy(swipeUpAction = action) }
    fun setSwipeDownAction(action: GestureAction) = update { it.copy(swipeDownAction = action) }
    fun setDoubleTapAction(action: GestureAction) = update { it.copy(doubleTapAction = action) }
    fun setBottomSwipeAction(action: GestureAction) = update { it.copy(bottomSwipeAction = action) }
    fun setBottomSwipeRightAction(action: GestureAction) = update { it.copy(bottomSwipeRightAction = action) }
    fun setCornerShortcutsEnabled(enabled: Boolean) = update { it.copy(cornerShortcutsEnabled = enabled) }
    fun setBottomLeftCornerAction(action: GestureAction) = update { it.copy(bottomLeftCornerAction = action) }
    fun setBottomRightCornerAction(action: GestureAction) = update { it.copy(bottomRightCornerAction = action) }
    fun setTopLeftCornerAction(action: GestureAction) = update { it.copy(topLeftCornerAction = action) }
    fun setTopRightCornerAction(action: GestureAction) = update { it.copy(topRightCornerAction = action) }

    fun setGestureSlot(slot: GestureSlot, action: GestureAction, appPackage: String? = null) = update { current ->
        val nextApps = current.gestureAppPackages.toMutableMap()
        if (action == GestureAction.LAUNCH_APP) {
            if (!appPackage.isNullOrBlank()) {
                nextApps[slot.key] = appPackage
            }
        } else {
            nextApps.remove(slot.key)
        }
        val updated = when (slot) {
            GestureSlot.SWIPE_UP -> current.copy(swipeUpAction = action)
            GestureSlot.SWIPE_DOWN -> current.copy(swipeDownAction = action)
            GestureSlot.DOUBLE_TAP -> current.copy(doubleTapAction = action)
            GestureSlot.BOTTOM_SWIPE_LEFT -> current.copy(bottomSwipeAction = action)
            GestureSlot.BOTTOM_SWIPE_RIGHT -> current.copy(bottomSwipeRightAction = action)
            GestureSlot.CORNER_BOTTOM_LEFT -> current.copy(bottomLeftCornerAction = action)
            GestureSlot.CORNER_BOTTOM_RIGHT -> current.copy(bottomRightCornerAction = action)
            GestureSlot.CORNER_TOP_LEFT -> current.copy(topLeftCornerAction = action)
            GestureSlot.CORNER_TOP_RIGHT -> current.copy(topRightCornerAction = action)
        }
        updated.copy(gestureAppPackages = nextApps)
    }

    fun setMusicCapsuleEnabled(enabled: Boolean) = update { it.copy(musicCapsuleEnabled = enabled) }
    fun setChargingCapsuleEnabled(enabled: Boolean) = update { it.copy(chargingCapsuleEnabled = enabled) }
    fun setSilentStatusWhisperEnabled(enabled: Boolean) = update { it.copy(silentStatusWhisperEnabled = enabled) }
    fun setPinnedWidgetId(widgetId: Int) = update { it.copy(pinnedWidgetId = widgetId) }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, default: T): T {
        if (name == null) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, String>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key, "").trim()
                if (value.isNotEmpty()) result[key] = value
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        if (map.isEmpty()) return ""
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v > 0) obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, Int>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val count = obj.optInt(key, 0)
                if (count > 0) result[key] = count
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeStringList(items: List<String>): String {
        if (items.isEmpty()) return ""
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").trim()
                if (item.isNotEmpty()) list.add(item)
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun encodeFocusTasks(tasks: List<FocusTask>): String {
        if (tasks.isEmpty()) return ""
        val arr = JSONArray()
        tasks.forEach { task ->
            arr.put(
                JSONObject()
                    .put("id", task.id)
                    .put("text", task.text)
                    .put("done", task.done)
            )
        }
        return arr.toString()
    }

    private fun decodeFocusTasks(raw: String?): List<FocusTask> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<FocusTask>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "")
                val text = obj.optString("text", "").trim()
                val done = obj.optBoolean("done", false)
                if (id.isNotEmpty() && text.isNotEmpty()) {
                    list.add(FocusTask(id = id, text = text, done = done))
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_TEMPLATE = "launcher_template"
        private const val KEY_HOME_FAV_STYLE = "home_favorites_style"
        private const val KEY_ICON_STYLE = "icon_style"
        private const val KEY_ANIMATE_ICONS = "animate_icons"
        private const val KEY_FONT_PRESET = "font_preset"
        private const val KEY_FONT_WEIGHT = "font_weight"
        private const val KEY_MENU_FONT_SP = "menu_font_sp"
        private const val KEY_ICON_SIZE_DP = "icon_size_dp"
        private const val KEY_HERO_SCALE = "hero_scale"
        private const val KEY_CLOCK_SCALE = "clock_scale"
        private const val KEY_DATE_SCALE = "date_scale"
        private const val KEY_HIDE_STATUS_BAR = "hide_status_bar"
        private const val KEY_HIDE_NAV_BAR = "hide_nav_bar"
        private const val KEY_EDGE_NAV_GESTURES = "edge_nav_gestures"
        private const val KEY_EDGE_SENSITIVITY = "edge_gesture_sensitivity"
        private const val KEY_HIDE_GLOBAL_NAV_BAR = "hide_global_nav_bar"
        private const val KEY_SWIPE_SWITCH_TEMPLATE = "swipe_switch_template"
        private const val KEY_SORT_FREQUENT_PER_LETTER = "sort_frequent_per_letter"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_HIDDEN = "hidden"
        private const val KEY_CUSTOM_LABELS = "custom_app_labels"
        private const val KEY_LAUNCH_COUNTS = "app_launch_counts"
        private const val KEY_RECENT_GOOGLE = "recent_google_queries"
        private const val KEY_MINDFUL_PKGS = "mindful_packages"
        private const val KEY_MINDFUL_SECONDS = "mindful_pause_seconds"
        private const val KEY_MINDFUL_SAVED_DATE = "mindful_saved_date"
        private const val KEY_MINDFUL_SAVED_COUNT = "mindful_saved_count"
        private const val KEY_FOCUS_TASKS = "focus_tasks"
        private const val KEY_FOCUS_TIMER_END = "focus_timer_end_millis"
        private const val KEY_FOCUS_TIMER_PAUSED_MS = "focus_timer_paused_ms"
        private const val KEY_FOCUS_TIMER_MINS = "focus_timer_total_mins"
        private const val KEY_FOCUS_TIMER_IS_BREAK = "focus_timer_is_break"
        private const val KEY_FOCUS_TIMER_PHASE = "focus_timer_phase"
        private const val KEY_POMO_FOCUS_MINS = "pomodoro_focus_mins"
        private const val KEY_POMO_SHORT_BREAK_MINS = "pomodoro_short_break_mins"
        private const val KEY_POMO_LONG_BREAK_MINS = "pomodoro_long_break_mins"
        private const val KEY_POMO_DAILY_GOAL = "pomodoro_daily_goal"
        private const val KEY_POMO_AUTO_BREAK = "pomodoro_auto_start_break"
        private const val KEY_POMO_KEEP_SCREEN_ON = "pomodoro_keep_screen_on"
        private const val KEY_POMO_VIBRATE = "pomodoro_vibrate_on_finish"
        private const val KEY_POMO_LABEL = "pomodoro_focus_label"
        private const val KEY_FOCUS_SESSIONS_DATE = "focus_sessions_date"
        private const val KEY_FOCUS_SESSIONS_COUNT = "focus_sessions_count"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_LOCATION_TAG = "location_tag"
        private const val KEY_BUILTIN_WALLPAPER = "builtin_wallpaper"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_ACCENT = "accent_preset"
        private const val KEY_SHOW_ICONS = "show_icons"
        private const val KEY_24H_CLOCK = "clock_24h"
        private const val KEY_DIM_ALPHA = "dim_alpha"
        private const val KEY_SWIPE_UP = "swipe_up"
        private const val KEY_SWIPE_DOWN = "swipe_down"
        private const val KEY_DOUBLE_TAP = "double_tap"
        private const val KEY_BOTTOM_SWIPE = "bottom_swipe"
        private const val KEY_BOTTOM_SWIPE_RIGHT = "bottom_swipe_right"
        private const val KEY_CORNER_SHORTCUTS = "corner_shortcuts_enabled"
        private const val KEY_CORNER_BOTTOM_LEFT = "corner_bottom_left_action"
        private const val KEY_CORNER_BOTTOM_RIGHT = "corner_bottom_right_action"
        private const val KEY_CORNER_TOP_LEFT = "corner_top_left_action"
        private const val KEY_CORNER_TOP_RIGHT = "corner_top_right_action"
        private const val KEY_GESTURE_APPS = "gesture_app_packages"
        private const val KEY_MUSIC_CAPSULE = "music_capsule_enabled"
        private const val KEY_CHARGING_CAPSULE = "charging_capsule_enabled"
        private const val KEY_SILENT_STATUS_WHISPER = "silent_status_whisper_enabled"
        private const val KEY_WIDGET_ID = "pinned_widget_id"
        private const val KEY_MIGRATED_V21_LOCK = "migrated_v21_lock"
        private const val KEY_MIGRATED_V25_ICONS = "migrated_v25_icons"
        private const val KEY_MIGRATED_V34_CLEAN_HOME = "migrated_v34_clean_home"
    }
}
