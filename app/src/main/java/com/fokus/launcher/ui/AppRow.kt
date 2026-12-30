package com.fokus.launcher.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.FontPreset
import com.fokus.launcher.data.FontWeightPreset
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.ui.theme.resolveFontFamily

private val RowClipShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    isFavorite: Boolean,
    showIcon: Boolean,
    iconStyle: IconStyle,
    iconSizeDp: Float,
    fontPreset: FontPreset,
    fontWeightPreset: FontWeightPreset,
    fontSizeSp: Float,
    animateIcons: Boolean = true,
    orbitAngleProvider: (() -> Float)? = null,
    externalEmphasis: Float = 0f,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmHide by remember { mutableStateOf(false) }
    val fontFamily = remember(fontPreset) { resolveFontFamily(fontPreset) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (animateIcons && isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_press_scale"
    )
    val pressEmphasis by animateFloatAsState(
        targetValue = if (animateIcons && isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "icon_press_emph"
    )
    val combinedEmphasis = maxOf(externalEmphasis, pressEmphasis)

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RowClipShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            if (showIcon) {
                FokusAppIcon(
                    app = app,
                    style = iconStyle,
                    size = iconSizeDp.dp,
                    fontFamily = fontFamily,
                    orbitAngleProvider = if (animateIcons) orbitAngleProvider else null,
                    emphasis = combinedEmphasis,
                    modifier = Modifier.graphicsLayer {
                        val s = pressScale * (1f + 0.08f * externalEmphasis)
                        scaleX = s
                        scaleY = s
                    }
                )
                Spacer(modifier = Modifier.width(18.dp))
            }

            Text(
                text = app.label,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.96f),
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                fontWeight = fontWeightPreset.weight,
                letterSpacing = 0.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (menuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "Hapus dari Favorit" else "Sematkan ke Favorit") },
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

        if (confirmHide) {
            AlertDialog(
                onDismissRequest = { confirmHide = false },
                title = { Text("Sembunyikan ${app.label}?") },
                text = {
                    Text("Aplikasi akan disembunyikan dari layar utama & App Drawer. Kamu bisa memunculkannya lagi kapan saja di Pengaturan → Widget & Aplikasi Tersembunyi.")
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
