package com.fokus.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily

/**
 * Ultra-minimalist Home Screen "Dot Shortcuts" bar (• • • • •).
 * Keeps every wallpaper & editorial template 100% pure while giving instant 1-tap muscle-memory
 * access to pinned favorite apps. Long-press any dot to peek its app name, reorder, or manage.
 * Thermal guarantee: 0% idle CPU/GPU (press scale animates strictly on touch only).
 */
@Composable
fun MinimalDotShortcutBar(
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    dotColor: Color = Color(0xFFF4F2ED),
    ringColor: Color = Color.White.copy(alpha = 0.22f),
    accentColor: Color = dotColor,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavoriteByDelta: (String, Int) -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onToggleMindful: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (favoriteApps.isEmpty()) return

    val dots = favoriteApps.take(7)
    val spacing = when {
        dots.size >= 7 -> 2.dp
        dots.size >= 5 -> 6.dp
        else -> 12.dp
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dots.forEachIndexed { idx, app ->
            MinimalDotButton(
                index = idx,
                app = app,
                dotColor = dotColor,
                ringColor = ringColor,
                accentColor = accentColor,
                isMindfulGuarded = app.packageName in settings.mindfulPackages,
                hasCustomName = app.packageName in settings.customAppLabels,
                onClick = { onLaunchApp(app) },
                onToggleFavorite = { onToggleFavorite(app.packageName) },
                onMoveLeft = if (idx > 0) ({ onMoveFavoriteByDelta(app.packageName, -1) }) else null,
                onMoveRight = if (idx < favoriteApps.lastIndex) ({ onMoveFavoriteByDelta(app.packageName, 1) }) else null,
                onOpenReorderFavorites = if (favoriteApps.size > 1) onOpenReorderFavorites else null,
                onToggleMindful = { onToggleMindful(app.packageName) },
                onRenameApp = { newName -> onRenameApp(app.packageName, newName) },
                onHideApp = { onHideApp(app.packageName) },
                onAppInfo = { onAppInfo(app.packageName) },
                onUninstall = { onUninstall(app.packageName) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalDotButton(
    index: Int,
    app: AppInfo,
    dotColor: Color,
    ringColor: Color,
    accentColor: Color,
    isMindfulGuarded: Boolean,
    hasCustomName: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveLeft: (() -> Unit)?,
    onMoveRight: (() -> Unit)?,
    onOpenReorderFavorites: (() -> Unit)?,
    onToggleMindful: () -> Unit,
    onRenameApp: (String?) -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val dotScale by animateFloatAsState(
        targetValue = if (isPressed) 1.42f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "dot_press_scale"
    )

    var menuExpanded by remember { mutableStateOf(false) }
    var confirmHide by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(app.label) { mutableStateOf(app.label) }

    Box(contentAlignment = Alignment.Center) {
        // Generous 44dp invisible touch zone for effortless 1-thumb accuracy
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuExpanded = true
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // Whisper-thin architectural halo ring
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (isPressed) 0.48f else 0.24f))
                    .border(
                        width = if (isPressed) 1.1.dp else 0.75.dp,
                        color = if (isPressed) accentColor.copy(alpha = 0.85f) else ringColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Pure precision center dot
                Box(
                    modifier = Modifier
                        .size(7.5.dp)
                        .clip(CircleShape)
                        .background(if (isPressed) accentColor else dotColor.copy(alpha = 0.92f))
                )
            }
        }

        if (menuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "● Titik #${index + 1} · ${app.label}",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onClick()
                    }
                )
                HorizontalDivider()
                if (onMoveLeft != null) {
                    DropdownMenuItem(
                        text = { Text("Geser Titik ke Kiri ←") },
                        onClick = {
                            menuExpanded = false
                            onMoveLeft()
                        }
                    )
                }
                if (onMoveRight != null) {
                    DropdownMenuItem(
                        text = { Text("Geser Titik ke Kanan →") },
                        onClick = {
                            menuExpanded = false
                            onMoveRight()
                        }
                    )
                }
                if (onOpenReorderFavorites != null) {
                    DropdownMenuItem(
                        text = { Text("Atur Urutan Titik...") },
                        onClick = {
                            menuExpanded = false
                            onOpenReorderFavorites()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Hapus dari Favorit") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_pin),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Ubah Nama Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cat_font),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        renameDraft = app.label
                        showRenameDialog = true
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isMindfulGuarded) "Matikan Jeda Sadar" else "Aktifkan Jeda Sadar") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cat_gesture),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleMindful()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Info Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_info_clean),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAppInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sembunyikan Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_hide),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        confirmHide = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Uninstall") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_trash_clean),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onUninstall()
                    }
                )
            }
        }

        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text("Ubah Nama Aplikasi") },
                text = {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it.take(36) },
                        label = { Text("Nama tampilan baru") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showRenameDialog = false
                            onRenameApp(renameDraft.trim().ifEmpty { null })
                        }
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    Row {
                        if (hasCustomName) {
                            TextButton(
                                onClick = {
                                    showRenameDialog = false
                                    onRenameApp(null)
                                }
                            ) {
                                Text("Reset Asli")
                            }
                        }
                        TextButton(onClick = { showRenameDialog = false }) {
                            Text("Batal")
                        }
                    }
                }
            )
        }

        if (confirmHide) {
            AlertDialog(
                onDismissRequest = { confirmHide = false },
                title = { Text("Sembunyikan ${app.label}?") },
                text = {
                    Text("Aplikasi akan disembunyikan dari layar utama & App Drawer. Kamu bisa memunculkannya lagi kapan saja di Pengaturan → Widget & Aplikasi.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmHide = false
                            onHideApp()
                        }
                    ) {
                        Text("Sembunyikan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmHide = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}
