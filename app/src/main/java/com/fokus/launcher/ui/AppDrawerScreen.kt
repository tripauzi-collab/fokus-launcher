package com.fokus.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.MontserratFontFamily

@Immutable
sealed interface DrawerEntry {
    val key: String

    @Immutable
    data class Header(val letter: Char) : DrawerEntry {
        override val key: String = "h_$letter"
    }

    @Immutable
    data class App(val info: AppInfo) : DrawerEntry {
        override val key: String = info.id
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

    val favoriteSet = remember(settings.favoritePackages) {
        settings.favoritePackages.toHashSet()
    }

    // Zero computation when query is blank — reuses pre-flattened list directly!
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
            if (target != null) {
                listState.scrollToItem(target)
            }
        }
    }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 12.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = "Cari ${allApps.size} aplikasi...",
                        fontFamily = MontserratFontFamily,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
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
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Pengaturan",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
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
                when (entry) {
                    is DrawerEntry.Header -> {
                        Text(
                            text = entry.letter.toString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = MontserratFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)
                        )
                    }

                    is DrawerEntry.App -> {
                        val app = entry.info
                        AppRow(
                            app = app,
                            isFavorite = app.packageName in favoriteSet,
                            showIcon = settings.showAppIcons,
                            monochromeIcon = settings.monochromeIcons,
                            textScale = settings.textSizePreset.scale,
                            onClick = {
                                onLaunchApp(app)
                                onClose()
                            },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onHideApp = { onHideApp(app.packageName) },
                            onAppInfo = { onAppInfo(app.packageName) },
                            onUninstall = { onUninstall(app.packageName) }
                        )
                    }
                }
            }
            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
