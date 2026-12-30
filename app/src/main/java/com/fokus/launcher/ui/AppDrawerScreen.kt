package com.fokus.launcher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.resolveFontFamily
import kotlin.math.abs

@Immutable
sealed interface DrawerEntry {
    val key: String
    val sectionLetter: Char

    @Immutable
    data class Header(val letter: Char) : DrawerEntry {
        override val key: String = "h_$letter"
        override val sectionLetter: Char = letter
    }

    @Immutable
    data class App(val info: AppInfo) : DrawerEntry {
        override val key: String = info.id
        override val sectionLetter: Char = info.firstLetter
    }
}

fun buildDrawerEntries(apps: List<AppInfo>): Pair<List<DrawerEntry>, Map<Char, Int>> {
    val entries = ArrayList<DrawerEntry>(apps.size + 28)
    val indexMap = HashMap<Char, Int>(28)
    var lastLetter: Char? = null
    for (app in apps) {
        val letter = app.firstLetter
        if (letter != lastLetter) {
            indexMap[letter] = entries.size
            entries.add(DrawerEntry.Header(letter))
            lastLetter = letter
        }
        entries.add(DrawerEntry.App(app))
    }
    return entries to indexMap
}

@Composable
fun AppDrawerScreen(
    allApps: List<AppInfo>,
    defaultEntries: List<DrawerEntry>,
    defaultLetterIndexMap: Map<Char, Int>,
    settings: LauncherSettings,
    scrubLetter: Char?,
    scrubTick: Int,
    isScrubbing: Boolean,
    autoFocusSearch: Boolean,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val activeFont = remember(settings.fontPreset) { resolveFontFamily(settings.fontPreset) }

    // Shared draw-phase orbital clock — ONLY active while App Drawer is open (0% Home standby CPU!)
    val orbitPhaseProvider: (() -> Float)? = if (
        settings.animateIcons &&
        settings.showAppIcons &&
        settings.iconStyle == IconStyle.ORBIT_DOTS
    ) {
        val transition = rememberInfiniteTransition(label = "drawer_orbit")
        val phaseState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_phase"
        )
        remember(phaseState) { { phaseState.value } }
    } else {
        null
    }

    val favoriteSet = remember(settings.favoritePackages) {
        settings.favoritePackages.toHashSet()
    }

    val (entries, _) = remember(query, allApps, defaultEntries, defaultLetterIndexMap) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            defaultEntries to defaultLetterIndexMap
        } else {
            val filtered = allApps.filter { it.label.contains(trimmed, ignoreCase = true) }
            buildDrawerEntries(filtered)
        }
    }

    LaunchedEffect(scrubLetter, scrubTick) {
        if (scrubLetter != null) {
            if (query.isNotEmpty()) query = ""
            val target = defaultLetterIndexMap[scrubLetter]
            if (target != null && entries.isNotEmpty()) {
                val current = listState.firstVisibleItemIndex
                val delta = target - current
                if (abs(delta) > 10) {
                    val nearStart = if (delta > 0) {
                        (target - 5).coerceAtLeast(0)
                    } else {
                        (target + 5).coerceAtMost(entries.lastIndex)
                    }
                    listState.scrollToItem(nearStart)
                }
                listState.animateScrollToItem(target)
            }
        }
    }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val topSafeModifier = if (settings.hideStatusBar) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout)
    } else {
        Modifier.statusBarsPadding()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
            .then(topSafeModifier)
            .navigationBarsPadding()
            .padding(top = 12.dp, bottom = 8.dp)
    ) {
        // Ultra-clean Minimalist Top Bar (custom 1.9dp stroke icons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back_clean),
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = "Cari ${allApps.size} aplikasi...",
                        fontFamily = activeFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search_clean),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Hapus")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )

            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_tune_clean),
                    contentDescription = "Pengaturan",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 24.dp, end = 52.dp)
        ) {
            items(
                items = entries,
                key = { it.key },
                contentType = { if (it is DrawerEntry.Header) "header" else "app" }
            ) { entry ->
                val isHighlightedSection = isScrubbing && scrubLetter == entry.sectionLetter
                val sectionEmphasis by animateFloatAsState(
                    targetValue = if (isHighlightedSection) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "emph_${entry.key}"
                )

                when (entry) {
                    is DrawerEntry.Header -> {
                        Text(
                            text = entry.letter.toString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = activeFont,
                            fontSize = (settings.menuFontSizeSp * 0.92f).coerceIn(14f, 24f).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            modifier = Modifier
                                .padding(start = 4.dp, top = 20.dp, bottom = 6.dp)
                                .graphicsLayer {
                                    val s = 1f + (0.28f * sectionEmphasis)
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    translationX = 10f * sectionEmphasis
                                }
                        )
                    }

                    is DrawerEntry.App -> {
                        val app = entry.info
                        AppRow(
                            app = app,
                            isFavorite = app.packageName in favoriteSet,
                            showIcon = settings.showAppIcons,
                            iconStyle = settings.iconStyle,
                            iconSizeDp = settings.iconSizeDp,
                            fontPreset = settings.fontPreset,
                            fontWeightPreset = settings.fontWeightPreset,
                            fontSizeSp = settings.menuFontSizeSp,
                            animateIcons = settings.animateIcons,
                            orbitPhaseProvider = orbitPhaseProvider,
                            externalEmphasis = sectionEmphasis,
                            onClick = {
                                onLaunchApp(app)
                                onClose()
                            },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onHideApp = { onHideApp(app.packageName) },
                            onAppInfo = { onAppInfo(app.packageName) },
                            onUninstall = { onUninstall(app.packageName) },
                            modifier = Modifier.graphicsLayer {
                                translationX = 12f * sectionEmphasis
                                alpha = if (isScrubbing && !isHighlightedSection) 0.55f else 1f
                            }
                        )
                    }
                }
            }
            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}
