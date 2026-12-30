package com.fokus.launcher.ui

import android.appwidget.AppWidgetManager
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AccentPreset
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.GestureAction
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.TextSizePreset
import com.fokus.launcher.data.ThemeMode
import com.fokus.launcher.data.UpdateInfo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hiddenApps: List<AppInfo>,
    currentVersion: String,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    availableUpdate: UpdateInfo?,
    downloadProgress: Float?,
    onUserNameChange: (String) -> Unit,
    onUseBuiltInWallpaperChange: (Boolean) -> Unit,
    onMonochromeIconsChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPreset) -> Unit,
    onTextSizeChange: (TextSizePreset) -> Unit,
    onShowIconsChange: (Boolean) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onDimAlphaChange: (Float) -> Unit,
    onSwipeUpChange: (GestureAction) -> Unit,
    onSwipeDownChange: (GestureAction) -> Unit,
    onDoubleTapChange: (GestureAction) -> Unit,
    onPickWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onUnhideApp: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadAndInstallUpdate: (UpdateInfo) -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Pengaturan Fokus Launcher",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // Profile / Hero Widget Name
            item {
                SectionTitle("Widget Sapaan")
                OutlinedTextField(
                    value = settings.userName,
                    onValueChange = onUserNameChange,
                    label = { Text("Nama di Widget (contoh: PAUZI)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Built-in Wallpaper & Monochrome Icons
            item {
                SectionTitle("Gaya Minimalis")
                ToggleRow(
                    title = "Background Dark Coastline",
                    subtitle = "Gunakan wallpaper bawaan gelap bergaya pantai monokrom",
                    checked = settings.useBuiltInWallpaper,
                    onCheckedChange = onUseBuiltInWallpaperChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Ikon Monokrom Putih",
                    subtitle = "Ubah semua ikon aplikasi jadi putih bersih anti-distraksi",
                    checked = settings.monochromeIcons,
                    onCheckedChange = onMonochromeIconsChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Tampilkan Ikon Aplikasi",
                    subtitle = "Matikan untuk mode teks murni",
                    checked = settings.showAppIcons,
                    onCheckedChange = onShowIconsChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Format Jam 24 Jam",
                    subtitle = "Gunakan format 24 jam di widget layar utama",
                    checked = settings.use24HourClock,
                    onCheckedChange = onUse24HourChange
                )
            }

            // Theme Mode
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SectionTitle("Mode Tema")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }

            // Accent Color
            item {
                SectionTitle("Warna Aksen")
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

            // Text Size
            item {
                SectionTitle("Ukuran Teks & Daftar")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.textSizePreset == preset,
                            onClick = { onTextSizeChange(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }

            // Wallpaper Dim
            item {
                SectionTitle("Redupkan Wallpaper (${(settings.wallpaperDimAlpha * 100).toInt()}%)")
                Slider(
                    value = settings.wallpaperDimAlpha,
                    onValueChange = onDimAlphaChange,
                    valueRange = 0f..0.85f
                )
            }

            // Widgets
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SectionTitle("Widget Android Tambahan")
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

            // Gestures
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SectionTitle("Gesture Layar Utama")
                GestureSelector("Geser ke Atas (Swipe Up)", settings.swipeUpAction, onSwipeUpChange)
                Spacer(modifier = Modifier.height(10.dp))
                GestureSelector("Geser ke Bawah (Swipe Down)", settings.swipeDownAction, onSwipeDownChange)
                Spacer(modifier = Modifier.height(10.dp))
                GestureSelector("Ketuk Dua Kali (Double Tap)", settings.doubleTapAction, onDoubleTapChange)
            }

            // Hidden Apps
            if (hiddenApps.isNotEmpty()) {
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionTitle("Aplikasi Tersembunyi (${hiddenApps.size})")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        hiddenApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = app.label,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                OutlinedButton(onClick = { onUnhideApp(app.packageName) }) {
                                    Text("Tampilkan")
                                }
                            }
                        }
                    }
                }
            }

            // In-App Updater
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SectionTitle("Update Aplikasi")
                Text(
                    text = "Versi terpasang: v$currentVersion",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (updateStatusMessage != null) {
                    Text(
                        text = updateStatusMessage,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (downloadProgress != null) {
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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

            // Default Launcher
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SectionTitle("Launcher Bawaan")
                Button(
                    onClick = onOpenDefaultLauncherSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Jadikan Fokus Launcher sebagai Default")
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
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
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GestureSelector(
    label: String,
    selected: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    Column {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GestureAction.entries.forEach { action ->
                FilterChip(
                    selected = selected == action,
                    onClick = { onSelect(action) },
                    label = { Text(action.label, fontSize = 12.sp) }
                )
            }
        }
    }
}
