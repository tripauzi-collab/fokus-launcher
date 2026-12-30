package com.fokus.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.lifecycleScope
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.AppRepository
import com.fokus.launcher.data.AppUpdater
import com.fokus.launcher.data.GestureAction
import com.fokus.launcher.data.LauncherPreferences
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.data.UpdateCheckResult
import com.fokus.launcher.data.UpdateInfo
import com.fokus.launcher.service.FokusAccessibilityService
import com.fokus.launcher.ui.AppDrawerScreen
import com.fokus.launcher.ui.HomeScreen
import com.fokus.launcher.ui.NiagaraAlphabetRail
import com.fokus.launcher.ui.SettingsScreen
import com.fokus.launcher.ui.theme.FokusLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class LauncherScreen {
    HOME, DRAWER, SETTINGS
}

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var preferences: LauncherPreferences
    private lateinit var appUpdater: AppUpdater
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    private var allApps by mutableStateOf<List<AppInfo>>(emptyList())
    private var currentScreen by mutableStateOf(LauncherScreen.HOME)
    private var scrubLetter by mutableStateOf<Char?>(null)
    private var scrubTick by mutableIntStateOf(0)
    private var drawerAutoFocusSearch by mutableStateOf(false)
    private var currentWidgetView by mutableStateOf<AppWidgetHostView?>(null)
    private var nowMillis by mutableStateOf(System.currentTimeMillis())

    private var isAccessibilityEnabled by mutableStateOf(false)
    private var showAccessibilityDialog by mutableStateOf(false)

    // In-app updater state
    private var isCheckingUpdate by mutableStateOf(false)
    private var updateStatusMessage by mutableStateOf<String?>(null)
    private var availableUpdate by mutableStateOf<UpdateInfo?>(null)
    private var downloadProgress by mutableStateOf<Float?>(null)

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val info = appWidgetManager.getAppWidgetInfo(widgetId)
            if (info?.configure != null) {
                val configIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                configureWidgetLauncher.launch(configIntent)
            } else {
                bindAndSaveWidget(widgetId)
            }
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetId)
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            bindAndSaveWidget(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetId)
        }
    }

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            nowMillis = System.currentTimeMillis()
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appRepository = AppRepository(applicationContext)
        preferences = LauncherPreferences(applicationContext)
        appUpdater = AppUpdater(applicationContext)
        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        appWidgetHost = AppWidgetHost(applicationContext, APPWIDGET_HOST_ID)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentScreen != LauncherScreen.HOME) {
                    currentScreen = LauncherScreen.HOME
                }
            }
        })

        refreshApps()
        restoreSavedWidget()
        isAccessibilityEnabled = FokusAccessibilityService.isRunning

        setContent {
            val settings by preferences.settings.collectAsState()

            val visibleApps = allApps.filterNot { it.packageName in settings.hiddenPackages }
            val hiddenApps = allApps.filter { it.packageName in settings.hiddenPackages }
            val favoriteApps = settings.favoritePackages.mapNotNull { pkg ->
                visibleApps.firstOrNull { it.packageName == pkg }
            }
            val availableLetters = visibleApps.map { it.firstLetter }.distinct().sorted()

            val nowDate = Date(nowMillis)
            val calendar = Calendar.getInstance().apply { time = nowDate }
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val greetingPrefix = when (hour) {
                in 5..11 -> "GOOD MORNING"
                in 12..16 -> "GOOD AFTERNOON"
                in 17..21 -> "GOOD EVENING"
                else -> "GOOD NIGHT"
            }
            val greetingText = if (settings.userName.isBlank()) {
                greetingPrefix
            } else {
                "$greetingPrefix, ${settings.userName.trim()}"
            }

            val dayName = SimpleDateFormat("EEEE", Locale.ENGLISH).format(nowDate)
            val dayHeadlineText = "IT'S $dayName"

            val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
            val ordinal = dayOrdinal(dayOfMonth)
            val monthYear = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(nowDate)
            val fullDateSubText = "$dayOfMonth$ordinal $monthYear"

            val timePattern = if (settings.use24HourClock) "HH:mm" else "hh:mm a"
            val timeSubText = SimpleDateFormat(timePattern, Locale.ENGLISH).format(nowDate)
            val shortDateText = SimpleDateFormat("EEE, MMM d", Locale.ENGLISH).format(nowDate)

            LaunchedEffect(Unit) {
                nowMillis = System.currentTimeMillis()
            }

            FokusLauncherTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Built-in Template Background Layer
                    if (settings.useBuiltInWallpaper) {
                        when (settings.template) {
                            LauncherTemplate.COASTLINE_NOIR -> {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_dark_coastline),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            LauncherTemplate.DUNE_EDITORIAL -> {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_dark_dunes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            LauncherTemplate.ZEN_MIST -> {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_dark_mist),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            LauncherTemplate.MONO_TERMINAL -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF050706))
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val step = 52f
                                        val dotColor = Color(0xFF4ADE80).copy(alpha = 0.08f)
                                        var x = size.width * 0.52f
                                        while (x < size.width) {
                                            var y = step
                                            while (y < size.height) {
                                                drawCircle(
                                                    color = dotColor,
                                                    radius = 1.6f,
                                                    center = Offset(x, y)
                                                )
                                                y += step
                                            }
                                            x += step
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = settings.wallpaperDimAlpha))
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "launcher_screen"
                        ) { screen ->
                            when (screen) {
                                LauncherScreen.HOME -> HomeScreen(
                                    greetingText = greetingText,
                                    dayNameText = dayName,
                                    dayHeadlineText = dayHeadlineText,
                                    fullDateSubText = fullDateSubText,
                                    timeSubText = timeSubText,
                                    shortDateText = shortDateText,
                                    favoriteApps = favoriteApps,
                                    settings = settings,
                                    widgetView = currentWidgetView,
                                    onLaunchApp = { appRepository.launchApp(it) },
                                    onToggleFavorite = { preferences.toggleFavorite(it) },
                                    onHideApp = { preferences.setHidden(it, true) },
                                    onAppInfo = { appRepository.openAppInfo(it) },
                                    onUninstall = { appRepository.uninstallApp(it) },
                                    onOpenSettings = { currentScreen = LauncherScreen.SETTINGS },
                                    onSwipeUp = { performGesture(settings.swipeUpAction) },
                                    onSwipeDown = { performGesture(settings.swipeDownAction) },
                                    onDoubleTap = { performGesture(settings.doubleTapAction) }
                                )

                                LauncherScreen.DRAWER -> AppDrawerScreen(
                                    allApps = visibleApps,
                                    settings = settings,
                                    scrubLetter = scrubLetter,
                                    scrubTick = scrubTick,
                                    autoFocusSearch = drawerAutoFocusSearch,
                                    onLaunchApp = { appRepository.launchApp(it) },
                                    onToggleFavorite = { preferences.toggleFavorite(it) },
                                    onHideApp = { preferences.setHidden(it, true) },
                                    onAppInfo = { appRepository.openAppInfo(it) },
                                    onUninstall = { appRepository.uninstallApp(it) },
                                    onClose = {
                                        drawerAutoFocusSearch = false
                                        currentScreen = LauncherScreen.HOME
                                    }
                                )

                                LauncherScreen.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    hiddenApps = hiddenApps,
                                    isAccessibilityEnabled = isAccessibilityEnabled,
                                    currentVersion = appUpdater.getCurrentVersionName(),
                                    isCheckingUpdate = isCheckingUpdate,
                                    updateStatusMessage = updateStatusMessage,
                                    availableUpdate = availableUpdate,
                                    downloadProgress = downloadProgress,
                                    onApplyTemplate = { preferences.applyTemplate(it) },
                                    onUserNameChange = { preferences.setUserName(it) },
                                    onUseBuiltInWallpaperChange = { preferences.setUseBuiltInWallpaper(it) },
                                    onMonochromeIconsChange = { preferences.setMonochromeIcons(it) },
                                    onThemeModeChange = { preferences.setThemeMode(it) },
                                    onAccentChange = { preferences.setAccentPreset(it) },
                                    onTextSizeChange = { preferences.setTextSizePreset(it) },
                                    onShowIconsChange = { preferences.setShowAppIcons(it) },
                                    onUse24HourChange = { preferences.setUse24HourClock(it) },
                                    onDimAlphaChange = { preferences.setWallpaperDimAlpha(it) },
                                    onSwipeUpChange = { preferences.setSwipeUpAction(it) },
                                    onSwipeDownChange = { preferences.setSwipeDownAction(it) },
                                    onDoubleTapChange = { preferences.setDoubleTapAction(it) },
                                    onOpenAccessibilitySettings = { openAccessibilitySettings() },
                                    onOpenSelfAppInfo = { appRepository.openAppInfo(packageName) },
                                    onPickWidget = { launchWidgetPicker() },
                                    onRemoveWidget = { removeSavedWidget() },
                                    onUnhideApp = { preferences.setHidden(it, false) },
                                    onCheckUpdate = { checkForAppUpdate() },
                                    onDownloadAndInstallUpdate = { info -> downloadAndInstall(info) },
                                    onOpenDefaultLauncherSettings = {
                                        runCatching {
                                            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                                        }
                                    },
                                    onClose = { currentScreen = LauncherScreen.HOME }
                                )
                            }
                        }

                        // Persistent Niagara-style right-edge Alphabet Scrubber across HOME & DRAWER
                        if (currentScreen != LauncherScreen.SETTINGS) {
                            NiagaraAlphabetRail(
                                letters = availableLetters,
                                onScrubLetter = { letter ->
                                    drawerAutoFocusSearch = false
                                    scrubLetter = letter
                                    scrubTick += 1
                                    if (currentScreen != LauncherScreen.DRAWER) {
                                        currentScreen = LauncherScreen.DRAWER
                                    }
                                },
                                onOpenSettings = { currentScreen = LauncherScreen.SETTINGS },
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }

                        if (showAccessibilityDialog) {
                            AlertDialog(
                                onDismissRequest = { showAccessibilityDialog = false },
                                title = { Text("Aktifkan Kunci Layar") },
                                text = {
                                    Text(
                                        "Untuk mengunci layar dengan ketuk dua kali (Double Tap), aktifkan layanan 'Fokus Launcher' di Pengaturan Aksesibilitas.\n\n" +
                                            "Tips Android 13+: Jika tombol aksesibilitas terkunci (abu-abu), pilih 'Info Aplikasi' dulu → ketuk titik 3 kanan atas → 'Izinkan setelan terbatas'."
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showAccessibilityDialog = false
                                            openAccessibilitySettings()
                                        }
                                    ) {
                                        Text("Buka Aksesibilitas")
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = {
                                            showAccessibilityDialog = false
                                            appRepository.openAppInfo(packageName)
                                        }
                                    ) {
                                        Text("Info Aplikasi")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nowMillis = System.currentTimeMillis()
        isAccessibilityEnabled = FokusAccessibilityService.isRunning
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }

        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        registerReceiver(timeReceiver, timeFilter)

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, pkgFilter)
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
        runCatching { unregisterReceiver(timeReceiver) }
        runCatching { unregisterReceiver(packageReceiver) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        currentScreen = LauncherScreen.HOME
    }

    private fun refreshApps() {
        lifecycleScope.launch {
            allApps = appRepository.loadInstalledApps()
        }
    }

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    private fun checkForAppUpdate() {
        lifecycleScope.launch {
            isCheckingUpdate = true
            updateStatusMessage = null
            availableUpdate = null
            when (val result = appUpdater.checkForUpdate()) {
                is UpdateCheckResult.Available -> {
                    availableUpdate = result.info
                    updateStatusMessage = "Versi baru tersedia: v${result.info.latestVersion}"
                }
                is UpdateCheckResult.UpToDate -> {
                    updateStatusMessage = "Fokus Launcher sudah versi terbaru (v${result.currentVersion})."
                }
                is UpdateCheckResult.Error -> {
                    updateStatusMessage = result.message
                }
            }
            isCheckingUpdate = false
        }
    }

    private fun downloadAndInstall(info: UpdateInfo) {
        lifecycleScope.launch {
            downloadProgress = 0f
            updateStatusMessage = "Mengunduh v${info.latestVersion}..."
            val result = appUpdater.downloadAndInstall(info.downloadUrl) { progress ->
                lifecycleScope.launch {
                    withContext(Dispatchers.Main) {
                        downloadProgress = progress
                    }
                }
            }
            downloadProgress = null
            result.onFailure {
                updateStatusMessage = "Gagal mengunduh update: ${it.localizedMessage ?: "error"}"
            }
        }
    }

    private fun performGesture(action: GestureAction) {
        when (action) {
            GestureAction.LOCK_SCREEN -> {
                val service = FokusAccessibilityService.instance
                if (service != null) {
                    service.performLockScreen()
                } else {
                    isAccessibilityEnabled = false
                    showAccessibilityDialog = true
                }
            }
            GestureAction.OPEN_DRAWER -> {
                scrubLetter = null
                drawerAutoFocusSearch = false
                currentScreen = LauncherScreen.DRAWER
            }
            GestureAction.OPEN_SEARCH -> {
                scrubLetter = null
                drawerAutoFocusSearch = true
                currentScreen = LauncherScreen.DRAWER
            }
            GestureAction.EXPAND_NOTIFICATIONS -> expandNotificationPanel()
            GestureAction.OPEN_SETTINGS -> currentScreen = LauncherScreen.SETTINGS
            GestureAction.NONE -> Unit
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun expandNotificationPanel() {
        val service = FokusAccessibilityService.instance
        if (service != null && service.performExpandNotifications()) {
            return
        }
        runCatching {
            val statusBarService = getSystemService("statusbar")
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(statusBarService)
        }
    }

    private fun launchWidgetPicker() {
        val newWidgetId = appWidgetHost.allocateAppWidgetId()
        val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newWidgetId)
        }
        pickWidgetLauncher.launch(pickIntent)
    }

    private fun bindAndSaveWidget(widgetId: Int) {
        val oldId = preferences.settings.value.pinnedWidgetId
        if (oldId != AppWidgetManager.INVALID_APPWIDGET_ID && oldId != widgetId) {
            appWidgetHost.deleteAppWidgetId(oldId)
        }
        preferences.setPinnedWidgetId(widgetId)
        val info = appWidgetManager.getAppWidgetInfo(widgetId) ?: return
        val hostView = appWidgetHost.createView(applicationContext, widgetId, info)
        hostView.setAppWidget(widgetId, info)
        currentWidgetView = hostView
    }

    private fun restoreSavedWidget() {
        val savedId = preferences.settings.value.pinnedWidgetId
        if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val info = appWidgetManager.getAppWidgetInfo(savedId)
            if (info != null) {
                val hostView = appWidgetHost.createView(applicationContext, savedId, info)
                hostView.setAppWidget(savedId, info)
                currentWidgetView = hostView
            } else {
                preferences.setPinnedWidgetId(AppWidgetManager.INVALID_APPWIDGET_ID)
            }
        }
    }

    private fun removeSavedWidget() {
        val savedId = preferences.settings.value.pinnedWidgetId
        if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(savedId)
            preferences.setPinnedWidgetId(AppWidgetManager.INVALID_APPWIDGET_ID)
        }
        currentWidgetView = null
    }

    private fun dayOrdinal(day: Int): String = when {
        day in 11..13 -> "TH"
        day % 10 == 1 -> "ST"
        day % 10 == 2 -> "ND"
        day % 10 == 3 -> "RD"
        else -> "TH"
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
    }
}
