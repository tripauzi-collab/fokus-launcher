package com.fokus.launcher.ui

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.AccentPreset
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.FontPreset
import com.fokus.launcher.data.FontWeightPreset
import com.fokus.launcher.data.GestureAction
import com.fokus.launcher.data.GestureSlot
import com.fokus.launcher.data.HomeFavoritesStyle
import com.fokus.launcher.data.HyperOsNavHelper
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.data.ThemeMode
import com.fokus.launcher.data.UpdateInfo
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.resolveFontFamily
import kotlin.math.roundToInt

private enum class SettingsPage(val title: String) {
    HUB("Pengaturan"),
    TEMPLATES("Template & Wallpaper"),
    AMBIENT("Kapsul Dinamis & Sudut Rahasia"),
    POMODORO("Pomodoro & Fokus"),
    TYPOGRAPHY("Tipografi & Font"),
    ICONS("Ikon & Tampilan"),
    GESTURES("Navigasi Gesture & Kunci Layar"),
    WIDGETS_APPS("Widget & Aplikasi"),
    SYSTEM("Sistem & Update")
}

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    clockHour24: Int,
    clockMinute: Int,
    initialOpenPomodoro: Boolean,
    favoriteAppsCount: Int,
    focusSessionsTodayCount: Int,
    hiddenApps: List<AppInfo>,
    mindfulApps: List<AppInfo>,
    savedTodayCount: Int,
    sampleApps: List<AppInfo>,
    allInstalledApps: List<AppInfo>,
    isAccessibilityEnabled: Boolean,
    hasWriteSecureSettings: Boolean,
    isGlobalNavBarHidden: Boolean,
    isPlayDistribution: Boolean,
    currentVersion: String,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    availableUpdate: UpdateInfo?,
    downloadProgress: Float?,
    onApplyTemplate: (LauncherTemplate) -> Unit,
    onHomeFavoritesStyleChange: (HomeFavoritesStyle) -> Unit,
    onSwipeSwitchTemplateChange: (Boolean) -> Unit,
    onPomodoroFocusMinutesChange: (Int) -> Unit,
    onPomodoroShortBreakMinutesChange: (Int) -> Unit,
    onPomodoroLongBreakMinutesChange: (Int) -> Unit,
    onPomodoroDailyGoalChange: (Int) -> Unit,
    onPomodoroAutoStartBreakChange: (Boolean) -> Unit,
    onPomodoroKeepScreenOnChange: (Boolean) -> Unit,
    onPomodoroVibrateChange: (Boolean) -> Unit,
    onPomodoroFocusLabelChange: (String) -> Unit,
    onResetPomodoroSessionsToday: () -> Unit,
    onOpenPomodoroTemplate: (LauncherTemplate) -> Unit,
    onIconStyleChange: (IconStyle) -> Unit,
    onAnimateIconsChange: (Boolean) -> Unit,
    onFontPresetChange: (FontPreset) -> Unit,
    onFontWeightChange: (FontWeightPreset) -> Unit,
    onMenuFontSizeChange: (Float) -> Unit,
    onIconSizeChange: (Float) -> Unit,
    onHeroScaleChange: (Float) -> Unit,
    onClockScaleChange: (Float) -> Unit,
    onDateScaleChange: (Float) -> Unit,
    onResetTypographyScales: () -> Unit,
    onHideStatusBarChange: (Boolean) -> Unit,
    onHideNavBarChange: (Boolean) -> Unit,
    onEdgeNavGesturesChange: (Boolean) -> Unit,
    onEdgeSensitivityChange: (Float) -> Unit,
    onHideGlobalNavBarChange: (Boolean) -> Unit,
    onUserNameChange: (String) -> Unit,
    onLocationTagChange: (String) -> Unit,
    onUseBuiltInWallpaperChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPreset) -> Unit,
    onShowIconsChange: (Boolean) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onDimAlphaChange: (Float) -> Unit,
    onGestureSlotChange: (GestureSlot, GestureAction, String?) -> Unit,
    onCornerShortcutsEnabledChange: (Boolean) -> Unit,
    onMusicCapsuleChange: (Boolean) -> Unit,
    onChargingCapsuleChange: (Boolean) -> Unit,
    onSilentStatusWhisperChange: (Boolean) -> Unit,
    onSortFrequentChange: (Boolean) -> Unit,
    onResetLaunchCounts: () -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenSelfAppInfo: () -> Unit,
    onPickWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onUnhideApp: (String) -> Unit,
    onToggleMindfulApp: (String) -> Unit,
    onMindfulSecondsChange: (Int) -> Unit,
    onOpenFocusHub: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadAndInstallUpdate: (UpdateInfo) -> Unit,
    onOpenPlayStoreUpdate: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activePage by remember {
        mutableStateOf(if (initialOpenPomodoro) SettingsPage.POMODORO else SettingsPage.HUB)
    }

    LaunchedEffect(initialOpenPomodoro) {
        if (initialOpenPomodoro) {
            activePage = SettingsPage.POMODORO
        }
    }

    BackHandler(enabled = activePage != SettingsPage.HUB) {
        activePage = SettingsPage.HUB
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Clean Minimalist Top Navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (activePage == SettingsPage.HUB) onClose()
                    else activePage = SettingsPage.HUB
                }
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back_clean),
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = activePage.title,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = JakartaFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))

        AnimatedContent(
            targetState = activePage,
            transitionSpec = {
                val forward = targetState != SettingsPage.HUB
                val enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { if (forward) it / 8 else -it / 8 }
                val exit = fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { if (forward) -it / 10 else it / 10 }
                enter togetherWith exit
            },
            label = "settings_subpage"
        ) { page ->
            when (page) {
                SettingsPage.HUB -> SettingsHubPage(
                    settings = settings,
                    clockHour24 = clockHour24,
                    clockMinute = clockMinute,
                    hiddenAppsCount = hiddenApps.size,
                    isAccessibilityEnabled = isAccessibilityEnabled,
                    currentVersion = currentVersion,
                    onOpenPage = { activePage = it }
                )

                SettingsPage.TEMPLATES -> TemplatesSubPage(
                    settings = settings,
                    clockHour24 = clockHour24,
                    clockMinute = clockMinute,
                    onApplyTemplate = onApplyTemplate,
                    onSwipeSwitchTemplateChange = onSwipeSwitchTemplateChange,
                    onUserNameChange = onUserNameChange,
                    onLocationTagChange = onLocationTagChange,
                    onUseBuiltInWallpaperChange = onUseBuiltInWallpaperChange,
                    onDimAlphaChange = onDimAlphaChange
                )

                SettingsPage.AMBIENT -> AmbientCapsulesSubPage(
                    settings = settings,
                    allInstalledApps = allInstalledApps,
                    onMusicCapsuleChange = onMusicCapsuleChange,
                    onChargingCapsuleChange = onChargingCapsuleChange,
                    onSilentStatusWhisperChange = onSilentStatusWhisperChange,
                    onCornerShortcutsEnabledChange = onCornerShortcutsEnabledChange,
                    onGestureSlotChange = onGestureSlotChange
                )

                SettingsPage.POMODORO -> PomodoroSubPage(
                    settings = settings,
                    sessionsTodayCount = focusSessionsTodayCount,
                    onFocusMinutesChange = onPomodoroFocusMinutesChange,
                    onShortBreakMinutesChange = onPomodoroShortBreakMinutesChange,
                    onLongBreakMinutesChange = onPomodoroLongBreakMinutesChange,
                    onDailyGoalChange = onPomodoroDailyGoalChange,
                    onAutoStartBreakChange = onPomodoroAutoStartBreakChange,
                    onKeepScreenOnChange = onPomodoroKeepScreenOnChange,
                    onVibrateChange = onPomodoroVibrateChange,
                    onFocusLabelChange = onPomodoroFocusLabelChange,
                    onResetSessionsToday = onResetPomodoroSessionsToday,
                    onOpenTemplate = onOpenPomodoroTemplate
                )

                SettingsPage.TYPOGRAPHY -> TypographySubPage(
                    settings = settings,
                    sampleApps = sampleApps,
                    onFontPresetChange = onFontPresetChange,
                    onFontWeightChange = onFontWeightChange,
                    onMenuFontSizeChange = onMenuFontSizeChange,
                    onHeroScaleChange = onHeroScaleChange,
                    onClockScaleChange = onClockScaleChange,
                    onDateScaleChange = onDateScaleChange,
                    onResetTypographyScales = onResetTypographyScales
                )

                SettingsPage.ICONS -> IconsAppearanceSubPage(
                    settings = settings,
                    sampleApps = sampleApps,
                    onHomeFavoritesStyleChange = onHomeFavoritesStyleChange,
                    onOpenReorderFavorites = onOpenReorderFavorites,
                    onIconStyleChange = onIconStyleChange,
                    onAnimateIconsChange = onAnimateIconsChange,
                    onIconSizeChange = onIconSizeChange,
                    onHideStatusBarChange = onHideStatusBarChange,
                    onHideNavBarChange = onHideNavBarChange,
                    onShowIconsChange = onShowIconsChange,
                    onUse24HourChange = onUse24HourChange,
                    onThemeModeChange = onThemeModeChange,
                    onAccentChange = onAccentChange
                )

                SettingsPage.GESTURES -> GesturesSubPage(
                    settings = settings,
                    allInstalledApps = allInstalledApps,
                    isAccessibilityEnabled = isAccessibilityEnabled,
                    hasWriteSecureSettings = hasWriteSecureSettings,
                    isGlobalNavBarHidden = isGlobalNavBarHidden,
                    isPlayDistribution = isPlayDistribution,
                    onHideNavBarChange = onHideNavBarChange,
                    onEdgeNavGesturesChange = onEdgeNavGesturesChange,
                    onEdgeSensitivityChange = onEdgeSensitivityChange,
                    onHideGlobalNavBarChange = onHideGlobalNavBarChange,
                    onGestureSlotChange = onGestureSlotChange,
                    onCornerShortcutsEnabledChange = onCornerShortcutsEnabledChange,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenSelfAppInfo = onOpenSelfAppInfo
                )

                SettingsPage.WIDGETS_APPS -> WidgetsAppsSubPage(
                    settings = settings,
                    favoriteAppsCount = favoriteAppsCount,
                    hiddenApps = hiddenApps,
                    mindfulApps = mindfulApps,
                    savedTodayCount = savedTodayCount,
                    onHomeFavoritesStyleChange = onHomeFavoritesStyleChange,
                    onSortFrequentChange = onSortFrequentChange,
                    onResetLaunchCounts = onResetLaunchCounts,
                    onOpenReorderFavorites = onOpenReorderFavorites,
                    onPickWidget = onPickWidget,
                    onRemoveWidget = onRemoveWidget,
                    onUnhideApp = onUnhideApp,
                    onToggleMindfulApp = onToggleMindfulApp,
                    onMindfulSecondsChange = onMindfulSecondsChange,
                    onOpenFocusHub = onOpenFocusHub
                )

                SettingsPage.SYSTEM -> SystemUpdateSubPage(
                    currentVersion = currentVersion,
                    isPlayDistribution = isPlayDistribution,
                    isCheckingUpdate = isCheckingUpdate,
                    updateStatusMessage = updateStatusMessage,
                    availableUpdate = availableUpdate,
                    downloadProgress = downloadProgress,
                    onCheckUpdate = onCheckUpdate,
                    onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                    onOpenPlayStoreUpdate = onOpenPlayStoreUpdate,
                    onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings
                )
            }
        }
    }
}

/* =========================================================================
 * MAIN SETTINGS HUB — Clean Modern Categorized Cards
 * ========================================================================= */
@Composable
private fun SettingsHubPage(
    settings: LauncherSettings,
    clockHour24: Int,
    clockMinute: Int,
    hiddenAppsCount: Int,
    isAccessibilityEnabled: Boolean,
    currentVersion: String,
    onOpenPage: (SettingsPage) -> Unit
) {
    val activePreviewRes = templatePreviewRes(settings.template)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }

        // Sleek Hero Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable { onOpenPage(SettingsPage.TEMPLATES) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.template == LauncherTemplate.DYNAMIC_SKY) {
                        DynamicSkyMiniPreview(
                            hour24 = clockHour24,
                            minuteOfHour = clockMinute,
                            modifier = Modifier
                                .size(width = 56.dp, height = 80.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = activePreviewRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 56.dp, height = 80.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(0.8.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Fokus Launcher",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = JakartaFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "v$currentVersion",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = JakartaFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Template aktif: ${settings.template.label}",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${settings.fontPreset.label} • ${settings.menuFontSizeSp.roundToInt()}sp • ${settings.iconStyle.label}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = JakartaFontFamily,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            SectionLabel("KUSTOMISASI TAMPILAN")
        }

        item {
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_template,
                title = "Template & Wallpaper",
                subtitle = "${settings.template.label} • ${LauncherTemplate.entries.size} desain (termasuk Horizon Sky & Pomodoro)",
                onClick = { onOpenPage(SettingsPage.TEMPLATES) }
            )
        }

        item {
            val activeCapsules = buildList {
                if (settings.musicCapsuleEnabled) add("Musik")
                if (settings.chargingCapsuleEnabled) add("Charging")
                if (settings.silentStatusWhisperEnabled) add("Status")
                if (settings.cornerShortcutsEnabled) add("Sudut Rahasia")
            }
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_gesture,
                title = "Kapsul Dinamis & Sudut Rahasia",
                subtitle = if (activeCapsules.isNotEmpty()) {
                    "Aktif: ${activeCapsules.joinToString(" · ")}"
                } else {
                    "Semua kapsul & sudut rahasia nonaktif"
                },
                badgeActive = activeCapsules.isNotEmpty(),
                onClick = { onOpenPage(SettingsPage.AMBIENT) }
            )
        }

        item {
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_pomodoro,
                title = "Pomodoro & Fokus",
                subtitle = "Fokus ${settings.pomodoroFocusMinutes}m • Rehat ${settings.pomodoroShortBreakMinutes}m • Panjang ${settings.pomodoroLongBreakMinutes}m • Target ${settings.pomodoroDailyGoal} sesi",
                onClick = { onOpenPage(SettingsPage.POMODORO) }
            )
        }

        item {
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_font,
                title = "Tipografi & Font",
                subtitle = "${settings.fontPreset.label} • ${settings.fontWeightPreset.label} • ${settings.menuFontSizeSp.roundToInt()}sp • Live Preview",
                onClick = { onOpenPage(SettingsPage.TYPOGRAPHY) }
            )
        }

        item {
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_icon,
                title = "Ikon & Tampilan",
                subtitle = "${settings.homeFavoritesStyle.label} • ${settings.iconStyle.label} • ${settings.themeMode.label}",
                onClick = { onOpenPage(SettingsPage.ICONS) }
            )
        }

        item {
            SectionLabel("KONTROL & SISTEM")
        }

        item {
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_gesture,
                title = "Navigasi Gesture & Kunci Layar",
                subtitle = if (isAccessibilityEnabled) {
                    if (settings.edgeNavGesturesEnabled) {
                        "Gesture Tepi & Lock Screen aktif • Sembunyikan 3 tombol"
                    } else {
                        "Double Tap Lock Screen aktif • Gesture Tepi nonaktif"
                    }
                } else {
                    "Aksesibilitas belum aktif • Atur Gesture Tepi & Lock Screen"
                },
                badgeActive = isAccessibilityEnabled,
                onClick = { onOpenPage(SettingsPage.GESTURES) }
            )
        }

        item {
            val widgetStatus = if (settings.pinnedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                "1 widget terpasang"
            } else {
                "Belum ada widget"
            }
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_widget,
                title = "Widget & Aplikasi",
                subtitle = "${if (settings.sortFrequentPerLetter) "Urut Pintar aktif" else "Urut A–Z"} • $widgetStatus • $hiddenAppsCount tersembunyi",
                onClick = { onOpenPage(SettingsPage.WIDGETS_APPS) }
            )
        }

        item {
            SettingsHubRow(
                iconRes = R.drawable.ic_cat_system,
                title = "Sistem & Update Aplikasi",
                subtitle = "Versi v$currentVersion • Cek update langsung & Default Launcher",
                onClick = { onOpenPage(SettingsPage.SYSTEM) }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 1: TEMPLATE & WALLPAPER
 * ========================================================================= */
@Composable
private fun TemplatesSubPage(
    settings: LauncherSettings,
    clockHour24: Int,
    clockMinute: Int,
    onApplyTemplate: (LauncherTemplate) -> Unit,
    onSwipeSwitchTemplateChange: (Boolean) -> Unit,
    onUserNameChange: (String) -> Unit,
    onLocationTagChange: (String) -> Unit,
    onUseBuiltInWallpaperChange: (Boolean) -> Unit,
    onDimAlphaChange: (Float) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Geser Kiri/Kanan Ganti Template",
                    subtitle = "Geser horizontal di area atas layar utama untuk langsung pindah tema tanpa masuk Pengaturan",
                    checked = settings.swipeSwitchTemplate,
                    onCheckedChange = onSwipeSwitchTemplateChange
                )
            }
        }

        item { SectionLabel("PILIH TEMPLATE (${LauncherTemplate.entries.size} DESAIN)") }

        items(LauncherTemplate.entries.size) { index ->
            val template = LauncherTemplate.entries[index]
            TemplateCard(
                template = template,
                clockHour24 = clockHour24,
                clockMinute = clockMinute,
                selected = settings.template == template,
                onClick = { onApplyTemplate(template) }
            )
        }

        item { SectionLabel("PERSONALISASI WIDGET") }

        item {
            SettingsCardContainer {
                OutlinedTextField(
                    value = settings.userName,
                    onValueChange = onUserNameChange,
                    label = { Text("Nama Sapaan (contoh: PAUZI)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = settings.locationTag,
                    onValueChange = onLocationTagChange,
                    label = { Text("Label Kota / Tag") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionLabel("WALLPAPER") }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Background Bawaan Template",
                    subtitle = "Matikan jika ingin memakai wallpaper HP pribadi kamu",
                    checked = settings.useBuiltInWallpaper,
                    onCheckedChange = onUseBuiltInWallpaperChange
                )
                Spacer(modifier = Modifier.height(14.dp))
                SliderWithValue(
                    title = "Redupkan Wallpaper",
                    valueText = "${(settings.wallpaperDimAlpha * 100).roundToInt()}%",
                    value = settings.wallpaperDimAlpha,
                    valueRange = 0f..0.85f,
                    onValueChange = onDimAlphaChange
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 1A: KAPSUL DINAMIS & SUDUT RAHASIA (CONTEXTUAL AMBIENT LUXURY)
 * ========================================================================= */
@Composable
private fun AmbientCapsulesSubPage(
    settings: LauncherSettings,
    allInstalledApps: List<AppInfo>,
    onMusicCapsuleChange: (Boolean) -> Unit,
    onChargingCapsuleChange: (Boolean) -> Unit,
    onSilentStatusWhisperChange: (Boolean) -> Unit,
    onCornerShortcutsEnabledChange: (Boolean) -> Unit,
    onGestureSlotChange: (GestureSlot, GestureAction, String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item { SectionLabel("KAPSUL KONTEKSTUAL (100% HILANG SAAT NORMAL)") }

        item {
            SettingsCardContainer {
                Text(
                    text = "Semua kapsul di bawah otomatis tak terlihat saat keadaan normal (0% beban standby) dan hanya muncul halus saat relevan. Template Pomodoro tetap dijaga 100% bersih.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                ToggleRow(
                    title = "Kapsul Musik Dinamis (Auto-Hide)",
                    subtitle = "Muncul otomatis saat Spotify / YouTube Music sedang diputar — geser kiri/kanan pada kapsul untuk ganti lagu, hilang total saat musik berhenti",
                    checked = settings.musicCapsuleEnabled,
                    onCheckedChange = onMusicCapsuleChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Kapsul Charging Pintar",
                    subtitle = "Tampil super tipis di atas saat charger dicolok (persentase, status Fast/Turbo Charge & estimasi penuh), langsung lenyap saat kabel dicabut",
                    checked = settings.chargingCapsuleEnabled,
                    onCheckedChange = onChargingCapsuleChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Kapsul Status Tersembunyi",
                    subtitle = "Pengingat mikro HANYA saat Mode Hening (DND/Senyap), Hotspot, Mode Pesawat, atau Baterai ≤ 15% aktif — cocok saat status bar disembunyikan",
                    checked = settings.silentStatusWhisperEnabled,
                    onCheckedChange = onSilentStatusWhisperChange
                )
            }
        }

        item { SectionLabel("GESTUR 4 SUDUT RAHASIA (TAK TERLIHAT DI HOME)") }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Aktifkan 4 Sudut Rahasia",
                    subtitle = "Ketuk 2× di salah satu dari 4 pojok layar Home untuk aksi instan atau langsung buka aplikasi pilihan (ketuk 2× di tengah tetap Lock Screen)",
                    checked = settings.cornerShortcutsEnabled,
                    onCheckedChange = onCornerShortcutsEnabledChange
                )
                if (settings.cornerShortcutsEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kiri Bawah (Ketuk 2×)",
                        slot = GestureSlot.CORNER_BOTTOM_LEFT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kanan Bawah (Ketuk 2×)",
                        slot = GestureSlot.CORNER_BOTTOM_RIGHT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kiri Atas (Ketuk 2×)",
                        slot = GestureSlot.CORNER_TOP_LEFT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kanan Atas (Ketuk 2×)",
                        slot = GestureSlot.CORNER_TOP_RIGHT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 1B: POMODORO & FOKUS (DEDICATED CUSTOMIZATION)
 * ========================================================================= */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PomodoroSubPage(
    settings: LauncherSettings,
    sessionsTodayCount: Int,
    onFocusMinutesChange: (Int) -> Unit,
    onShortBreakMinutesChange: (Int) -> Unit,
    onLongBreakMinutesChange: (Int) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onAutoStartBreakChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onFocusLabelChange: (String) -> Unit,
    onResetSessionsToday: () -> Unit,
    onOpenTemplate: (LauncherTemplate) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item { SectionLabel("BUKA TEMPLATE POMODORO (BEBAS APLIKASI)") }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PomodoroTemplateLaunchCard(
                    title = "Lumina Portrait",
                    subtitle = "Dial 60-Tick • Tegak",
                    previewRes = R.drawable.bg_pomodoro_portrait,
                    active = settings.template == LauncherTemplate.POMODORO_PORTRAIT,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenTemplate(LauncherTemplate.POMODORO_PORTRAIT) }
                )
                PomodoroTemplateLaunchCard(
                    title = "Analog Klasik",
                    subtitle = "Jam Mekanik • Landscape",
                    previewRes = R.drawable.bg_pomodoro_landscape,
                    active = settings.template == LauncherTemplate.POMODORO_LANDSCAPE,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenTemplate(LauncherTemplate.POMODORO_LANDSCAPE) }
                )
            }
        }

        item { SectionLabel("ATUR DURASI TIMER KUSTOM") }

        item {
            SettingsCardContainer {
                PomodoroDurationEditor(
                    title = "Durasi Fokus",
                    minutes = settings.pomodoroFocusMinutes,
                    minMinutes = 1,
                    maxMinutes = 120,
                    presets = listOf(15, 25, 45, 60, 90),
                    onChange = onFocusMinutesChange
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(16.dp))
                PomodoroDurationEditor(
                    title = "Istirahat Singkat",
                    minutes = settings.pomodoroShortBreakMinutes,
                    minMinutes = 1,
                    maxMinutes = 30,
                    presets = listOf(3, 5, 10, 15),
                    onChange = onShortBreakMinutesChange
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(16.dp))
                PomodoroDurationEditor(
                    title = "Istirahat Panjang",
                    minutes = settings.pomodoroLongBreakMinutes,
                    minMinutes = 5,
                    maxMinutes = 60,
                    presets = listOf(15, 20, 30, 45),
                    onChange = onLongBreakMinutesChange
                )
            }
        }

        item { SectionLabel("TARGET HARIAN & LABEL SESI") }

        item {
            SettingsCardContainer {
                SliderWithValue(
                    title = "Target Sesi Harian",
                    valueText = "${settings.pomodoroDailyGoal} sesi",
                    value = settings.pomodoroDailyGoal.toFloat(),
                    valueRange = 1f..12f,
                    onValueChange = { onDailyGoalChange(it.roundToInt()) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Selesai hari ini: $sessionsTodayCount / ${settings.pomodoroDailyGoal} sesi",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (sessionsTodayCount > 0) {
                        OutlinedButton(onClick = onResetSessionsToday) {
                            Text("Reset", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = settings.pomodoroFocusLabel,
                    onValueChange = onFocusLabelChange,
                    label = { Text("Label Sesi Opsional (contoh: Deep Work)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionLabel("PERILAKU & HEMAT BATERAI") }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Otomatis Lanjut ke Istirahat",
                    subtitle = "Saat sesi fokus berakhir, timer istirahat langsung berjalan otomatis",
                    checked = settings.pomodoroAutoStartBreak,
                    onCheckedChange = onAutoStartBreakChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Getar Saat Sesi Selesai",
                    subtitle = "Beri tanda getar halus saat hitungan mundur mencapai 00:00",
                    checked = settings.pomodoroVibrateOnFinish,
                    onCheckedChange = onVibrateChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Layar Tetap Menyala Saat Timer Jalan",
                    subtitle = "Cocok untuk Analog Klasik Landscape di meja (default MATI agar baterai tetap hemat & HP dingin)",
                    checked = settings.pomodoroKeepScreenOn,
                    onCheckedChange = onKeepScreenOnChange
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun PomodoroTemplateLaunchCard(
    title: String,
    subtitle: String,
    previewRes: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Image(
            painter = painterResource(id = previewRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = JakartaFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = JakartaFontFamily,
                    fontSize = 11.5.sp
                )
            }
            if (active) CheckBadge()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PomodoroDurationEditor(
    title: String,
    minutes: Int,
    minMinutes: Int,
    maxMinutes: Int,
    presets: List<Int>,
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = JakartaFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onChange((minutes - 1).coerceIn(minMinutes, maxMinutes)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("−", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Text(
                    text = "$minutes mnt",
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = JakartaFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onChange((minutes + 1).coerceIn(minMinutes, maxMinutes)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
        Slider(
            value = minutes.toFloat().coerceIn(minMinutes.toFloat(), maxMinutes.toFloat()),
            onValueChange = { onChange(it.roundToInt().coerceIn(minMinutes, maxMinutes)) },
            valueRange = minMinutes.toFloat()..maxMinutes.toFloat()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                FilterChip(
                    selected = minutes == preset,
                    onClick = { onChange(preset) },
                    label = { Text("${preset}m", fontSize = 12.sp) }
                )
            }
        }
    }
}

/* =========================================================================
 * SUB-PAGE 2: TIPOGRAFI & FONT (WITH LIVE VISUAL PREVIEW!)
 * ========================================================================= */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypographySubPage(
    settings: LauncherSettings,
    sampleApps: List<AppInfo>,
    onFontPresetChange: (FontPreset) -> Unit,
    onFontWeightChange: (FontWeightPreset) -> Unit,
    onMenuFontSizeChange: (Float) -> Unit,
    onHeroScaleChange: (Float) -> Unit,
    onClockScaleChange: (Float) -> Unit,
    onDateScaleChange: (Float) -> Unit,
    onResetTypographyScales: () -> Unit
) {
    val activeFont = resolveFontFamily(settings.fontPreset)
    val previewApps = remember(sampleApps) { sampleApps.take(2) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // LIVE VISUAL PREVIEW CARD (Clock + Date + App Drawer row update independently in real time!)
        item {
            SectionLabel("LIVE PREVIEW (JAM, TANGGAL & MENU)")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0A0A0D),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "09:07",
                        color = Color.White,
                        fontFamily = activeFont,
                        fontSize = (36f * settings.clockScale).coerceIn(24f, 64f).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (36f * settings.clockScale).coerceIn(24f, 64f).sp,
                        letterSpacing = (-1).sp,
                        maxLines = 1
                    )
                    Text(
                        text = "THURSDAY • 31 DECEMBER 2026",
                        color = Color.White.copy(alpha = 0.72f),
                        fontFamily = activeFont,
                        fontSize = (12.5f * settings.dateScale).coerceIn(9.5f, 22f).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    val demoApps = if (previewApps.isNotEmpty()) {
                        previewApps
                    } else {
                        listOf(
                            AppInfo("WhatsApp", "com.whatsapp", "Main", accentColorArgb = 0xFF34D399.toInt(), secondaryColorArgb = 0xFF10B981.toInt(), glyphKey = "whatsapp", orbVariant = 0),
                            AppInfo("YouTube", "com.google.android.youtube", "Main", accentColorArgb = 0xFFEF4444.toInt(), secondaryColorArgb = 0xFFF97316.toInt(), glyphKey = "youtube", orbVariant = 3)
                        )
                    }

                    demoApps.forEach { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (settings.showAppIcons) {
                                FokusAppIcon(
                                    app = app,
                                    style = settings.iconStyle,
                                    size = settings.iconSizeDp.coerceIn(24f, 52f).dp,
                                    fontFamily = activeFont
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                            }
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontFamily = activeFont,
                                fontSize = settings.menuFontSizeSp.sp,
                                fontWeight = settings.fontWeightPreset.weight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // INDEPENDENT FLEXIBLE HOME TYPOGRAPHY SLIDERS (Jam, Tanggal, Widget, Menu!)
        item {
            SectionLabel("ATUR UKURAN JAM & TANGGAL (TERPISAH)")
            SettingsCardContainer {
                SliderWithValue(
                    title = "Ukuran Angka Jam",
                    valueText = "${(settings.clockScale * 100).roundToInt()}%",
                    value = settings.clockScale,
                    valueRange = 0.70f..1.80f,
                    onValueChange = onClockScaleChange
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Kecil" to 0.85f,
                        "Pas" to 1.10f,
                        "Besar" to 1.32f,
                        "Jumbo" to 1.60f
                    ).forEach { (label, presetVal) ->
                        FilterChip(
                            selected = kotlin.math.abs(settings.clockScale - presetVal) < 0.05f,
                            onClick = { onClockScaleChange(presetVal) },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(14.dp))
                SliderWithValue(
                    title = "Ukuran Tanggal & Hari",
                    valueText = "${(settings.dateScale * 100).roundToInt()}%",
                    value = settings.dateScale,
                    valueRange = 0.70f..1.70f,
                    onValueChange = onDateScaleChange
                )
                Spacer(modifier = Modifier.height(14.dp))
                SliderWithValue(
                    title = "Skala Elemen Widget & Dial",
                    valueText = "${(settings.heroScale * 100).roundToInt()}%",
                    value = settings.heroScale,
                    valueRange = 0.75f..1.50f,
                    onValueChange = onHeroScaleChange
                )
                Spacer(modifier = Modifier.height(14.dp))
                SliderWithValue(
                    title = "Ukuran Font Menu & App Drawer",
                    valueText = "${settings.menuFontSizeSp.roundToInt()} sp",
                    value = settings.menuFontSizeSp,
                    valueRange = 12f..32f,
                    onValueChange = onMenuFontSizeChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onResetTypographyScales,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Semua Ukuran ke Default", fontSize = 12.5.sp)
                }
            }
        }

        // FONT WEIGHT SELECTOR
        item {
            SectionLabel("KETEBALAN FONT MENU")
            SettingsCardContainer {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontWeightPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.fontWeightPreset == preset,
                            onClick = { onFontWeightChange(preset) },
                            label = {
                                Text(
                                    text = preset.label,
                                    fontFamily = activeFont,
                                    fontWeight = preset.weight
                                )
                            }
                        )
                    }
                }
            }
        }

        // 6 VISUAL FONT FAMILY CARDS (each rendered in its own real typeface!)
        item { SectionLabel("PILIH GAYA FONT (6 PILIHAN)") }

        items(FontPreset.entries.size) { idx ->
            val preset = FontPreset.entries[idx]
            val family = resolveFontFamily(preset)
            val isSelected = settings.fontPreset == preset

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surface
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onFontPresetChange(preset) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aa",
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    fontFamily = family,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(50.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.label,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = family,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${preset.vibe} • Fokus 18:54",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = family,
                        fontSize = 12.sp
                    )
                }
                if (isSelected) {
                    CheckBadge()
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 3: IKON & TAMPILAN
 * ========================================================================= */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsAppearanceSubPage(
    settings: LauncherSettings,
    sampleApps: List<AppInfo>,
    onHomeFavoritesStyleChange: (HomeFavoritesStyle) -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onIconStyleChange: (IconStyle) -> Unit,
    onAnimateIconsChange: (Boolean) -> Unit,
    onIconSizeChange: (Float) -> Unit,
    onHideStatusBarChange: (Boolean) -> Unit,
    onHideNavBarChange: (Boolean) -> Unit,
    onShowIconsChange: (Boolean) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPreset) -> Unit
) {
    val activeFont = remember(settings.fontPreset) { resolveFontFamily(settings.fontPreset) }

    // Pick 5 diverse showcase apps (preferring ones with matched vector glyphs for rich preview)
    val previewApps = remember(sampleApps) {
        val withGlyph = sampleApps.filter { it.glyphKey.isNotEmpty() }.distinctBy { it.glyphKey }
        val chosen = (withGlyph + sampleApps).distinctBy { it.id }.take(5)
        if (chosen.isNotEmpty()) {
            chosen
        } else {
            listOf(
                AppInfo("WhatsApp", "com.whatsapp", "Main", accentColorArgb = 0xFF34D399.toInt(), secondaryColorArgb = 0xFF10B981.toInt(), glyphKey = "whatsapp", orbVariant = 0),
                AppInfo("Instagram", "com.instagram.android", "Main", accentColorArgb = 0xFFF43F5E.toInt(), secondaryColorArgb = 0xFFA855F7.toInt(), glyphKey = "instagram", orbVariant = 1),
                AppInfo("YouTube", "com.google.android.youtube", "Main", accentColorArgb = 0xFFEF4444.toInt(), secondaryColorArgb = 0xFFF97316.toInt(), glyphKey = "youtube", orbVariant = 3),
                AppInfo("Spotify", "com.spotify.music", "Main", accentColorArgb = 0xFF22C55E.toInt(), secondaryColorArgb = 0xFF14B8A6.toInt(), glyphKey = "spotify", orbVariant = 2),
                AppInfo("Chrome", "com.android.chrome", "Main", accentColorArgb = 0xFF38BDF8.toInt(), secondaryColorArgb = 0xFF6366F1.toInt(), glyphKey = "chrome", orbVariant = 6)
            )
        }
    }

    // Zero-idle one-shot spring spin on tap or style change (0% idle CPU/GPU — never runs a 120Hz loop!)
    val previewSpin = remember { Animatable(0f) }
    var spinTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.iconStyle, spinTrigger) {
        if (settings.animateIcons && settings.iconStyle == IconStyle.ORBIT_DOTS) {
            previewSpin.animateTo(
                targetValue = previewSpin.value + 160f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessVeryLow
                )
            )
        }
    }
    val previewAngleProvider: (() -> Float)? = if (settings.animateIcons) {
        remember(previewSpin) { { previewSpin.value } }
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            SectionLabel("PINTASAN APLIKASI DI LAYAR UTAMA")
            SettingsCardContainer {
                Text(
                    text = "Pilih cara menampilkan aplikasi favorit di Home (template Pomodoro & Nordic Fog tetap 100% bebas aplikasi).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                HomeFavoritesStyle.entries.forEach { style ->
                    val selected = settings.homeFavoritesStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                else Color.Transparent
                            )
                            .border(
                                width = if (selected) 1.2.dp else 0.8.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onHomeFavoritesStyleChange(style) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.label,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = JakartaFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = style.subtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = JakartaFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                        if (selected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CheckBadge()
                        }
                    }
                }
                if (settings.favoritePackages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenReorderFavorites,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Atur Urutan Titik Favorit (${settings.favoritePackages.size} App)")
                    }
                }
            }
        }

        // Interactive One-Shot Icon Showcase Bar (tap to spin!)
        item {
            SectionLabel("PREVIEW IKON AKTIF (KETUK UNTUK PUTAR)")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF09090C),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
                    .clickable { spinTrigger += 1 }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        previewApps.forEach { app ->
                            FokusAppIcon(
                                app = app,
                                style = settings.iconStyle,
                                size = settings.iconSizeDp.coerceIn(28f, 52f).dp,
                                fontFamily = activeFont,
                                orbitAngleProvider = previewAngleProvider
                            )
                        }
                    }
                    Text(
                        text = "${settings.iconStyle.label}  •  ${settings.iconSizeDp.roundToInt()}dp",
                        color = Color.White.copy(alpha = 0.54f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 11.5.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        item { SectionLabel("GAYA PENGEMASAN IKON (5 PILIHAN)") }

        items(IconStyle.entries.size) { idx ->
            val style = IconStyle.entries[idx]
            val selected = settings.iconStyle == style
            val badgeSample = previewApps[idx % previewApps.size]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surface
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onIconStyleChange(style) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FokusAppIcon(
                    app = badgeSample,
                    style = style,
                    size = 42.dp,
                    fontFamily = activeFont,
                    orbitAngleProvider = if (style == IconStyle.ORBIT_DOTS) previewAngleProvider else null
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = style.label,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = JakartaFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = style.subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JakartaFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
                if (selected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CheckBadge()
                }
            }
        }

        item {
            SectionLabel("UKURAN, ANIMASI & LAYAR BERSIH")
            SettingsCardContainer {
                SliderWithValue(
                    title = "Ukuran Ikon Aplikasi",
                    valueText = "${settings.iconSizeDp.roundToInt()} dp",
                    value = settings.iconSizeDp,
                    valueRange = 24f..58f,
                    onValueChange = onIconSizeChange
                )
                Spacer(modifier = Modifier.height(14.dp))
                ToggleRow(
                    title = "Animasi Ikon Interaktif",
                    subtitle = "Orbit berputar halus mengikuti scroll & sentuhan (0% CPU saat diam — hemat baterai)",
                    checked = settings.animateIcons,
                    onCheckedChange = onAnimateIconsChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Sembunyikan Status Bar Atas",
                    subtitle = "Hilangkan jam, sinyal, baterai & notif di atas agar layar 100% clean (geser dari atas untuk intip)",
                    checked = settings.hideStatusBar,
                    onCheckedChange = onHideStatusBarChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Sembunyikan 3 Tombol Bawah",
                    subtitle = "Hilangkan bar tombol navigasi bawah di Home & App Drawer agar layar penuh edge-to-edge",
                    checked = settings.hideNavBar,
                    onCheckedChange = onHideNavBarChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Tampilkan Ikon Aplikasi",
                    subtitle = "Matikan untuk tampilan daftar teks murni",
                    checked = settings.showAppIcons,
                    onCheckedChange = onShowIconsChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Format Jam 24 Jam",
                    subtitle = "Tampilkan format 24 jam pada widget layar utama",
                    checked = settings.use24HourClock,
                    onCheckedChange = onUse24HourChange
                )
            }
        }

        item {
            SectionLabel("TEMA & WARNA AKSEN")
            SettingsCardContainer {
                Text(
                    text = "Mode Tema",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Warna Aksen",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        val isSelected = settings.accentPreset == preset
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(preset.hex))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onAccentChange(preset) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = preset.label,
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 4: NAVIGASI GESTURE & KUNCI LAYAR
 * ========================================================================= */
@Composable
private fun GesturesSubPage(
    settings: LauncherSettings,
    allInstalledApps: List<AppInfo>,
    isAccessibilityEnabled: Boolean,
    hasWriteSecureSettings: Boolean,
    isGlobalNavBarHidden: Boolean,
    isPlayDistribution: Boolean,
    onHideNavBarChange: (Boolean) -> Unit,
    onEdgeNavGesturesChange: (Boolean) -> Unit,
    onEdgeSensitivityChange: (Float) -> Unit,
    onHideGlobalNavBarChange: (Boolean) -> Unit,
    onGestureSlotChange: (GestureSlot, GestureAction, String?) -> Unit,
    onCornerShortcutsEnabledChange: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenSelfAppInfo: () -> Unit
) {
    val context = LocalContext.current
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    val grantCmd = remember(context.packageName) {
        HyperOsNavHelper.grantPermissionCmd(context.packageName)
    }

    fun copyCommand(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        copiedLabel = label
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        item { SectionLabel("LAYANAN AKSESIBILITAS (GESTURE & KUNCI LAYAR)") }

        item {
            SettingsCardContainer {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (isAccessibilityEnabled) Color(0xFF4ADE80) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isAccessibilityEnabled) {
                            "Aktif — Navigasi Gesture & Kunci Layar siap!"
                        } else {
                            "Belum aktif — nyalakan agar Gesture Tepi & Kunci Layar jalan"
                        },
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!isAccessibilityEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Di Poco / HyperOS & Android 13+: jika abu-abu, buka Info Aplikasi → scroll paling bawah → nyalakan 'Allow restricted settings', lalu kembali ke Aksesibilitas.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenAccessibilitySettings) {
                            Text("Buka Aksesibilitas", fontSize = 12.5.sp)
                        }
                        OutlinedButton(onClick = onOpenSelfAppInfo) {
                            Text("Info Aplikasi", fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        item { SectionLabel("NAVIGASI GESTURE FULL-SCREEN (PENGGANTI 3 TOMBOL)") }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Sembunyikan 3 Tombol di Launcher",
                    subtitle = "Hilangkan bar tombol bawah di Home & App Drawer agar 100% clean (langsung aktif tanpa ADB)",
                    checked = settings.hideNavBar,
                    onCheckedChange = onHideNavBarChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Navigasi Gesture Tepi (Seluruh HP)",
                    subtitle = "Geser kiri/kanan = Back • Geser bawah tengah = Home • Geser bawah & tahan = Recent Apps (0% CPU saat diam)",
                    checked = settings.edgeNavGesturesEnabled,
                    onCheckedChange = onEdgeNavGesturesChange
                )

                if (settings.edgeNavGesturesEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SliderWithValue(
                        title = "Lebar Area Sentuh Tepi Kiri/Kanan",
                        valueText = "${settings.edgeGestureSensitivityDp.roundToInt()} dp",
                        value = settings.edgeGestureSensitivityDp,
                        valueRange = 14f..32f,
                        onValueChange = onEdgeSensitivityChange
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Panduan Gesture Aktif:",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• Di aplikasi lain: geser tepi Kiri/Kanan → Back, geser Bawah → Home, geser Bawah & tahan → Recent Apps\n" +
                                    "• Di Home & App Drawer: tepi Kiri & Kanan bawah otomatis jadi Niagara Alphabet Scrubber (nyaman tangan kiri & kanan!)\n" +
                                    "• Geser horizontal area atas Home → ganti Template\n" +
                                    "• Geser horizontal area bawah Home (zona jempol) → Google Cepat (bisa diubah di bawah)",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }

        if (!isPlayDistribution) {
            item { SectionLabel("HILANGKAN 3 TOMBOL DI SEMUA APP (HYPEROS / POCO)") }

            item {
                SettingsCardContainer {
                    if (hasWriteSecureSettings) {
                        val canToggleGlobal = isAccessibilityEnabled && settings.edgeNavGesturesEnabled
                        ToggleRow(
                            title = "Sembunyikan 3 Tombol di Semua Aplikasi",
                            subtitle = if (canToggleGlobal) {
                                "Aktifkan force_fsg_nav_bar di HyperOS agar 3 tombol hilang sampai ke dalam WA, IG, Chrome, dll."
                            } else {
                                "Nyalakan Aksesibilitas & Navigasi Gesture Tepi dulu sebelum menyembunyikan tombol sistem"
                            },
                            checked = settings.hideGlobalNavBar || isGlobalNavBarHidden,
                            onCheckedChange = { wantHide ->
                                if (!wantHide || canToggleGlobal) {
                                    onHideGlobalNavBarChange(wantHide)
                                }
                            }
                        )
                    } else {
                        Text(
                            text = "HyperOS mengunci 3 tombol bawah di dalam aplikasi lain (WA, IG, dll.) saat memakai launcher pihak ketiga. Untuk menyembunyikannya tanpa root, jalankan 1 perintah lewat aplikasi Shizuku / aShell di HP (atau ADB PC):",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Color(0xFF09090C),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = grantCmd,
                                color = Color(0xFF4ADE80),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { copyCommand("izin", grantCmd) }
                            ) {
                                Text(
                                    text = if (copiedLabel == "izin") "Tersalin ✓" else "Salin Perintah Izin",
                                    fontSize = 12.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { copyCommand("langsung", HyperOsNavHelper.DIRECT_HIDE_CMD) }
                            ) {
                                Text(
                                    text = if (copiedLabel == "langsung") "Tersalin ✓" else "Salin Hide Langsung",
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item { SectionLabel("AKSI GESTURE LAYAR UTAMA (DROPDOWN RINGKAS)") }

        item {
            SettingsCardContainer {
                GestureDropdownSelector(
                    label = "Geser ke Kiri Area Bawah (Zona Jempol)",
                    slot = GestureSlot.BOTTOM_SWIPE_LEFT,
                    settings = settings,
                    allApps = allInstalledApps,
                    onSlotChange = onGestureSlotChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                GestureDropdownSelector(
                    label = "Geser ke Kanan Area Bawah (Zona Jempol)",
                    slot = GestureSlot.BOTTOM_SWIPE_RIGHT,
                    settings = settings,
                    allApps = allInstalledApps,
                    onSlotChange = onGestureSlotChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                GestureDropdownSelector(
                    label = "Ketuk Dua Kali Area Tengah (Double Tap)",
                    slot = GestureSlot.DOUBLE_TAP,
                    settings = settings,
                    allApps = allInstalledApps,
                    onSlotChange = onGestureSlotChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                GestureDropdownSelector(
                    label = "Geser ke Atas (Swipe Up)",
                    slot = GestureSlot.SWIPE_UP,
                    settings = settings,
                    allApps = allInstalledApps,
                    onSlotChange = onGestureSlotChange
                )
                Spacer(modifier = Modifier.height(12.dp))
                GestureDropdownSelector(
                    label = "Geser ke Bawah (Swipe Down)",
                    slot = GestureSlot.SWIPE_DOWN,
                    settings = settings,
                    allApps = allInstalledApps,
                    onSlotChange = onGestureSlotChange
                )
            }
        }

        item { SectionLabel("GESTUR 4 SUDUT RAHASIA (POJOK TAK TERLIHAT)") }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Aktifkan 4 Sudut Rahasia",
                    subtitle = "Ketuk 2× di salah satu pojok layar Home untuk aksi instan atau buka aplikasi langsung (ketuk 2× di tengah tetap Lock Screen)",
                    checked = settings.cornerShortcutsEnabled,
                    onCheckedChange = onCornerShortcutsEnabledChange
                )
                if (settings.cornerShortcutsEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kiri Bawah (Ketuk 2×)",
                        slot = GestureSlot.CORNER_BOTTOM_LEFT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kanan Bawah (Ketuk 2×)",
                        slot = GestureSlot.CORNER_BOTTOM_RIGHT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kiri Atas (Ketuk 2×)",
                        slot = GestureSlot.CORNER_TOP_LEFT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GestureDropdownSelector(
                        label = "Pojok Kanan Atas (Ketuk 2×)",
                        slot = GestureSlot.CORNER_TOP_RIGHT,
                        settings = settings,
                        allApps = allInstalledApps,
                        onSlotChange = onGestureSlotChange
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 5: WIDGET & APLIKASI TERSEMBUNYI
 * ========================================================================= */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetsAppsSubPage(
    settings: LauncherSettings,
    favoriteAppsCount: Int,
    hiddenApps: List<AppInfo>,
    mindfulApps: List<AppInfo>,
    savedTodayCount: Int,
    onHomeFavoritesStyleChange: (HomeFavoritesStyle) -> Unit,
    onSortFrequentChange: (Boolean) -> Unit,
    onResetLaunchCounts: () -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onPickWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onUnhideApp: (String) -> Unit,
    onToggleMindfulApp: (String) -> Unit,
    onMindfulSecondsChange: (Int) -> Unit,
    onOpenFocusHub: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item { SectionLabel("TITIK PINTASAN & FAVORIT LAYAR UTAMA ($favoriteAppsCount)") }

        item {
            SettingsCardContainer {
                Text(
                    text = "Layar utama sekarang default Bersih Total tanpa pintasan aplikasi atau titik. Kamu bisa menyalakan Titik Minimalis atau Klasik di sini kapan saja.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeFavoritesStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.homeFavoritesStyle == style,
                            onClick = { onHomeFavoritesStyleChange(style) },
                            label = { Text(style.label, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenReorderFavorites,
                    enabled = favoriteAppsCount > 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (favoriteAppsCount > 0) "Atur Urutan Favorit ($favoriteAppsCount App)"
                        else "Belum Ada Aplikasi Favorit"
                    )
                }
            }
        }

        item { SectionLabel("APP DRAWER PINTAR") }

        item {
            SettingsCardContainer {
                ToggleRow(
                    title = "Urutkan Sering Dibuka per Huruf",
                    subtitle = "Di dalam tiap huruf A–Z, aplikasi yang paling sering dibuka otomatis naik ke atas. Lompatan alfabet juga berhenti nyaman di tengah layar.",
                    checked = settings.sortFrequentPerLetter,
                    onCheckedChange = onSortFrequentChange
                )
                if (settings.appLaunchCounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${settings.appLaunchCounts.size} aplikasi tercatat lokal di HP",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        OutlinedButton(onClick = onResetLaunchCounts) {
                            Text("Reset Urutan", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item { SectionLabel("FOKUS HUB & JEDA SADAR (ANTI-DOOMSCROLL)") }

        item {
            SettingsCardContainer {
                Text(
                    text = "Jeda Sadar menahan otomatis selama beberapa detik napas sebelum membuka aplikasi pengalih fokus (seperti TikTok/Instagram).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Hari ini: ${savedTodayCount}× distraksi tertahan  •  ${mindfulApps.size} aplikasi dijaga",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 4, 6).forEach { sec ->
                        val active = settings.mindfulPauseSeconds == sec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onMindfulSecondsChange(sec) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$sec detik",
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenFocusHub,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Buka Template Pomodoro (Lumina Portrait)")
                }
            }
        }

        if (mindfulApps.isNotEmpty()) {
            item { SectionLabel("APLIKASI DIJAGA JEDA SADAR (${mindfulApps.size})") }
            items(mindfulApps.size) { idx ->
                val app = mindfulApps[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = app.label,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedButton(onClick = { onToggleMindfulApp(app.packageName) }) {
                        Text("Lepas")
                    }
                }
            }
        }

        item { SectionLabel("WIDGET ANDROID TAMBAHAN") }

        item {
            SettingsCardContainer {
                Text(
                    text = "Pasang widget dari aplikasi lain (kalender, catatan, cuaca, dll) langsung di layar utama.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onPickWidget) {
                        Text(
                            if (settings.pinnedWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID)
                                "Pilih Widget"
                            else
                                "Ganti Widget"
                        )
                    }
                    if (settings.pinnedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                        OutlinedButton(onClick = onRemoveWidget) {
                            Text("Hapus Widget")
                        }
                    }
                }
            }
        }

        item { SectionLabel("APLIKASI TERSEMBUNYI (${hiddenApps.size})") }

        if (hiddenApps.isEmpty()) {
            item {
                SettingsCardContainer {
                    Text(
                        text = "Belum ada aplikasi yang disembunyikan. Tekan lama aplikasi di App Drawer untuk menyembunyikannya.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            items(hiddenApps.size) { idx ->
                val app = hiddenApps[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = app.label,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedButton(onClick = { onUnhideApp(app.packageName) }) {
                        Text("Tampilkan")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SUB-PAGE 6: SISTEM & UPDATE APLIKASI
 * ========================================================================= */
@Composable
private fun SystemUpdateSubPage(
    currentVersion: String,
    isPlayDistribution: Boolean,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    availableUpdate: UpdateInfo?,
    downloadProgress: Float?,
    onCheckUpdate: () -> Unit,
    onDownloadAndInstallUpdate: (UpdateInfo) -> Unit,
    onOpenPlayStoreUpdate: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        item { SectionLabel(if (isPlayDistribution) "UPDATE RESMI GOOGLE PLAY" else "UPDATE LANGSUNG DARI APLIKASI") }

        item {
            SettingsCardContainer {
                Text(
                    text = "Versi terpasang: v$currentVersion",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (isPlayDistribution) {
                    Text(
                        text = "Terpasang melalui Google Play Store (Internal Testing). Pembaruan dikelola resmi & aman lewat Play Store.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onOpenPlayStoreUpdate) {
                        Text("Cek Update di Play Store")
                    }
                } else {
                    Text(
                        text = "Pembaruan diambil langsung dari GitHub Releases (R8 ringan & aman).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (updateStatusMessage != null) {
                        Text(
                            text = updateStatusMessage,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (downloadProgress != null) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onCheckUpdate,
                            enabled = !isCheckingUpdate && downloadProgress == null
                        ) {
                            Text(if (isCheckingUpdate) "Mengecek..." else "Cek Update")
                        }

                        if (availableUpdate != null && downloadProgress == null) {
                            Button(onClick = { onDownloadAndInstallUpdate(availableUpdate) }) {
                                Text("Install v${availableUpdate.latestVersion}")
                            }
                        }
                    }
                }
            }
        }

        item { SectionLabel("LAUNCHER BAWAAN HP") }

        item {
            SettingsCardContainer {
                Text(
                    text = "Atur Fokus Launcher sebagai Home App bawaan agar tombol Home selalu kembali ke sini.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenDefaultLauncherSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Jadikan Fokus Launcher sebagai Default")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/* =========================================================================
 * SHARED UI COMPONENTS FOR SETTINGS
 * ========================================================================= */
@Composable
private fun SettingsHubRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    badgeActive: Boolean? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = JakartaFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (badgeActive != null) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (badgeActive) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = JakartaFontFamily,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsCardContainer(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontFamily = JakartaFontFamily,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SliderWithValue(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = JakartaFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = JakartaFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun CheckBadge() {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = "Aktif",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TemplateCard(
    template: LauncherTemplate,
    clockHour24: Int,
    clockMinute: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (template == LauncherTemplate.DYNAMIC_SKY) {
            DynamicSkyMiniPreview(
                hour24 = clockHour24,
                minuteOfHour = clockMinute,
                modifier = Modifier
                    .size(width = 54.dp, height = 78.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            )
        } else {
            Image(
                painter = painterResource(id = templatePreviewRes(template)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 54.dp, height = 78.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(0.6.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = template.label,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = JakartaFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                val badgeText = when {
                    template == LauncherTemplate.DYNAMIC_SKY -> "LIVE SKY"
                    template == LauncherTemplate.IOS_GLASS -> "iOS 26"
                    template.isPomodoro && template.isLandscape -> "LANDSCAPE"
                    template.isPomodoro -> "PORTRAIT"
                    else -> null
                }
                if (badgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = JakartaFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = template.subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = JakartaFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        if (selected) CheckBadge()
    }
}

private fun templatePreviewRes(template: LauncherTemplate): Int = when (template) {
    LauncherTemplate.COASTLINE_NOIR -> R.drawable.bg_dark_coastline
    LauncherTemplate.CRIMSON_CARBON -> R.drawable.bg_crimson_carbon
    LauncherTemplate.NORDIC_FOG -> R.drawable.bg_nordic_fog
    LauncherTemplate.NOIR_SIGNAL -> R.drawable.bg_noir_signal
    LauncherTemplate.KYOTO_PAPER -> R.drawable.bg_kyoto_paper
    LauncherTemplate.CHRONO_NOIR -> R.drawable.bg_chrono_noir
    LauncherTemplate.DYNAMIC_SKY -> R.drawable.bg_dark_coastline
    LauncherTemplate.IOS_GLASS -> R.drawable.bg_ios_liquid_glass
    LauncherTemplate.POMODORO_PORTRAIT -> R.drawable.bg_pomodoro_portrait
    LauncherTemplate.POMODORO_LANDSCAPE -> R.drawable.bg_pomodoro_landscape
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = JakartaFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = JakartaFontFamily,
                fontSize = 12.sp
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Compact 1-row Dropdown Gesture Selector supporting ALL 21 actions + direct App Launch picker.
 * Replaces bulky multi-line chip walls with a clean, scannable dropdown UI.
 */
@Composable
private fun GestureDropdownSelector(
    label: String,
    slot: GestureSlot,
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    onSlotChange: (GestureSlot, GestureAction, String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    val selectedAction = settings.actionFor(slot)
    val selectedPkg = settings.appPackageFor(slot)
    val selectedApp = remember(selectedPkg, allApps) {
        if (selectedPkg.isNullOrBlank()) null else allApps.firstOrNull { it.packageName == selectedPkg }
    }

    val displayValue = when {
        selectedAction == GestureAction.LAUNCH_APP && selectedApp != null -> "Buka App · ${selectedApp.label}"
        selectedAction == GestureAction.LAUNCH_APP && !selectedPkg.isNullOrBlank() -> "Buka App · $selectedPkg"
        selectedAction == GestureAction.LAUNCH_APP -> "Buka Aplikasi (Ketuk untuk pilih)"
        else -> selectedAction.label
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f),
            fontFamily = JakartaFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(
                        width = 0.9.dp,
                        color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { expanded = true }
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedAction == GestureAction.LAUNCH_APP && selectedApp != null) {
                        FokusAppIcon(
                            app = selectedApp,
                            style = settings.iconStyle,
                            size = 22.dp
                        )
                    }
                    Text(
                        text = displayValue,
                        color = if (selectedAction == GestureAction.NONE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        fontFamily = JakartaFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = if (selectedAction == GestureAction.NONE) FontWeight.Normal else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedAction == GestureAction.LAUNCH_APP) {
                        Text(
                            text = "Ganti App",
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = JakartaFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAppPicker = true }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = "Pilih aksi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(if (expanded) 270f else 90f)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.84f)
            ) {
                GestureAction.entries.forEach { action ->
                    val isCurrent = action == selectedAction
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = action.label,
                                fontFamily = JakartaFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = if (isCurrent || action == GestureAction.LAUNCH_APP) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    action == GestureAction.LAUNCH_APP -> MaterialTheme.colorScheme.onBackground
                                    else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                                }
                            )
                        },
                        trailingIcon = if (isCurrent) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            if (action == GestureAction.LAUNCH_APP) {
                                showAppPicker = true
                            } else {
                                onSlotChange(slot, action, null)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        GestureAppPickerDialog(
            title = "Pilih Aplikasi untuk $label",
            allApps = allApps,
            selectedPackage = selectedPkg,
            iconStyle = settings.iconStyle,
            onSelectApp = { app ->
                showAppPicker = false
                onSlotChange(slot, GestureAction.LAUNCH_APP, app.packageName)
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

@Composable
private fun GestureAppPickerDialog(
    title: String,
    allApps: List<AppInfo>,
    selectedPackage: String?,
    iconStyle: IconStyle,
    onSelectApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            allApps
        } else {
            allApps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontFamily = JakartaFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    placeholder = { Text("Cari aplikasi (contoh: WhatsApp, BCA)...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(
                        items = filtered,
                        key = { it.id }
                    ) { app ->
                        val isSelected = app.packageName == selectedPackage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FokusAppIcon(
                                app = app,
                                style = iconStyle,
                                size = 30.dp
                            )
                            Text(
                                text = app.label,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = JakartaFontFamily,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Terpilih",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
