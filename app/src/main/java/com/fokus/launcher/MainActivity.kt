package com.fokus.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.AppRepository
import com.fokus.launcher.data.AppUpdater
import com.fokus.launcher.data.GestureAction
import com.fokus.launcher.data.GestureSlot
import com.fokus.launcher.data.HyperOsNavHelper
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherPreferences
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.data.SpotlightCommandId
import com.fokus.launcher.data.UpdateCheckResult
import com.fokus.launcher.data.UpdateInfo
import com.fokus.launcher.service.FokusAccessibilityService
import com.fokus.launcher.ui.AmbientDeviceState
import com.fokus.launcher.ui.AppDrawerScreen
import com.fokus.launcher.ui.DynamicSkyBackdrop
import com.fokus.launcher.ui.FavoriteReorderOverlay
import com.fokus.launcher.ui.FocusHubSheet
import com.fokus.launcher.ui.HomeClockData
import com.fokus.launcher.ui.HomeScreen
import com.fokus.launcher.ui.MindfulPauseOverlay
import com.fokus.launcher.ui.NiagaraAlphabetRail
import com.fokus.launcher.ui.QuickGoogleSearchOverlay
import com.fokus.launcher.ui.QuickSearchEngine
import com.fokus.launcher.ui.SettingsScreen
import com.fokus.launcher.ui.buildDrawerEntries
import com.fokus.launcher.ui.isDynamicSkyLight
import com.fokus.launcher.ui.theme.FokusLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class LauncherScreen {
    HOME, DRAWER, SETTINGS
}

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var preferences: LauncherPreferences
    private lateinit var appUpdater: AppUpdater
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var batteryManager: BatteryManager
    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager
    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var allApps by mutableStateOf<List<AppInfo>>(emptyList())
    private var currentScreen by mutableStateOf(LauncherScreen.HOME)
    private var openSettingsOnPomodoro by mutableStateOf(false)
    private var lastPomodoroTemplate by mutableStateOf(LauncherTemplate.POMODORO_PORTRAIT)
    private var showFocusHub by mutableStateOf(false)
    private var showQuickGoogle by mutableStateOf(false)
    private var showReorderFavorites by mutableStateOf(false)
    private var pendingMindfulApp by mutableStateOf<AppInfo?>(null)
    private var scrubLetter by mutableStateOf<Char?>(null)
    private var scrubTick by mutableIntStateOf(0)
    private var isScrubbingRail by mutableStateOf(false)
    private var drawerAutoFocusSearch by mutableStateOf(false)
    private var currentWidgetView by mutableStateOf<AppWidgetHostView?>(null)
    private var nowMillis by mutableStateOf(System.currentTimeMillis())
    private var batteryPercent by mutableIntStateOf(100)
    private var isFlashlightOn by mutableStateOf(false)
    private var ambientState by mutableStateOf(AmbientDeviceState())
    private var cornerFeedbackText by mutableStateOf<String?>(null)
    private var cornerFeedbackJob: Job? = null

    private var isAccessibilityEnabled by mutableStateOf(false)
    private var showAccessibilityDialog by mutableStateOf(false)
    private var hasWriteSecureSettings by mutableStateOf(false)
    private var isGlobalNavBarHidden by mutableStateOf(false)

    // Standby safety guards — zero background CPU/wakeups while paused or screen off
    private var isActivityResumed by mutableStateOf(false)
    private var isTimeReceiverRegistered = false
    private var isAmbientReceiverRegistered = false
    private var isAudioCallbackRegistered = false
    private var isWidgetHostListening = false
    private var packagesDirty = false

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

    private var pendingVoiceEngine: QuickSearchEngine = QuickSearchEngine.GOOGLE

    private val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                preferences.recordGoogleQuery(spoken)
                launchQuickEngineSearch(spoken, pendingVoiceEngine)
            }
        }
    }

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            nowMillis = System.currentTimeMillis()
            readBatteryCapacity()
        }
    }

    // Foreground-only ambient status receiver (registered in onResume, unregistered in onPause -> 0% standby CPU!)
    private val ambientReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val batteryIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) intent else null
            readAmbientSnapshot(batteryIntent)
        }
    }

    // Zero-polling foreground media playback callback (API 26+, zero extra permissions, m-banking safe!)
    private val audioPlaybackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            val hasMediaUsage = configs?.any { cfg ->
                cfg.audioAttributes.usage == AudioAttributes.USAGE_MEDIA
            } == true
            val playing = hasMediaUsage || runCatching { audioManager.isMusicActive }.getOrDefault(false)
            if (ambientState.isMusicActive != playing) {
                ambientState = ambientState.copy(isMusicActive = playing)
            }
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val isReplacing = intent?.getBooleanExtra(Intent.EXTRA_REPLACING, false) ?: false
            if (isReplacing && intent?.action == Intent.ACTION_PACKAGE_REMOVED) return
            if (isActivityResumed) {
                refreshApps()
            } else {
                packagesDirty = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()

        // Allow wallpaper to stretch behind the punch-hole camera cleanly when status bar is hidden
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        appRepository = AppRepository(applicationContext)
        preferences = LauncherPreferences(applicationContext)
        appUpdater = AppUpdater(applicationContext)
        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        appWidgetHost = AppWidgetHost(applicationContext, APPWIDGET_HOST_ID)
        batteryManager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    pendingMindfulApp != null -> {
                        pendingMindfulApp = null
                        preferences.recordMindfulSave(todayIsoString())
                    }
                    showReorderFavorites -> {
                        showReorderFavorites = false
                    }
                    showQuickGoogle -> {
                        showQuickGoogle = false
                    }
                    showFocusHub -> {
                        showFocusHub = false
                    }
                    currentScreen != LauncherScreen.HOME -> {
                        drawerAutoFocusSearch = false
                        openSettingsOnPomodoro = false
                        currentScreen = LauncherScreen.HOME
                    }
                }
            }
        })

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, pkgFilter)

        refreshApps()
        restoreSavedWidget()
        readBatteryCapacity()
        readAmbientSnapshot()
        isAccessibilityEnabled = FokusAccessibilityService.isRunning
        hasWriteSecureSettings = HyperOsNavHelper.hasWriteSecureSettings(this)
        isGlobalNavBarHidden = HyperOsNavHelper.isGlobalNavBarHidden(this)

        setContent {
            val settings by preferences.settings.collectAsState()
            val view = LocalView.current

            // Toggle FLAG_SHOW_WALLPAPER ONLY when setting actually changes
            LaunchedEffect(settings.useBuiltInWallpaper) {
                if (settings.useBuiltInWallpaper) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                    window.setBackgroundDrawableResource(android.R.color.black)
                } else {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                    window.setBackgroundDrawableResource(android.R.color.transparent)
                }
            }

            // Sync system-wide edge gesture overlay configuration when preferences change
            LaunchedEffect(
                settings.edgeNavGesturesEnabled,
                settings.edgeGestureSensitivityDp,
                isAccessibilityEnabled
            ) {
                FokusAccessibilityService.instance?.setEdgeGesturesConfig(
                    enabled = settings.edgeNavGesturesEnabled,
                    edgeWidthDp = settings.edgeGestureSensitivityDp
                )
                syncEdgeSuppression()
            }

            // Prevent edge overlay from colliding with Home swipe-up or Niagara Alphabet Rail
            LaunchedEffect(currentScreen, showFocusHub, showQuickGoogle, showReorderFavorites, isAccessibilityEnabled) {
                syncEdgeSuppression()
            }

            // Apply custom user renames cleanly across Home, Drawer, Niagara Rail & Settings
            val labeledApps = remember(allApps, settings.customAppLabels) {
                if (settings.customAppLabels.isEmpty()) {
                    allApps
                } else {
                    allApps
                        .map { app ->
                            val custom = settings.customAppLabels[app.packageName]
                            if (custom != null && custom != app.label) app.copy(label = custom) else app
                        }
                        .sortedBy { it.label.lowercase(Locale.getDefault()) }
                }
            }
            val visibleApps = remember(labeledApps, settings.hiddenPackages) {
                labeledApps.filterNot { it.packageName in settings.hiddenPackages }
            }
            val hiddenApps = remember(labeledApps, settings.hiddenPackages) {
                labeledApps.filter { it.packageName in settings.hiddenPackages }
            }
            val mindfulApps = remember(labeledApps, settings.mindfulPackages) {
                labeledApps.filter { it.packageName in settings.mindfulPackages }
            }
            val favoriteApps = remember(visibleApps, settings.favoritePackages) {
                val byPkg = visibleApps.associateBy { it.packageName }
                settings.favoritePackages.mapNotNull { byPkg[it] }
            }
            val availableLetters = remember(visibleApps) {
                visibleApps.map { it.firstLetter }.distinct().sorted()
            }
            val (defaultDrawerEntries, defaultLetterIndexMap) = remember(
                visibleApps,
                settings.appLaunchCounts,
                settings.sortFrequentPerLetter
            ) {
                buildDrawerEntries(
                    apps = visibleApps,
                    launchCounts = settings.appLaunchCounts,
                    sortFrequentPerLetter = settings.sortFrequentPerLetter
                )
            }

            val todayIso = remember(nowMillis / 60_000L) { todayIsoString() }
            val savedTodayCount = if (settings.mindfulSavedDate == todayIso) settings.mindfulSavedCount else 0
            val focusSessionsTodayCount = if (settings.focusSessionsDate == todayIso) settings.focusSessionsCount else 0
            val focusTimerRemainingMins = remember(nowMillis / 60_000L, settings.focusTimerEndMillis) {
                val rem = settings.focusTimerEndMillis - nowMillis
                if (rem > 0L) ((rem + 59_999L) / 60_000L).toInt().coerceAtLeast(1) else null
            }

            val clock = remember(nowMillis / 60_000L, settings.userName, settings.use24HourClock) {
                val nowDate = Date(nowMillis)
                val calendar = Calendar.getInstance().apply { time = nowDate }
                val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
                val minuteOfHour = calendar.get(Calendar.MINUTE)
                val greetingPrefix = when (hour24) {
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

                val dayFull = SimpleDateFormat("EEEE", Locale.ENGLISH).format(nowDate)
                val dayShort = SimpleDateFormat("EEE", Locale.ENGLISH).format(nowDate)
                val monthShort = SimpleDateFormat("MMM", Locale.ENGLISH).format(nowDate)
                val monthFull = SimpleDateFormat("MMMM", Locale.ENGLISH).format(nowDate)
                val monthNum = SimpleDateFormat("MM", Locale.ENGLISH).format(nowDate)
                val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
                val ordinal = dayOrdinal(dayOfMonth)
                val monthYear = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(nowDate)
                val timePattern = if (settings.use24HourClock) "HH:mm" else "hh:mm a"
                val hourPattern = if (settings.use24HourClock) "HH" else "hh"

                HomeClockData(
                    greetingText = greetingText,
                    dayHeadlineText = "IT'S $dayFull",
                    fullDateSubText = "$dayOfMonth$ordinal $monthYear",
                    timeSubText = SimpleDateFormat(timePattern, Locale.ENGLISH).format(nowDate),
                    shortDateText = SimpleDateFormat("EEE, MMM d", Locale.ENGLISH).format(nowDate),
                    dayOfMonthText = dayOfMonth.toString(),
                    dayPaddedText = dayOfMonth.toString().padStart(2, '0'),
                    ordinalText = ordinal,
                    weekdayShortText = dayShort,
                    weekdayFullText = dayFull,
                    monthShortText = monthShort,
                    monthFullText = monthFull,
                    monthNumberText = monthNum,
                    hourText = SimpleDateFormat(hourPattern, Locale.ENGLISH).format(nowDate),
                    minuteText = SimpleDateFormat("mm", Locale.ENGLISH).format(nowDate),
                    hour24 = hour24,
                    minuteOfHour = minuteOfHour,
                    dayProgressFraction = ((hour24 * 60 + minuteOfHour) / 1440f).coerceIn(0f, 1f),
                    hourProgressFraction = (minuteOfHour / 60f).coerceIn(0f, 1f)
                )
            }

            // Hide or show top status bar & bottom 3-button nav bar cleanly (deduplicated!)
            val shouldHideStatusBar = settings.hideStatusBar && currentScreen != LauncherScreen.SETTINGS
            val shouldHideNavBar = settings.hideNavBar && currentScreen != LauncherScreen.SETTINGS
            val useDarkStatusBarIcons = currentScreen == LauncherScreen.HOME &&
                settings.useBuiltInWallpaper &&
                (
                    settings.template == LauncherTemplate.NORDIC_FOG ||
                        settings.template == LauncherTemplate.KYOTO_PAPER ||
                        (settings.template == LauncherTemplate.DYNAMIC_SKY && isDynamicSkyLight(clock.hour24, clock.minuteOfHour))
                    )

            LaunchedEffect(shouldHideStatusBar, shouldHideNavBar, useDarkStatusBarIcons) {
                applySystemBarAppearance(
                    hideStatusBar = shouldHideStatusBar,
                    hideNavBar = shouldHideNavBar,
                    darkStatusIcons = useDarkStatusBarIcons,
                    anchorView = view
                )
            }

            val isHomeActive = currentScreen == LauncherScreen.HOME &&
                !showFocusHub &&
                !showQuickGoogle &&
                !showReorderFavorites &&
                pendingMindfulApp == null

            LaunchedEffect(settings.template) {
                if (settings.template.isPomodoro) {
                    lastPomodoroTemplate = settings.template
                }
            }

            // Thermal-safe optional keep-screen-on (OFF by default; ONLY active when user opts in & timer is running)
            val shouldKeepScreenOn = isActivityResumed &&
                isHomeActive &&
                settings.template.isPomodoro &&
                settings.pomodoroKeepScreenOn &&
                focusTimerRemainingMins != null
            LaunchedEffect(shouldKeepScreenOn) {
                if (shouldKeepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val homeAlpha by animateFloatAsState(
                targetValue = if (isHomeActive) 1f else 0.22f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "home_alpha"
            )
            val homeScale by animateFloatAsState(
                targetValue = if (isHomeActive) 1f else 0.95f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                label = "home_scale"
            )

            FokusLauncherTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (settings.useBuiltInWallpaper) {
                        Crossfade(
                            targetState = settings.template,
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            label = "bg_crossfade"
                        ) { tpl ->
                            if (tpl == LauncherTemplate.DYNAMIC_SKY) {
                                DynamicSkyBackdrop(
                                    hour24 = clock.hour24,
                                    minuteOfHour = clock.minuteOfHour,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val resId = when (tpl) {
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
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    val dimModifier = if (settings.wallpaperDimAlpha > 0.005f) {
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = settings.wallpaperDimAlpha))
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(modifier = dimModifier) {
                        HomeScreen(
                            clock = clock,
                            isActivityResumed = isActivityResumed && isHomeActive,
                            batteryPercent = batteryPercent,
                            ambientState = ambientState,
                            cornerFeedbackText = cornerFeedbackText,
                            focusTimerRemainingMins = focusTimerRemainingMins,
                            focusSessionsTodayCount = focusSessionsTodayCount,
                            favoriteApps = favoriteApps,
                            settings = settings,
                            widgetView = currentWidgetView,
                            onLaunchApp = { requestLaunchApp(it) },
                            onToggleFavorite = { preferences.toggleFavorite(it) },
                            onMoveFavoriteByDelta = { pkg, delta -> preferences.moveFavoriteByDelta(pkg, delta) },
                            onOpenReorderFavorites = { showReorderFavorites = true },
                            onToggleMindful = { preferences.toggleMindfulPackage(it) },
                            onRenameApp = { pkg, name -> preferences.setCustomAppLabel(pkg, name) },
                            onHideApp = { preferences.setHidden(it, true) },
                            onAppInfo = { appRepository.openAppInfo(it) },
                            onUninstall = { appRepository.uninstallApp(it) },
                            onOpenSettings = {
                                openSettingsOnPomodoro = false
                                currentScreen = LauncherScreen.SETTINGS
                            },
                            onOpenPomodoroSettings = {
                                openSettingsOnPomodoro = true
                                currentScreen = LauncherScreen.SETTINGS
                            },
                            onJumpToPomodoroTemplate = { preferences.applyTemplate(lastPomodoroTemplate) },
                            onSelectPomodoroPhase = { phase ->
                                preferences.selectPomodoroPhase(phase)
                                nowMillis = System.currentTimeMillis()
                            },
                            onNudgePomodoroMinutes = { delta ->
                                preferences.nudgePomodoroMinutes(delta)
                                nowMillis = System.currentTimeMillis()
                            },
                            onStartFocusTimer = { mins, isBrk ->
                                preferences.startFocusTimer(mins, isBrk)
                                nowMillis = System.currentTimeMillis()
                            },
                            onPauseFocusTimer = {
                                preferences.pauseFocusTimer()
                                nowMillis = System.currentTimeMillis()
                            },
                            onResumeFocusTimer = {
                                preferences.resumeFocusTimer()
                                nowMillis = System.currentTimeMillis()
                            },
                            onResetFocusTimer = {
                                preferences.stopFocusTimer()
                                nowMillis = System.currentTimeMillis()
                            },
                            onFocusSessionCompleted = {
                                preferences.recordFocusSessionCompleted(todayIso)
                                nowMillis = System.currentTimeMillis()
                            },
                            onSwipeTemplate = { delta -> preferences.cycleTemplate(delta) },
                            onMediaPrev = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                            onMediaPlayPause = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                            onMediaNext = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
                            onOpenMusicApp = { openActiveMusicApp() },
                            onOpenDndSettings = { openSystemSettingsAction(Settings.ACTION_SOUND_SETTINGS) },
                            onOpenHotspotSettings = { openHotspotSettings() },
                            onOpenAirplaneSettings = { openSystemSettingsAction(Settings.ACTION_AIRPLANE_MODE_SETTINGS) },
                            onOpenBatterySettings = { openSystemSettingsAction(Intent.ACTION_POWER_USAGE_SUMMARY) },
                            onSwipeUp = { performGestureSlot(GestureSlot.SWIPE_UP) },
                            onSwipeDown = { performGestureSlot(GestureSlot.SWIPE_DOWN) },
                            onDoubleTap = { performGestureSlot(GestureSlot.DOUBLE_TAP) },
                            onBottomLeftCornerAction = {
                                triggerCornerGesture("Pojok Kiri Bawah", GestureSlot.CORNER_BOTTOM_LEFT)
                            },
                            onBottomRightCornerAction = {
                                triggerCornerGesture("Pojok Kanan Bawah", GestureSlot.CORNER_BOTTOM_RIGHT)
                            },
                            onTopLeftCornerAction = {
                                triggerCornerGesture("Pojok Kiri Atas", GestureSlot.CORNER_TOP_LEFT)
                            },
                            onTopRightCornerAction = {
                                triggerCornerGesture("Pojok Kanan Atas", GestureSlot.CORNER_TOP_RIGHT)
                            },
                            onBottomSwipeLeft = { performGestureSlot(GestureSlot.BOTTOM_SWIPE_LEFT) },
                            onBottomSwipeRight = { performGestureSlot(GestureSlot.BOTTOM_SWIPE_RIGHT) },
                            modifier = Modifier.graphicsLayer {
                                alpha = homeAlpha
                                scaleX = homeScale
                                scaleY = homeScale
                            }
                        )

                        AnimatedVisibility(
                            visible = currentScreen == LauncherScreen.DRAWER,
                            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInVertically(
                                    spring(
                                        dampingRatio = 0.86f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { it / 18 },
                            exit = fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it / 20 }
                        ) {
                            AppDrawerScreen(
                                allApps = visibleApps,
                                defaultEntries = defaultDrawerEntries,
                                defaultLetterIndexMap = defaultLetterIndexMap,
                                settings = settings,
                                isFlashlightOn = isFlashlightOn,
                                isFocusTimerActive = focusTimerRemainingMins != null,
                                scrubLetter = scrubLetter,
                                scrubTick = scrubTick,
                                isScrubbing = isScrubbingRail,
                                autoFocusSearch = drawerAutoFocusSearch,
                                onLaunchApp = { requestLaunchApp(it) },
                                onToggleFavorite = { preferences.toggleFavorite(it) },
                                onToggleMindful = { preferences.toggleMindfulPackage(it) },
                                onRenameApp = { pkg, name -> preferences.setCustomAppLabel(pkg, name) },
                                onHideApp = { preferences.setHidden(it, true) },
                                onAppInfo = { appRepository.openAppInfo(it) },
                                onUninstall = { appRepository.uninstallApp(it) },
                                onRunSpotlightCommand = { handleSpotlightCommand(it) },
                                onWebSearch = { openWebSearch(it) },
                                onPlayStoreSearch = { openPlayStoreSearch(it) },
                                onOpenFocusHub = {
                                    drawerAutoFocusSearch = false
                                    currentScreen = LauncherScreen.HOME
                                    preferences.applyTemplate(lastPomodoroTemplate)
                                },
                                onOpenSettings = {
                                    drawerAutoFocusSearch = false
                                    openSettingsOnPomodoro = false
                                    currentScreen = LauncherScreen.SETTINGS
                                },
                                onClose = {
                                    drawerAutoFocusSearch = false
                                    currentScreen = LauncherScreen.HOME
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = currentScreen == LauncherScreen.SETTINGS,
                            enter = fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                                slideInVertically(
                                    spring(
                                        dampingRatio = 0.88f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { it / 16 },
                            exit = fadeOut(tween(140, easing = FastOutSlowInEasing))
                        ) {
                            SettingsScreen(
                                settings = settings,
                                clockHour24 = clock.hour24,
                                clockMinute = clock.minuteOfHour,
                                initialOpenPomodoro = openSettingsOnPomodoro,
                                favoriteAppsCount = favoriteApps.size,
                                focusSessionsTodayCount = focusSessionsTodayCount,
                                hiddenApps = hiddenApps,
                                mindfulApps = mindfulApps,
                                savedTodayCount = savedTodayCount,
                                sampleApps = visibleApps,
                                allInstalledApps = labeledApps,
                                isAccessibilityEnabled = isAccessibilityEnabled,
                                hasWriteSecureSettings = hasWriteSecureSettings,
                                isGlobalNavBarHidden = isGlobalNavBarHidden,
                                isPlayDistribution = BuildConfig.IS_PLAY_DISTRIBUTION,
                                currentVersion = appUpdater.getCurrentVersionName(),
                                isCheckingUpdate = isCheckingUpdate,
                                updateStatusMessage = updateStatusMessage,
                                availableUpdate = availableUpdate,
                                downloadProgress = downloadProgress,
                                onApplyTemplate = { preferences.applyTemplate(it) },
                                onHomeFavoritesStyleChange = { preferences.setHomeFavoritesStyle(it) },
                                onSwipeSwitchTemplateChange = { preferences.setSwipeSwitchTemplate(it) },
                                onPomodoroFocusMinutesChange = { preferences.setPomodoroFocusMinutes(it) },
                                onPomodoroShortBreakMinutesChange = { preferences.setPomodoroShortBreakMinutes(it) },
                                onPomodoroLongBreakMinutesChange = { preferences.setPomodoroLongBreakMinutes(it) },
                                onPomodoroDailyGoalChange = { preferences.setPomodoroDailyGoal(it) },
                                onPomodoroAutoStartBreakChange = { preferences.setPomodoroAutoStartBreak(it) },
                                onPomodoroKeepScreenOnChange = { preferences.setPomodoroKeepScreenOn(it) },
                                onPomodoroVibrateChange = { preferences.setPomodoroVibrateOnFinish(it) },
                                onPomodoroFocusLabelChange = { preferences.setPomodoroFocusLabel(it) },
                                onResetPomodoroSessionsToday = { preferences.resetFocusSessionsToday() },
                                onOpenPomodoroTemplate = { tpl ->
                                    openSettingsOnPomodoro = false
                                    currentScreen = LauncherScreen.HOME
                                    preferences.applyTemplate(tpl)
                                },
                                onIconStyleChange = { preferences.setIconStyle(it) },
                                onAnimateIconsChange = { preferences.setAnimateIcons(it) },
                                onFontPresetChange = { preferences.setFontPreset(it) },
                                onFontWeightChange = { preferences.setFontWeightPreset(it) },
                                onMenuFontSizeChange = { preferences.setMenuFontSizeSp(it) },
                                onIconSizeChange = { preferences.setIconSizeDp(it) },
                                onHeroScaleChange = { preferences.setHeroScale(it) },
                                onClockScaleChange = { preferences.setClockScale(it) },
                                onDateScaleChange = { preferences.setDateScale(it) },
                                onResetTypographyScales = { preferences.resetTypographyScales() },
                                onHideStatusBarChange = { preferences.setHideStatusBar(it) },
                                onHideNavBarChange = { preferences.setHideNavBar(it) },
                                onEdgeNavGesturesChange = { preferences.setEdgeNavGesturesEnabled(it) },
                                onEdgeSensitivityChange = { preferences.setEdgeGestureSensitivityDp(it) },
                                onHideGlobalNavBarChange = { hide ->
                                    preferences.setHideGlobalNavBar(hide)
                                    if (HyperOsNavHelper.setGlobalNavBarHidden(this@MainActivity, hide)) {
                                        isGlobalNavBarHidden = hide
                                    }
                                },
                                onUserNameChange = { preferences.setUserName(it) },
                                onLocationTagChange = { preferences.setLocationTag(it) },
                                onUseBuiltInWallpaperChange = { preferences.setUseBuiltInWallpaper(it) },
                                onThemeModeChange = { preferences.setThemeMode(it) },
                                onAccentChange = { preferences.setAccentPreset(it) },
                                onShowIconsChange = { preferences.setShowAppIcons(it) },
                                onUse24HourChange = { preferences.setUse24HourClock(it) },
                                onDimAlphaChange = { preferences.setWallpaperDimAlpha(it) },
                                onGestureSlotChange = { slot, action, pkg ->
                                    preferences.setGestureSlot(slot, action, pkg)
                                },
                                onCornerShortcutsEnabledChange = { preferences.setCornerShortcutsEnabled(it) },
                                onMusicCapsuleChange = { preferences.setMusicCapsuleEnabled(it) },
                                onChargingCapsuleChange = { preferences.setChargingCapsuleEnabled(it) },
                                onSilentStatusWhisperChange = { preferences.setSilentStatusWhisperEnabled(it) },
                                onSortFrequentChange = { preferences.setSortFrequentPerLetter(it) },
                                onResetLaunchCounts = { preferences.resetAppLaunchCounts() },
                                onOpenReorderFavorites = { showReorderFavorites = true },
                                onOpenAccessibilitySettings = { openAccessibilitySettings() },
                                onOpenSelfAppInfo = { appRepository.openAppInfo(packageName) },
                                onPickWidget = { launchWidgetPicker() },
                                onRemoveWidget = { removeSavedWidget() },
                                onUnhideApp = { preferences.setHidden(it, false) },
                                onToggleMindfulApp = { preferences.toggleMindfulPackage(it) },
                                onMindfulSecondsChange = { preferences.setMindfulPauseSeconds(it) },
                                onOpenFocusHub = {
                                    openSettingsOnPomodoro = false
                                    currentScreen = LauncherScreen.HOME
                                    preferences.applyTemplate(LauncherTemplate.POMODORO_PORTRAIT)
                                },
                                onCheckUpdate = { checkForAppUpdate() },
                                onDownloadAndInstallUpdate = { info -> downloadAndInstall(info) },
                                onOpenPlayStoreUpdate = { openPlayStoreListing() },
                                onOpenDefaultLauncherSettings = {
                                    runCatching {
                                        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                                    }
                                },
                                onClose = {
                                    openSettingsOnPomodoro = false
                                    currentScreen = LauncherScreen.HOME
                                }
                            )
                        }

                        if (currentScreen != LauncherScreen.SETTINGS &&
                            !showFocusHub &&
                            !showQuickGoogle &&
                            !showReorderFavorites &&
                            pendingMindfulApp == null
                        ) {
                            // Right-hand Niagara Alphabet Rail (visible in Drawer, invisible on Home)
                            NiagaraAlphabetRail(
                                letters = availableLetters,
                                fontPreset = settings.fontPreset,
                                showLetters = currentScreen == LauncherScreen.DRAWER,
                                isLeftSide = false,
                                hideStatusBar = settings.hideStatusBar,
                                hideNavBar = settings.hideNavBar,
                                onScrubLetter = { letter ->
                                    drawerAutoFocusSearch = false
                                    scrubLetter = letter
                                    scrubTick += 1
                                    if (currentScreen != LauncherScreen.DRAWER) {
                                        currentScreen = LauncherScreen.DRAWER
                                    }
                                },
                                onScrubActiveChange = { active ->
                                    isScrubbingRail = active
                                },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )

                            // Left-hand Niagara Alphabet Rail (invisible until scrubbed — super comfy for left hand!)
                            NiagaraAlphabetRail(
                                letters = availableLetters,
                                fontPreset = settings.fontPreset,
                                showLetters = false,
                                isLeftSide = true,
                                hideStatusBar = settings.hideStatusBar,
                                hideNavBar = settings.hideNavBar,
                                onScrubLetter = { letter ->
                                    drawerAutoFocusSearch = false
                                    scrubLetter = letter
                                    scrubTick += 1
                                    if (currentScreen != LauncherScreen.DRAWER) {
                                        currentScreen = LauncherScreen.DRAWER
                                    }
                                },
                                onScrubActiveChange = { active ->
                                    isScrubbingRail = active
                                },
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }

                        // Fokus Hub Modal (Timer Pomodoro + Daily Checklist + Quick Controls)
                        AnimatedVisibility(
                            visible = showFocusHub,
                            enter = fadeIn(tween(180)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 14 },
                            exit = fadeOut(tween(150)) + slideOutVertically(tween(160)) { it / 16 }
                        ) {
                            FocusHubSheet(
                                settings = settings,
                                isActivityResumed = isActivityResumed,
                                savedTodayCount = savedTodayCount,
                                isFlashlightOn = isFlashlightOn,
                                onAddTask = { preferences.addFocusTask(it) },
                                onToggleTask = { preferences.toggleFocusTask(it) },
                                onDeleteTask = { preferences.deleteFocusTask(it) },
                                onClearCompletedTasks = { preferences.clearCompletedFocusTasks() },
                                onStartTimer = {
                                    preferences.startFocusTimer(it)
                                    nowMillis = System.currentTimeMillis()
                                },
                                onStopTimer = {
                                    preferences.stopFocusTimer()
                                    nowMillis = System.currentTimeMillis()
                                },
                                onRunCommand = { handleSpotlightCommand(it) },
                                onClose = { showFocusHub = false }
                            )
                        }

                        // Instant Gesture Quick Google Search Bar (auto-focused keyboard + multi-engine + math + voice + Lens!)
                        AnimatedVisibility(
                            visible = showQuickGoogle,
                            enter = fadeIn(tween(150, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(190, easing = FastOutSlowInEasing)) { -it / 16 },
                            exit = fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(140, easing = FastOutSlowInEasing)) { -it / 18 }
                        ) {
                            QuickGoogleSearchOverlay(
                                recentQueries = settings.recentGoogleQueries,
                                hideStatusBar = settings.hideStatusBar,
                                onSearch = { q, engine ->
                                    preferences.recordGoogleQuery(q)
                                    showQuickGoogle = false
                                    launchQuickEngineSearch(q, engine)
                                },
                                onOpenVoiceSearch = { engine ->
                                    showQuickGoogle = false
                                    openGoogleVoiceSearch(engine)
                                },
                                onOpenLensScanner = {
                                    showQuickGoogle = false
                                    openGoogleLensScanner()
                                },
                                onClearHistory = { preferences.clearGoogleQueries() },
                                onDismiss = { showQuickGoogle = false }
                            )
                        }

                        // Interactive Favorite Apps Reorder Panel (thumb drag-and-drop + 1-tap Up/Down arrows)
                        AnimatedVisibility(
                            visible = showReorderFavorites,
                            enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 16 },
                            exit = fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { it / 18 }
                        ) {
                            FavoriteReorderOverlay(
                                favoriteApps = favoriteApps,
                                settings = settings,
                                onMoveFavorite = { from, to -> preferences.moveFavorite(from, to) },
                                onRemoveFavorite = { preferences.toggleFavorite(it) },
                                onDismiss = { showReorderFavorites = false }
                            )
                        }

                        // Mindful Breathing Pause Overlay ("Jeda Sadar") before launching guarded apps
                        val activeMindful = pendingMindfulApp
                        AnimatedVisibility(
                            visible = activeMindful != null,
                            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(160, easing = FastOutSlowInEasing))
                        ) {
                            if (activeMindful != null) {
                                MindfulPauseOverlay(
                                    app = activeMindful,
                                    pauseSeconds = settings.mindfulPauseSeconds,
                                    savedTodayCount = savedTodayCount,
                                    onCancelStayFocused = {
                                        pendingMindfulApp = null
                                        preferences.recordMindfulSave(todayIso)
                                    },
                                    onProceedOpen = {
                                        val target = activeMindful
                                        pendingMindfulApp = null
                                        preferences.recordAppLaunch(target.packageName)
                                        appRepository.launchApp(target)
                                    }
                                )
                            }
                        }

                        if (showAccessibilityDialog) {
                            AlertDialog(
                                onDismissRequest = { showAccessibilityDialog = false },
                                title = { Text("Aktifkan Aksesibilitas Fokus") },
                                text = {
                                    Text(
                                        "Untuk mengaktifkan Kunci Layar (Double Tap) dan Navigasi Gesture Tepi di seluruh HP, aktifkan layanan 'Fokus Launcher' di Pengaturan Aksesibilitas.\n\n" +
                                            "Tips Poco / HyperOS & Android 13+: jika opsi aksesibilitas abu-abu ('Controlled by Restricted Setting'), buka 'Info Aplikasi' → scroll paling bawah → nyalakan 'Allow restricted settings', lalu kembali ke Aksesibilitas."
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

    private var lastAppliedHideStatusBar: Boolean? = null
    private var lastAppliedHideNavBar: Boolean? = null
    private var lastAppliedDarkIcons: Boolean? = null

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val s = preferences.settings.value
            val shouldHideStatus = s.hideStatusBar && currentScreen != LauncherScreen.SETTINGS
            val shouldHideNav = s.hideNavBar && currentScreen != LauncherScreen.SETTINGS
            val cal = Calendar.getInstance()
            val darkIcons = currentScreen == LauncherScreen.HOME &&
                s.useBuiltInWallpaper &&
                (
                    s.template == LauncherTemplate.NORDIC_FOG ||
                        s.template == LauncherTemplate.KYOTO_PAPER ||
                        (
                            s.template == LauncherTemplate.DYNAMIC_SKY &&
                                isDynamicSkyLight(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                            )
                    )
            val rootInsets = ViewCompat.getRootWindowInsets(window.decorView)
            val statusBarVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.statusBars()) ?: true
            val navBarVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.navigationBars()) ?: true
            if ((shouldHideStatus && statusBarVisible) || (shouldHideNav && navBarVisible)) {
                applySystemBarAppearance(
                    hideStatusBar = shouldHideStatus,
                    hideNavBar = shouldHideNav,
                    darkStatusIcons = darkIcons,
                    anchorView = window.decorView,
                    force = true
                )
            }
        }
    }

    private fun applySystemBarAppearance(
        hideStatusBar: Boolean,
        hideNavBar: Boolean,
        darkStatusIcons: Boolean,
        anchorView: android.view.View,
        force: Boolean = false
    ) {
        if (!force &&
            lastAppliedHideStatusBar == hideStatusBar &&
            lastAppliedHideNavBar == hideNavBar &&
            lastAppliedDarkIcons == darkStatusIcons
        ) {
            return
        }
        lastAppliedHideStatusBar = hideStatusBar
        lastAppliedHideNavBar = hideNavBar
        lastAppliedDarkIcons = darkStatusIcons

        val controller = WindowCompat.getInsetsController(window, anchorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = darkStatusIcons
        controller.isAppearanceLightNavigationBars = false

        if (hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }

        if (hideNavBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    private fun syncEdgeSuppression() {
        val service = FokusAccessibilityService.instance ?: return
        if (!isActivityResumed || showQuickGoogle || showFocusHub || showReorderFavorites) {
            // Outside Fokus Launcher or while modal overlay is open: all 3 edges 100% active!
            service.setLauncherEdgeSuppression(
                suppressLeft = false,
                suppressRight = false,
                suppressBottom = false
            )
            return
        }
        when (currentScreen) {
            LauncherScreen.HOME -> {
                // Keep Left & Right dual Niagara Alphabet Rails and Home Swipe-Up conflict-free
                service.setLauncherEdgeSuppression(
                    suppressLeft = true,
                    suppressRight = true,
                    suppressBottom = true
                )
            }
            LauncherScreen.DRAWER -> {
                // Keep Left & Right dual Niagara Alphabet Rails active; bottom swipe-up returns Home
                service.setLauncherEdgeSuppression(
                    suppressLeft = true,
                    suppressRight = true,
                    suppressBottom = false
                )
            }
            LauncherScreen.SETTINGS -> {
                service.setLauncherEdgeSuppression(
                    suppressLeft = false,
                    suppressRight = false,
                    suppressBottom = false
                )
            }
        }
    }

    private fun openPlayStoreListing() {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        runCatching { startActivity(marketIntent) }.onFailure {
            runCatching {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        nowMillis = System.currentTimeMillis()
        readBatteryCapacity()
        readAmbientSnapshot()
        isAccessibilityEnabled = FokusAccessibilityService.isRunning
        hasWriteSecureSettings = HyperOsNavHelper.hasWriteSecureSettings(this)
        isGlobalNavBarHidden = HyperOsNavHelper.isGlobalNavBarHidden(this)

        val s = preferences.settings.value
        FokusAccessibilityService.instance?.setEdgeGesturesConfig(
            enabled = s.edgeNavGesturesEnabled,
            edgeWidthDp = s.edgeGestureSensitivityDp
        )
        syncEdgeSuppression()

        // Silently keep HyperOS global 3-button bar hidden if user opted in & granted permission
        if (s.hideGlobalNavBar &&
            hasWriteSecureSettings &&
            isAccessibilityEnabled &&
            s.edgeNavGesturesEnabled &&
            !isGlobalNavBarHidden
        ) {
            if (HyperOsNavHelper.setGlobalNavBarHidden(this, true)) {
                isGlobalNavBarHidden = true
            }
        }

        if (packagesDirty) {
            packagesDirty = false
            refreshApps()
        }

        if (!isTimeReceiverRegistered) {
            val timeFilter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            registerReceiver(timeReceiver, timeFilter)
            isTimeReceiverRegistered = true
        }

        if (!isAmbientReceiverRegistered) {
            val ambientFilter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(ambientReceiver, ambientFilter, Context.RECEIVER_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    registerReceiver(ambientReceiver, ambientFilter)
                }
                isAmbientReceiverRegistered = true
            }
        }

        if (!isAudioCallbackRegistered) {
            runCatching {
                audioManager.registerAudioPlaybackCallback(audioPlaybackCallback, mainHandler)
                isAudioCallbackRegistered = true
            }
        }

        if (preferences.settings.value.pinnedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            !isWidgetHostListening
        ) {
            runCatching {
                appWidgetHost.startListening()
                isWidgetHostListening = true
            }
        }
    }

    override fun onPause() {
        super.onPause()
        isActivityResumed = false
        isScrubbingRail = false
        // Re-enable all 3 system edge strips the instant user switches to another app!
        FokusAccessibilityService.instance?.setLauncherEdgeSuppression(
            suppressLeft = false,
            suppressRight = false,
            suppressBottom = false
        )

        if (isTimeReceiverRegistered) {
            runCatching { unregisterReceiver(timeReceiver) }
            isTimeReceiverRegistered = false
        }
        if (isAmbientReceiverRegistered) {
            runCatching { unregisterReceiver(ambientReceiver) }
            isAmbientReceiverRegistered = false
        }
        if (isAudioCallbackRegistered) {
            runCatching { audioManager.unregisterAudioPlaybackCallback(audioPlaybackCallback) }
            isAudioCallbackRegistered = false
        }
        if (isWidgetHostListening) {
            runCatching { appWidgetHost.stopListening() }
            isWidgetHostListening = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cornerFeedbackJob?.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(packageReceiver) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        drawerAutoFocusSearch = false
        openSettingsOnPomodoro = false
        showFocusHub = false
        showQuickGoogle = false
        showReorderFavorites = false
        pendingMindfulApp = null
        currentScreen = LauncherScreen.HOME
    }

    private fun readBatteryCapacity() {
        val cap = runCatching {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrDefault(-1)
        if (cap in 0..100 && cap != batteryPercent) {
            batteryPercent = cap
        }
    }

    private fun readAmbientSnapshot(batteryIntent: Intent? = null) {
        val bIntent = batteryIntent ?: runCatching {
            registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) {
            ((level * 100) / scale).coerceIn(0, 100)
        } else {
            batteryPercent
        }
        if (pct in 0..100 && pct != batteryPercent) {
            batteryPercent = pct
        }

        val status = bIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = bIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL || (isCharging && pct >= 100)

        val speedLabel = if (!isCharging) {
            ""
        } else if (isFull) {
            "Penuh"
        } else {
            val voltageMv = bIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
            val rawCurrent = abs(
                runCatching {
                    batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                }.getOrDefault(0)
            )
            // Handle both µA (standard AOSP) and mA (some Qualcomm/Xiaomi kernels) cleanly
            val amps = if (rawCurrent > 20_000) rawCurrent / 1_000_000f else rawCurrent / 1_000f
            val watts = if (voltageMv > 0) (voltageMv / 1_000f) * amps else 0f
            when {
                plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                plugged == BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                watts >= 30f -> "Turbo Charge"
                watts >= 14f -> "Fast Charge"
                else -> "Mengisi"
            }
        }

        val minutesRemaining = if (isCharging && !isFull && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val remMs = runCatching { batteryManager.computeChargeTimeRemaining() }.getOrDefault(-1L)
            if (remMs > 0L) ((remMs + 59_999L) / 60_000L).toInt().coerceIn(1, 600) else null
        } else {
            null
        }

        val isDnd = runCatching {
            notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val isSilent = runCatching {
            audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT
        }.getOrDefault(false)

        val isAirplane = runCatching {
            Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val isHotspot = runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val method = wm.javaClass.getDeclaredMethod("isWifiApEnabled")
            method.isAccessible = true
            method.invoke(wm) as? Boolean ?: false
        }.getOrDefault(false)

        val isMusic = runCatching { audioManager.isMusicActive }.getOrDefault(false)

        val nextState = AmbientDeviceState(
            isMusicActive = isMusic,
            isCharging = isCharging,
            isBatteryFull = isFull,
            batteryPercent = pct,
            chargeSpeedLabel = speedLabel,
            chargeMinutesRemaining = minutesRemaining,
            isDndActive = isDnd,
            isSilentRinger = isSilent,
            isHotspotOn = isHotspot,
            isAirplaneMode = isAirplane
        )
        if (nextState != ambientState) {
            ambientState = nextState
        }
    }

    private fun resolveBackFlashCameraId(): String? = runCatching {
        val cm = cameraManager ?: return null
        cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            hasFlash && isBack
        } ?: cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private fun toggleFlashlight() {
        val cm = cameraManager ?: runCatching {
            getSystemService(Context.CAMERA_SERVICE) as CameraManager
        }.getOrNull()?.also { cameraManager = it } ?: return
        val id = torchCameraId ?: resolveBackFlashCameraId()?.also { torchCameraId = it } ?: return
        val next = !isFlashlightOn
        runCatching {
            cm.setTorchMode(id, next)
            isFlashlightOn = next
        }
    }

    private fun openCameraApp() {
        val launched = runCatching {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            true
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                val fallback = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(fallback)
            }
        }
    }

    private fun sendMediaKey(keyCode: Int) {
        runCatching {
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
        // Promptly refresh music state once media player processes play/pause
        mainHandler.postDelayed({
            if (isActivityResumed) {
                val playing = runCatching { audioManager.isMusicActive }.getOrDefault(false)
                if (ambientState.isMusicActive != playing) {
                    ambientState = ambientState.copy(isMusicActive = playing)
                }
            }
        }, 220L)
    }

    private fun openActiveMusicApp() {
        val musicPackages = listOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.apple.android.music",
            "com.soundcloud.android",
            "com.miui.player"
        )
        for (pkg in musicPackages) {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                val ok = runCatching {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launch)
                    true
                }.getOrDefault(false)
                if (ok) return
            }
        }
        runCatching {
            val generic = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(generic)
        }
    }

    private fun openHotspotSettings() {
        val tetherIntent = Intent().apply {
            component = ComponentName("com.android.settings", "com.android.settings.TetherSettings")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            startActivity(tetherIntent)
            true
        }.getOrDefault(false)
        if (!opened) {
            openSystemSettingsAction(Settings.ACTION_WIRELESS_SETTINGS)
        }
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

    private fun performGestureSlot(slot: GestureSlot) {
        val s = preferences.settings.value
        performGesture(s.actionFor(slot), s.appPackageFor(slot))
    }

    private fun triggerCornerGesture(cornerName: String, slot: GestureSlot) {
        val s = preferences.settings.value
        val action = s.actionFor(slot)
        if (action == GestureAction.NONE) return
        val targetPkg = s.appPackageFor(slot)
        performGesture(action, targetPkg)

        val summary = when (action) {
            GestureAction.LAUNCH_APP -> {
                val appLabel = resolveAppLabel(targetPkg)
                "$cornerName · ${appLabel ?: "Pilih Aplikasi"}"
            }
            GestureAction.TOGGLE_FLASHLIGHT -> "$cornerName · Senter ${if (isFlashlightOn) "Nyala" else "Mati"}"
            GestureAction.OPEN_GOOGLE_LENS -> "$cornerName · Google Lens (QRIS)"
            else -> "$cornerName · ${action.label}"
        }
        cornerFeedbackJob?.cancel()
        cornerFeedbackText = summary
        cornerFeedbackJob = lifecycleScope.launch {
            delay(1150L)
            cornerFeedbackText = null
        }
    }

    private fun resolveAppLabel(packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        val custom = preferences.settings.value.customAppLabels[packageName]
        if (!custom.isNullOrBlank()) return custom
        return allApps.firstOrNull { it.packageName == packageName }?.label
    }

    private fun launchAppByPackage(packageName: String?) {
        if (packageName.isNullOrBlank()) {
            openSettingsOnPomodoro = false
            currentScreen = LauncherScreen.SETTINGS
            return
        }
        val matched = allApps.firstOrNull { it.packageName == packageName }
        if (matched != null) {
            requestLaunchApp(matched)
            return
        }
        runCatching {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                preferences.recordAppLaunch(packageName)
                startActivity(launch)
            }
        }
    }

    private fun performGesture(action: GestureAction, targetPackage: String? = null) {
        when (action) {
            GestureAction.LAUNCH_APP -> launchAppByPackage(targetPackage)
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
            GestureAction.QUICK_GOOGLE_SEARCH -> {
                showQuickGoogle = true
            }
            GestureAction.OPEN_GOOGLE_LENS -> openGoogleLensScanner()
            GestureAction.OPEN_VOICE_SEARCH -> openGoogleVoiceSearch(QuickSearchEngine.GOOGLE)
            GestureAction.OPEN_FOCUS_HUB -> {
                currentScreen = LauncherScreen.HOME
                preferences.applyTemplate(LauncherTemplate.POMODORO_PORTRAIT)
            }
            GestureAction.OPEN_POMODORO_LANDSCAPE -> {
                currentScreen = LauncherScreen.HOME
                preferences.applyTemplate(LauncherTemplate.POMODORO_LANDSCAPE)
            }
            GestureAction.SWITCH_NEXT_TEMPLATE -> preferences.cycleTemplate(1)
            GestureAction.EXPAND_NOTIFICATIONS -> expandNotificationPanel()
            GestureAction.TOGGLE_FLASHLIGHT -> toggleFlashlight()
            GestureAction.OPEN_CAMERA -> openCameraApp()
            GestureAction.MEDIA_PLAY_PAUSE -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            GestureAction.MEDIA_NEXT -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            GestureAction.OPEN_WIFI_SETTINGS -> openSystemSettingsAction(Settings.ACTION_WIFI_SETTINGS)
            GestureAction.OPEN_BLUETOOTH_SETTINGS -> openSystemSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS)
            GestureAction.OPEN_HOTSPOT_SETTINGS -> openHotspotSettings()
            GestureAction.OPEN_DND_SETTINGS -> openSystemSettingsAction(Settings.ACTION_SOUND_SETTINGS)
            GestureAction.OPEN_SETTINGS -> {
                openSettingsOnPomodoro = false
                currentScreen = LauncherScreen.SETTINGS
            }
            GestureAction.NONE -> Unit
        }
    }

    private fun requestLaunchApp(app: AppInfo) {
        if (app.packageName in preferences.settings.value.mindfulPackages) {
            pendingMindfulApp = app
        } else {
            preferences.recordAppLaunch(app.packageName)
            appRepository.launchApp(app)
        }
    }

    private fun handleSpotlightCommand(commandId: SpotlightCommandId) {
        when (commandId) {
            SpotlightCommandId.TOGGLE_FLASHLIGHT -> toggleFlashlight()
            SpotlightCommandId.OPEN_CAMERA -> {
                currentScreen = LauncherScreen.HOME
                openCameraApp()
            }
            SpotlightCommandId.OPEN_FOCUS_HUB -> {
                drawerAutoFocusSearch = false
                currentScreen = LauncherScreen.HOME
                preferences.applyTemplate(lastPomodoroTemplate)
            }
            SpotlightCommandId.OPEN_WIFI -> openSystemSettingsAction(Settings.ACTION_WIFI_SETTINGS)
            SpotlightCommandId.OPEN_BLUETOOTH -> openSystemSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS)
            SpotlightCommandId.OPEN_BATTERY -> openSystemSettingsAction(Intent.ACTION_POWER_USAGE_SUMMARY)
            SpotlightCommandId.OPEN_SOUND -> openSystemSettingsAction(Settings.ACTION_SOUND_SETTINGS)
            SpotlightCommandId.OPEN_DISPLAY -> openSystemSettingsAction(Settings.ACTION_DISPLAY_SETTINGS)
            SpotlightCommandId.OPEN_LAUNCHER_SETTINGS -> {
                drawerAutoFocusSearch = false
                openSettingsOnPomodoro = false
                showFocusHub = false
                currentScreen = LauncherScreen.SETTINGS
            }
        }
    }

    private fun openSystemSettingsAction(action: String) {
        runCatching {
            startActivity(
                Intent(action).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    private fun openWebSearch(query: String) {
        val encoded = Uri.encode(query)
        openExternalUri("https://www.google.com/search?q=$encoded")
    }

    private fun launchQuickEngineSearch(query: String, engine: QuickSearchEngine) {
        val encoded = Uri.encode(query)
        when (engine) {
            QuickSearchEngine.GOOGLE -> openWebSearch(query)
            QuickSearchEngine.YOUTUBE -> openExternalUri("https://www.youtube.com/results?search_query=$encoded")
            QuickSearchEngine.MAPS -> {
                val opened = runCatching {
                    val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(geo)
                    true
                }.getOrDefault(false)
                if (!opened) {
                    openExternalUri("https://www.google.com/maps/search/?api=1&query=$encoded")
                }
            }
            QuickSearchEngine.SHOPEE -> openExternalUri("https://shopee.co.id/search?keyword=$encoded")
            QuickSearchEngine.PLAY_STORE -> openPlayStoreSearch(query)
        }
    }

    private fun openExternalUri(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    private fun openGoogleVoiceSearch(engine: QuickSearchEngine = QuickSearchEngine.GOOGLE) {
        pendingVoiceEngine = engine
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ucapkan pencarian (${engine.label})...")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        if (speechIntent.resolveActivity(packageManager) != null) {
            val launched = runCatching {
                voiceSearchLauncher.launch(speechIntent)
                true
            }.getOrDefault(false)
            if (launched) return
        }

        val candidates = listOf(
            Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Intent.ACTION_VOICE_COMMAND).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        for (intent in candidates) {
            if (intent.resolveActivity(packageManager) != null) {
                val ok = runCatching {
                    startActivity(intent)
                    true
                }.getOrDefault(false)
                if (ok) return
            }
        }
        openExternalUri("https://www.google.com")
    }

    private fun openGoogleLensScanner() {
        val candidates = listOfNotNull(
            // 1. Standalone Google Lens app (if installed)
            packageManager.getLaunchIntentForPackage("com.google.ar.lens")?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // 2. Built-in Google Lens deep link inside Google App (works natively on Poco / HyperOS)
            Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens")).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // 3. Google App exported Lens action
            Intent("com.google.android.apps.search.lens.LENS_EXPORTED").apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // 4. Google App direct exported Lens activity
            Intent().apply {
                component = ComponentName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.apps.search.lens.LensExportedActivity"
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // 5. Google Lens web handoff inside Google App
            Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // 6. Xiaomi / Poco HyperOS built-in QR & document scanner fallback
            packageManager.getLaunchIntentForPackage("com.xiaomi.scanner")?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )

        for (intent in candidates) {
            if (intent.resolveActivity(packageManager) != null) {
                val launched = runCatching {
                    startActivity(intent)
                    true
                }.getOrDefault(false)
                if (launched) return
            }
        }
        // Final graceful fallback: system Camera (which also scans QR / QRIS natively on Poco F6)
        openCameraApp()
    }

    private fun openPlayStoreSearch(query: String) {
        val encoded = Uri.encode(query)
        val launched = runCatching {
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(market)
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(web)
            }
        }
    }

    private fun todayIsoString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis()))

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
        if (isActivityResumed && !isWidgetHostListening) {
            runCatching {
                appWidgetHost.startListening()
                isWidgetHostListening = true
            }
        }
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
        if (isWidgetHostListening) {
            runCatching { appWidgetHost.stopListening() }
            isWidgetHostListening = false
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
