package com.fokus.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import com.fokus.launcher.ui.theme.resolveFontFamily

/**
 * Clean AMOLED modal panel to reorder pinned favorite apps via thumb drag-and-drop
 * OR instant 1-tap Up/Down controls (0% standby CPU).
 */
@Composable
fun FavoriteReorderOverlay(
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    onMoveFavorite: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activeFont = remember(settings.fontPreset) { resolveFontFamily(settings.fontPreset) }
    val rowStepPx = remember(density) { with(density) { 68.dp.toPx() } }

    var draggingPkg by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val currentFavorites by rememberUpdatedState(favoriteApps)
    val currentOnMove by rememberUpdatedState(onMoveFavorite)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040406).copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF101115))
                .border(0.9.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ATUR URUTAN TITIK FAVORIT",
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Urutan 1 → terakhir sesuai posisi titik dari kiri ke kanan di layar utama",
                        color = Color.White.copy(alpha = 0.54f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (favoriteApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada aplikasi favorit. Tekan lama aplikasi di App Drawer untuk menyematkannya ke layar utama.",
                        color = Color.White.copy(alpha = 0.62f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    favoriteApps.forEachIndexed { index, app ->
                        val isDragged = draggingPkg == app.packageName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .zIndex(if (isDragged) 4f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragged) dragOffsetY else 0f
                                    scaleX = if (isDragged) 1.03f else 1f
                                    scaleY = if (isDragged) 1.03f else 1f
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isDragged) Color(0xFF1E2027) else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = if (isDragged) 1.2.dp else 0.8.dp,
                                    color = if (isDragged) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.11f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Drag handle (6-dot tactile grip)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .pointerInput(app.packageName) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                draggingPkg = app.packageName
                                                dragOffsetY = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                if (draggingPkg == app.packageName) {
                                                    dragOffsetY += dragAmount
                                                    val list = currentFavorites
                                                    val curIdx = list.indexOfFirst { it.packageName == app.packageName }
                                                    if (curIdx >= 0) {
                                                        if (dragOffsetY > rowStepPx * 0.52f && curIdx < list.lastIndex) {
                                                            currentOnMove(curIdx, curIdx + 1)
                                                            dragOffsetY -= rowStepPx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        } else if (dragOffsetY < -rowStepPx * 0.52f && curIdx > 0) {
                                                            currentOnMove(curIdx, curIdx - 1)
                                                            dragOffsetY += rowStepPx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                draggingPkg = null
                                                dragOffsetY = 0f
                                            },
                                            onDragCancel = {
                                                draggingPkg = null
                                                dragOffsetY = 0f
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(14.dp, 18.dp)) {
                                    val dotR = 1.6.dp.toPx()
                                    val xs = listOf(size.width * 0.28f, size.width * 0.72f)
                                    val ys = listOf(size.height * 0.18f, size.height * 0.50f, size.height * 0.82f)
                                    val col = Color.White.copy(alpha = if (isDragged) 0.92f else 0.44f)
                                    for (x in xs) {
                                        for (y in ys) {
                                            drawCircle(color = col, radius = dotR, center = Offset(x, y))
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.width(34.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.85f))
                                )
                                Text(
                                    text = "${index + 1}",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (settings.showAppIcons) {
                                FokusAppIcon(
                                    app = app,
                                    style = settings.iconStyle,
                                    size = 32.dp,
                                    fontFamily = activeFont
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }

                            Text(
                                text = app.label,
                                color = Color.White.copy(alpha = 0.94f),
                                fontFamily = activeFont,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // 1-tap Move Up
                            ReorderArrowButton(
                                symbol = "↑",
                                enabled = index > 0,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveFavorite(index, index - 1)
                                }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            // 1-tap Move Down
                            ReorderArrowButton(
                                symbol = "↓",
                                enabled = index < favoriteApps.lastIndex,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveFavorite(index, index + 1)
                                }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            // Quick Remove
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRemoveFavorite(app.packageName)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Hapus Favorit",
                                    tint = Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Selesai",
                    color = Color(0xFF0A0A0C),
                    fontFamily = JakartaFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ReorderArrowButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (enabled) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.03f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = if (enabled) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.22f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
