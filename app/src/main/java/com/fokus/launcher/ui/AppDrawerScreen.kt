package com.fokus.launcher.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.SpotlightCommand
import com.fokus.launcher.data.SpotlightCommandId
import com.fokus.launcher.data.SpotlightEngine
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.resolveFontFamily
import kotlinx.coroutines.delay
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

fun buildDrawerEntries(
    apps: List<AppInfo>,
    launchCounts: Map<String, Int> = emptyMap(),
    sortFrequentPerLetter: Boolean = true
): Pair<List<DrawerEntry>, Map<Char, Int>> {
    val entries = ArrayList<DrawerEntry>(apps.size + 28)
    val indexMap = HashMap<Char, Int>(28)
    val grouped = apps.groupBy { it.firstLetter }
    val orderedLetters = grouped.keys.sorted()
    val frequencyComparator = compareByDescending<AppInfo> { launchCounts[it.packageName] ?: 0 }
        .thenBy { it.label.lowercase() }

    for (letter in orderedLetters) {
        val sectionApps = grouped[letter].orEmpty()
        if (sectionApps.isEmpty()) continue
        val orderedApps = if (sortFrequentPerLetter && launchCounts.isNotEmpty()) {
            sectionApps.sortedWith(frequencyComparator)
        } else {
            sectionApps
        }
        indexMap[letter] = entries.size
        entries.add(DrawerEntry.Header(letter))
        for (app in orderedApps) {
            entries.add(DrawerEntry.App(app))
        }
    }
    return entries to indexMap
}

@Composable
fun AppDrawerScreen(
    allApps: List<AppInfo>,
    defaultEntries: List<DrawerEntry>,
    defaultLetterIndexMap: Map<Char, Int>,
    settings: LauncherSettings,
    isFlashlightOn: Boolean,
    isFocusTimerActive: Boolean,
    scrubLetter: Char?,
    scrubTick: Int,
    isScrubbing: Boolean,
    autoFocusSearch: Boolean,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleMindful: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onRunSpotlightCommand: (SpotlightCommandId) -> Unit,
    onWebSearch: (String) -> Unit,
    onPlayStoreSearch: (String) -> Unit,
    onOpenFocusHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var copiedMathValue by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val fallbackViewportPx = remember(configuration.screenHeightDp, density) {
        with(density) { (configuration.screenHeightDp.dp - 130.dp).coerceAtLeast(320.dp).toPx() }
    }
    val activeFont = remember(settings.fontPreset) { resolveFontFamily(settings.fontPreset) }

    LaunchedEffect(copiedMathValue) {
        if (copiedMathValue != null) {
            delay(1400L)
            copiedMathValue = null
        }
    }

    // Scroll-linked kinetic orbital angle: ZERO background timers, ZERO idle CPU/GPU!
    val orbitAngleProvider: (() -> Float)? = if (
        settings.animateIcons &&
        settings.showAppIcons &&
        settings.iconStyle == IconStyle.ORBIT_DOTS
    ) {
        remember(listState) {
            { (listState.firstVisibleItemIndex * 34f) + (listState.firstVisibleItemScrollOffset * 0.16f) }
        }
    } else {
        null
    }

    val favoriteSet = remember(settings.favoritePackages) {
        settings.favoritePackages.toHashSet()
    }

    val trimmedQuery = query.trim()
    val isSearching = trimmedQuery.isNotEmpty()

    // Spotlight live calculator, system commands, and fuzzy/acronym-ranked apps
    val mathResult = remember(trimmedQuery) {
        if (isSearching) SpotlightEngine.evaluateExpression(trimmedQuery) else null
    }
    val matchedCommands = remember(trimmedQuery, isFlashlightOn) {
        if (isSearching && mathResult == null) {
            SpotlightEngine.matchCommands(trimmedQuery, isFlashlightOn)
        } else {
            emptyList()
        }
    }
    val rankedSearchApps = remember(trimmedQuery, allApps, settings.appLaunchCounts) {
        if (isSearching) {
            SpotlightEngine.rankApps(allApps, trimmedQuery, settings.appLaunchCounts)
        } else {
            emptyList()
        }
    }

    val entries: List<DrawerEntry> = remember(isSearching, rankedSearchApps, defaultEntries) {
        if (!isSearching) {
            defaultEntries
        } else {
            rankedSearchApps.map { DrawerEntry.App(it) }
        }
    }

    LaunchedEffect(scrubLetter, scrubTick) {
        if (scrubLetter != null) {
            if (query.isNotEmpty()) query = ""
            val target = defaultLetterIndexMap[scrubLetter]
            if (target != null && defaultEntries.isNotEmpty()) {
                val viewportH = listState.layoutInfo.viewportSize.height
                val effectiveViewportH = if (viewportH > 0) viewportH.toFloat() else fallbackViewportPx
                // Negative scrollOffset positions the target letter header ~38% down the list (vertical middle thumb zone)
                val centerOffsetPx = -(effectiveViewportH * 0.38f).toInt()

                val visibleItems = listState.layoutInfo.visibleItemsInfo
                val currentCenterIndex = visibleItems.getOrNull(visibleItems.size / 2)?.index
                    ?: listState.firstVisibleItemIndex
                val delta = target - currentCenterIndex
                if (abs(delta) > 12) {
                    val nearStart = if (delta > 0) {
                        (target - 5).coerceAtLeast(0)
                    } else {
                        (target + 5).coerceAtMost(defaultEntries.lastIndex)
                    }
                    listState.scrollToItem(nearStart, centerOffsetPx)
                }
                listState.animateScrollToItem(target, centerOffsetPx)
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
    val bottomSafeModifier = if (settings.hideNavBar) {
        Modifier.padding(bottom = 10.dp)
    } else {
        Modifier.navigationBarsPadding()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .then(topSafeModifier)
            .then(bottomSafeModifier)
            .padding(top = 12.dp, bottom = 8.dp)
    ) {
        // Spotlight Top Bar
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
                        text = "Cari app, hitung, senter...",
                        fontFamily = activeFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        when {
                            mathResult != null -> {
                                clipboard.setText(AnnotatedString(mathResult.rawCopyValue))
                                copiedMathValue = mathResult.rawCopyValue
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            matchedCommands.isNotEmpty() -> {
                                onRunSpotlightCommand(matchedCommands.first().id)
                            }
                            rankedSearchApps.isNotEmpty() -> {
                                onLaunchApp(rankedSearchApps.first())
                                onClose()
                            }
                            trimmedQuery.length >= 2 -> {
                                onWebSearch(trimmedQuery)
                                onClose()
                            }
                        }
                    }
                ),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )

            // Quick 1-tap Fokus Hub trigger (shows tiny active dot while Focus Timer is running!)
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onOpenFocusHub() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .border(
                            width = 1.8.dp,
                            color = if (isFocusTimerActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.84f)
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isFocusTimerActive) 8.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFocusTimerActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.84f)
                                }
                            )
                    )
                }
            }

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
                .padding(start = 24.dp, end = if (isSearching) 24.dp else 52.dp)
        ) {
            // 1. Live Calculator Card (instant math & % discount inside search bar!)
            if (mathResult != null) {
                item(key = "spotlight_math", contentType = "spotlight_math") {
                    val isCopied = copiedMathValue == mathResult.rawCopyValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                clipboard.setText(AnnotatedString(mathResult.rawCopyValue))
                                copiedMathValue = mathResult.rawCopyValue
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KALKULATOR  •  ${mathResult.expression}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = JakartaFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "= ${mathResult.formattedValue}",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = activeFont,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = if (isCopied) "Disalin!" else "Salin",
                            color = if (isCopied) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            fontFamily = JakartaFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isCopied) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 2. Quick System & Launcher Commands ("senter", "wifi", "bt", "fokus", etc.)
            if (matchedCommands.isNotEmpty()) {
                items(
                    items = matchedCommands,
                    key = { "cmd_${it.id.name}" },
                    contentType = { "spotlight_cmd" }
                ) { cmd ->
                    SpotlightCommandCard(
                        command = cmd,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRunSpotlightCommand(cmd.id)
                            if (cmd.id != SpotlightCommandId.TOGGLE_FLASHLIGHT) {
                                query = ""
                            }
                        }
                    )
                }
            }

            // 3. Installed Apps (full Niagara A-Z list at rest, fuzzy+acronym ranked when typing)
            items(
                items = entries,
                key = { it.key },
                contentType = { if (it is DrawerEntry.Header) "header" else "app" }
            ) { entry ->
                val isHighlightedSection = !isSearching && isScrubbing && scrubLetter == entry.sectionLetter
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
                            isMindfulGuarded = app.packageName in settings.mindfulPackages,
                            hasCustomName = app.packageName in settings.customAppLabels,
                            orbitAngleProvider = orbitAngleProvider,
                            externalEmphasis = sectionEmphasis,
                            onClick = {
                                onLaunchApp(app)
                                onClose()
                            },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onToggleMindful = { onToggleMindful(app.packageName) },
                            onRenameApp = { newName -> onRenameApp(app.packageName, newName) },
                            onHideApp = { onHideApp(app.packageName) },
                            onAppInfo = { onAppInfo(app.packageName) },
                            onUninstall = { onUninstall(app.packageName) },
                            modifier = Modifier.graphicsLayer {
                                translationX = 12f * sectionEmphasis
                                alpha = if (!isSearching && isScrubbing && !isHighlightedSection) 0.55f else 1f
                            }
                        )
                    }
                }
            }

            // 4. Instant Google & Play Store Web Search chips when typing non-math queries
            if (isSearching && mathResult == null && trimmedQuery.length >= 2) {
                item(key = "spotlight_web", contentType = "spotlight_web") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.8.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                                .clickable {
                                    onWebSearch(trimmedQuery)
                                    onClose()
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cari di Google",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.8.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                                .clickable {
                                    onPlayStoreSearch(trimmedQuery)
                                    onClose()
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cari di Play Store",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(if (isSearching) 28.dp else 320.dp))
            }
        }
    }
}

@Composable
private fun SpotlightCommandCard(
    command: SpotlightCommand,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.8.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = command.title,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = JakartaFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = command.subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = JakartaFontFamily,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = command.badge,
            color = if (command.badge == "NYALA") Color(0xFF0A0A0A) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
            fontFamily = JakartaFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (command.badge == "NYALA") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
