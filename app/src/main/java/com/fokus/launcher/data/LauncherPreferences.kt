package com.fokus.launcher.data

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LauncherTemplate(
    val label: String,
    val subtitle: String
) {
    COASTLINE_NOIR(
        label = "Coastline Noir",
        subtitle = "Widget vertikal IT'S <HARI> besar, pantai gelap, daftar ikon clean"
    ),
    CRIMSON_CARBON(
        label = "Crimson Carbon",
        subtitle = "Karbon 3D gelap, tanggal 30ᵀᴴ besar, hari merah + bulan outline"
    ),
    NORDIC_FOG(
        label = "Nordic Fog",
        subtitle = "Hutan kabut monokrom, jam hitam raksasa & kontrol musik super clean"
    ),
    OBSIDIAN_PEAK(
        label = "Obsidian Peak",
        subtitle = "Puncak gunung obsidian gelap, jam Swiss kontras tebal-tipis, list fokus"
    ),
    CUPERTINO_GLASS(
        label = "Cupertino Glass",
        subtitle = "Jam raksasa efek Apple Liquid Glass ala Lock Screen iPhone, dock kaca monokrom"
    ),
    TITANIUM_DECK(
        label = "Titanium Deck",
        subtitle = "Kapsul Dynamic & bento widget kaca monokrom ala iPhone Pro Titanium, minimalis"
    )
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

enum class GestureAction(val label: String) {
    LOCK_SCREEN("Kunci Layar (Lock Screen)"),
    OPEN_DRAWER("Buka App Drawer"),
    OPEN_SEARCH("Buka Pencarian"),
    EXPAND_NOTIFICATIONS("Tarik Notifikasi"),
    OPEN_SETTINGS("Buka Pengaturan"),
    NONE("Tidak Ada")
}

data class LauncherSettings(
    val template: LauncherTemplate = LauncherTemplate.COASTLINE_NOIR,
    val iconStyle: IconStyle = IconStyle.ORBIT_DOTS,
    val animateIcons: Boolean = true,
    val fontPreset: FontPreset = FontPreset.SORA,
    val fontWeightPreset: FontWeightPreset = FontWeightPreset.BOLD,
    val menuFontSizeSp: Float = 18.0f,
    val iconSizeDp: Float = 44.0f,
    val heroScale: Float = 1.12f,
    val hideStatusBar: Boolean = true,
    val hideNavBar: Boolean = true,
    val edgeNavGesturesEnabled: Boolean = true,
    val edgeGestureSensitivityDp: Float = 20.0f,
    val hideGlobalNavBar: Boolean = false,
    val swipeSwitchTemplate: Boolean = true,
    val favoritePackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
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
    val pinnedWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
)

class LauncherPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("fokus_launcher_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun load(): LauncherSettings {
        val favsRaw = prefs.getString(KEY_FAVORITES, "") ?: ""
        val favs = favsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val hidden = prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()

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

        val savedTemplateRaw = prefs.getString(KEY_TEMPLATE, null)
        val template = enumValueOrDefault(savedTemplateRaw, LauncherTemplate.COASTLINE_NOIR)

        // One-time upgrade to the new Orbit Bulat animated icon engine for v2.5.0
        var iconStyle = enumValueOrDefault(prefs.getString(KEY_ICON_STYLE, null), IconStyle.ORBIT_DOTS)
        if (!prefs.getBoolean(KEY_MIGRATED_V25_ICONS, false)) {
            iconStyle = IconStyle.ORBIT_DOTS
            prefs.edit()
                .putString(KEY_ICON_STYLE, iconStyle.name)
                .putBoolean(KEY_MIGRATED_V25_ICONS, true)
                .apply()
        }

        return LauncherSettings(
            template = template,
            iconStyle = iconStyle,
            animateIcons = prefs.getBoolean(KEY_ANIMATE_ICONS, true),
            fontPreset = enumValueOrDefault(prefs.getString(KEY_FONT_PRESET, null), FontPreset.SORA),
            fontWeightPreset = enumValueOrDefault(prefs.getString(KEY_FONT_WEIGHT, null), FontWeightPreset.BOLD),
            menuFontSizeSp = prefs.getFloat(KEY_MENU_FONT_SP, 18.0f).coerceIn(12f, 30f),
            iconSizeDp = prefs.getFloat(KEY_ICON_SIZE_DP, 44.0f).coerceIn(24f, 58f),
            heroScale = prefs.getFloat(KEY_HERO_SCALE, 1.12f).coerceIn(0.75f, 1.50f),
            hideStatusBar = prefs.getBoolean(KEY_HIDE_STATUS_BAR, true),
            hideNavBar = prefs.getBoolean(KEY_HIDE_NAV_BAR, true),
            edgeNavGesturesEnabled = prefs.getBoolean(KEY_EDGE_NAV_GESTURES, true),
            edgeGestureSensitivityDp = prefs.getFloat(KEY_EDGE_SENSITIVITY, 20.0f).coerceIn(14f, 32f),
            hideGlobalNavBar = prefs.getBoolean(KEY_HIDE_GLOBAL_NAV_BAR, false),
            swipeSwitchTemplate = prefs.getBoolean(KEY_SWIPE_SWITCH_TEMPLATE, true),
            favoritePackages = favs,
            hiddenPackages = hidden,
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
            pinnedWidgetId = prefs.getInt(KEY_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        )
    }

    private fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_TEMPLATE, next.template.name)
            .putString(KEY_ICON_STYLE, next.iconStyle.name)
            .putBoolean(KEY_ANIMATE_ICONS, next.animateIcons)
            .putString(KEY_FONT_PRESET, next.fontPreset.name)
            .putString(KEY_FONT_WEIGHT, next.fontWeightPreset.name)
            .putFloat(KEY_MENU_FONT_SP, next.menuFontSizeSp)
            .putFloat(KEY_ICON_SIZE_DP, next.iconSizeDp)
            .putFloat(KEY_HERO_SCALE, next.heroScale)
            .putBoolean(KEY_HIDE_STATUS_BAR, next.hideStatusBar)
            .putBoolean(KEY_HIDE_NAV_BAR, next.hideNavBar)
            .putBoolean(KEY_EDGE_NAV_GESTURES, next.edgeNavGesturesEnabled)
            .putFloat(KEY_EDGE_SENSITIVITY, next.edgeGestureSensitivityDp)
            .putBoolean(KEY_HIDE_GLOBAL_NAV_BAR, next.hideGlobalNavBar)
            .putBoolean(KEY_SWIPE_SWITCH_TEMPLATE, next.swipeSwitchTemplate)
            .putString(KEY_FAVORITES, next.favoritePackages.joinToString(","))
            .putStringSet(KEY_HIDDEN, next.hiddenPackages)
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
            .putInt(KEY_WIDGET_ID, next.pinnedWidgetId)
            .apply()
    }

    fun cycleTemplate(delta: Int) {
        val entries = LauncherTemplate.entries
        val currentIdx = entries.indexOf(_settings.value.template).coerceAtLeast(0)
        val nextIdx = ((currentIdx + delta) % entries.size + entries.size) % entries.size
        applyTemplate(entries[nextIdx])
    }

    fun applyTemplate(template: LauncherTemplate) = update { current ->
        when (template) {
            LauncherTemplate.COASTLINE_NOIR -> current.copy(
                template = template,
                themeMode = ThemeMode.AMOLED,
                accentPreset = AccentPreset.MONO,
                useBuiltInWallpaper = true,
                showAppIcons = true,
                wallpaperDimAlpha = 0.0f
            )
            LauncherTemplate.CRIMSON_CARBON -> current.copy(
                template = template,
                themeMode = ThemeMode.AMOLED,
                accentPreset = AccentPreset.CRIMSON,
                useBuiltInWallpaper = true,
                showAppIcons = true,
                wallpaperDimAlpha = 0.0f
            )
            LauncherTemplate.NORDIC_FOG -> current.copy(
                template = template,
                themeMode = ThemeMode.AMOLED,
                accentPreset = AccentPreset.MONO,
                useBuiltInWallpaper = true,
                showAppIcons = true,
                wallpaperDimAlpha = 0.0f
            )
            LauncherTemplate.OBSIDIAN_PEAK -> current.copy(
                template = template,
                themeMode = ThemeMode.AMOLED,
                accentPreset = AccentPreset.MONO,
                useBuiltInWallpaper = true,
                showAppIcons = true,
                wallpaperDimAlpha = 0.0f
            )
            LauncherTemplate.CUPERTINO_GLASS -> current.copy(
                template = template,
                themeMode = ThemeMode.AMOLED,
                accentPreset = AccentPreset.MONO,
                useBuiltInWallpaper = true,
                showAppIcons = true,
                wallpaperDimAlpha = 0.0f
            )
            LauncherTemplate.TITANIUM_DECK -> current.copy(
                template = template,
                themeMode = ThemeMode.AMOLED,
                accentPreset = AccentPreset.MONO,
                useBuiltInWallpaper = true,
                showAppIcons = true,
                wallpaperDimAlpha = 0.0f
            )
        }
    }

    fun toggleFavorite(packageName: String) = update { current ->
        val nextFavs = if (packageName in current.favoritePackages) {
            current.favoritePackages - packageName
        } else {
            (current.favoritePackages + packageName).take(8)
        }
        current.copy(favoritePackages = nextFavs)
    }

    fun setHidden(packageName: String, hidden: Boolean) = update { current ->
        val nextHidden = if (hidden) current.hiddenPackages + packageName else current.hiddenPackages - packageName
        val nextFavs = if (hidden) current.favoritePackages - packageName else current.favoritePackages
        current.copy(hiddenPackages = nextHidden, favoritePackages = nextFavs)
    }

    fun setIconStyle(style: IconStyle) = update { it.copy(iconStyle = style) }
    fun setAnimateIcons(animate: Boolean) = update { it.copy(animateIcons = animate) }
    fun setFontPreset(preset: FontPreset) = update { it.copy(fontPreset = preset) }
    fun setFontWeightPreset(preset: FontWeightPreset) = update { it.copy(fontWeightPreset = preset) }
    fun setMenuFontSizeSp(sp: Float) = update { it.copy(menuFontSizeSp = sp.coerceIn(12f, 30f)) }
    fun setIconSizeDp(dp: Float) = update { it.copy(iconSizeDp = dp.coerceIn(24f, 58f)) }
    fun setHeroScale(scale: Float) = update { it.copy(heroScale = scale.coerceIn(0.75f, 1.50f)) }
    fun setHideStatusBar(hide: Boolean) = update { it.copy(hideStatusBar = hide) }
    fun setHideNavBar(hide: Boolean) = update { it.copy(hideNavBar = hide) }
    fun setEdgeNavGesturesEnabled(enabled: Boolean) = update { it.copy(edgeNavGesturesEnabled = enabled) }
    fun setEdgeGestureSensitivityDp(dp: Float) = update { it.copy(edgeGestureSensitivityDp = dp.coerceIn(14f, 32f)) }
    fun setHideGlobalNavBar(hide: Boolean) = update { it.copy(hideGlobalNavBar = hide) }
    fun setSwipeSwitchTemplate(enabled: Boolean) = update { it.copy(swipeSwitchTemplate = enabled) }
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
    fun setPinnedWidgetId(widgetId: Int) = update { it.copy(pinnedWidgetId = widgetId) }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, default: T): T {
        if (name == null) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    companion object {
        private const val KEY_TEMPLATE = "launcher_template"
        private const val KEY_ICON_STYLE = "icon_style"
        private const val KEY_ANIMATE_ICONS = "animate_icons"
        private const val KEY_FONT_PRESET = "font_preset"
        private const val KEY_FONT_WEIGHT = "font_weight"
        private const val KEY_MENU_FONT_SP = "menu_font_sp"
        private const val KEY_ICON_SIZE_DP = "icon_size_dp"
        private const val KEY_HERO_SCALE = "hero_scale"
        private const val KEY_HIDE_STATUS_BAR = "hide_status_bar"
        private const val KEY_HIDE_NAV_BAR = "hide_nav_bar"
        private const val KEY_EDGE_NAV_GESTURES = "edge_nav_gestures"
        private const val KEY_EDGE_SENSITIVITY = "edge_gesture_sensitivity"
        private const val KEY_HIDE_GLOBAL_NAV_BAR = "hide_global_nav_bar"
        private const val KEY_SWIPE_SWITCH_TEMPLATE = "swipe_switch_template"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_HIDDEN = "hidden"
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
        private const val KEY_WIDGET_ID = "pinned_widget_id"
        private const val KEY_MIGRATED_V21_LOCK = "migrated_v21_lock"
        private const val KEY_MIGRATED_V25_ICONS = "migrated_v25_icons"
    }
}
