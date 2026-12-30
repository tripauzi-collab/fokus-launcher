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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.ui.theme.MontserratFontFamily

@Composable
fun AppDrawerScreen(
    allApps: List<AppInfo>,
    settings: LauncherSettings,
    scrubLetter: Char?,
    scrubTick: Int,
    autoFocusSearch: Boolean,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val isTerminal = settings.template == LauncherTemplate.MONO_TERMINAL

    val filteredApps = remember(allApps, query) {
        if (query.isBlank()) allApps
        else allApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }

    val grouped = remember(filteredApps) {
        filteredApps.groupBy { it.firstLetter }.toSortedMap()
    }

    val letterIndexMap = remember(grouped) {
        val map = mutableMapOf<Char, Int>()
        var idx = 0
        grouped.forEach { (letter, apps) ->
            map[letter] = idx
            idx += 1 + apps.size
        }
        map
    }

    // Live zero-lag scroll whenever the user drags on the right-edge NiagaraAlphabetRail
    LaunchedEffect(scrubLetter, scrubTick) {
        if (scrubLetter != null) {
            if (query.isNotEmpty()) query = ""
            val target = letterIndexMap[scrubLetter]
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
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.90f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 12.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 48.dp),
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
                        text = if (isTerminal) "search ${allApps.size} apps..." else "Cari ${allApps.size} aplikasi...",
                        fontFamily = if (isTerminal) FontFamily.Monospace else MontserratFontFamily,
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
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Vertical Niagara-style App List (leave space on right edge for persistent NiagaraAlphabetRail)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 24.dp, end = 52.dp)
        ) {
            grouped.forEach { (letter, apps) ->
                item(key = "header_$letter") {
                    Text(
                        text = if (isTerminal) "// $letter" else letter.toString(),
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = if (isTerminal) FontFamily.Monospace else MontserratFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)
                    )
                }
                items(apps, key = { "${it.packageName}/${it.activityName}" }) { app ->
                    AppRow(
                        app = app,
                        isFavorite = app.packageName in settings.favoritePackages,
                        showIcon = settings.showAppIcons,
                        monochromeIcon = settings.monochromeIcons,
                        textScale = settings.textSizePreset.scale,
                        terminalStyle = isTerminal,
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
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
