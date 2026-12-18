package com.puls.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.app.LocaleManager
import android.os.Bundle
import java.time.YearMonth
import java.time.Month
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.rememberUpdatedState
import android.view.MotionEvent
import android.widget.NumberPicker
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalTextStyle
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.puls.app.R
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import android.hardware.Sensor
import android.hardware.SensorManager
import com.puls.app.ble.ConnState
import com.puls.app.ble.FoundDevice
import com.puls.app.ble.HrScanner
import com.puls.app.ble.ScanFailed
import com.puls.app.data.HealthSync
import com.puls.app.service.AlarmZone
import com.puls.app.service.HrService
import com.puls.app.service.HrVoice
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.puls.app.service.VoiceLang
import android.speech.tts.TextToSpeech
import com.puls.app.data.HistoryTransfer
import com.puls.app.data.Move
import com.puls.app.data.MoveStore
import android.widget.Toast
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.puls.app.data.HrDb
import com.puls.app.service.HrZones
import com.puls.app.service.LiveHr
import com.puls.app.service.LiveState
import com.puls.app.service.Prefs
import com.puls.app.service.Profile
import com.puls.app.service.SleepSampling
import com.puls.app.data.ProfileLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import android.os.SystemClock
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val AUTO_START_SCAN_MS = 15_000L
private const val STATE_SETTINGS_PAGE = "settings_page"
private const val LANGUAGE_EN = "Language"
private const val ALARM_MIN = 40
private const val ALARM_MAX = 200
private val SLIDER_THUMB_INSET = 1.dp
private const val UNSET = "--"
private const val NIGHT_STEP_MIN = 30

/** Non-null - settings cards are shown as a separate page with a back button. */
private val LocalSettingsBack = compositionLocalOf<(() -> Unit)?> { null }

/** Settings items in tile order: where data comes from -> how to react -> where to show -> where to save. */
private enum class SettingsPage(@StringRes val title: Int, @DrawableRes val icon: Int, val color: Color) {
    SENSOR(R.string.sensor_title, R.drawable.ic_set_bluetooth, Color(0xFF3F8FE8)),
    ABOUT(R.string.about_title, R.drawable.ic_set_person, Color(0xFF26A69A)),
    SPEED(R.string.steps_speed_title, R.drawable.ic_set_directions_run, Color(0xFF3BA55C)),
    MODES(R.string.tile_modes_title, R.drawable.ic_set_monitor_heart, Color(0xFFE5484D)),
    NIGHT(R.string.tile_night_title, R.drawable.ic_set_bedtime, Color(0xFF8E6BE0)),
    VOICE(R.string.tile_voice_title, R.drawable.ic_set_headphones, Color(0xFFE8912D)),
    NOTIFICATION(R.string.tile_notif_title, R.drawable.ic_set_notifications, Color(0xFFD4A20F)),
    THEME(R.string.theme_title, R.drawable.ic_set_palette, Color(0xFF00A5B8)),
    HEALTH(R.string.tile_hc_title, R.drawable.ic_set_favorite, Color(0xFFE0457B)),
    HISTORY(R.string.transfer_title, R.drawable.ic_set_history, Color(0xFF7D8FA3)),
    LANGUAGE(R.string.lang_title, R.drawable.ic_set_language, Color(0xFF5C6BC0)),
}
private val ZONE_BADGE_COLUMN = 48.dp
/**
 * App languages: tag and native name. The native name is not translated - one's own language
 * must be easy to find whatever language the app opened in.
 */
private val APP_LANGUAGES = listOf(
    "en" to "English", "ru" to "Русский", "de" to "Deutsch", "fr" to "Français",
    "es" to "Español", "it" to "Italiano", "ja" to "日本語", "ko" to "한국어", "zh-CN" to "简体中文",
)
/** Colors of zones 1-5 on the familiar sports watch scale: from calm to maximum. */
private val ZONE_COLORS = listOf(
    Color(0xFF8E9AA6), Color(0xFF3F8FE8), Color(0xFF3BA55C), Color(0xFFE8912D), Color(0xFFE5484D),
)
/** How many ms a device stays in the picker list after the last advertising packet. */
private const val FOUND_STALE_MS = 20_000L
private const val SLEEP_LOW_MIN = 30
private const val SLEEP_LOW_MAX = 59
private const val RESCAN_PAUSE_MS = 10_000L
private const val HEIGHT_MIN = 120
private const val HEIGHT_MAX = 220
private const val SEARCH_MIN_MIN = 1
private const val SEARCH_MAX_MIN = 10
/** How long after an install the clipboard may hold a move link from the other phone's page. */
private const val CLIP_WINDOW_MS = 30 * 60_000L
/** Settings of this install only, never moved to another phone (the "puls" ones move). */
private const val LOCAL_PREFS = "local"
private const val CLIP_CHECKED = "clip_checked"

class MainActivity : ComponentActivity() {
    private val permissions = buildList {
        add(Manifest.permission.BLUETOOTH_SCAN)
        add(Manifest.permission.BLUETOOTH_CONNECT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()

    private lateinit var prefs: Prefs
    private var granted by mutableStateOf(false)
    private var batteryUnrestricted by mutableStateOf(false)
    private var promotedAllowed by mutableStateOf(true)
    private var hcGranted by mutableStateOf(false)
    private var hcEnabled by mutableStateOf(false)
    private var hcSyncedUntil by mutableStateOf(0L)
    private var hcBusy by mutableStateOf(false)
    private var hcResult by mutableStateOf<String?>(null)
    private var autoSearching by mutableStateOf(false)
    private var released by mutableStateOf(false)
    /** Age from the date of birth; shared by the date card and the range card. */
    private var age by mutableStateOf<Int?>(null)
    private var profile by mutableStateOf(Profile.REST)
    private var autoProfile by mutableStateOf(false)
    /** Copy of prefs.stepsEnabled for the screen: it decides whether "Auto" is available. */
    private var stepsEnabled by mutableStateOf(false)
    private var themeMode by mutableStateOf(Prefs.THEME_SYSTEM)
    private var colorsMode by mutableStateOf(Prefs.COLORS_APP)
    /** App language chosen manually (tag); "" - follow the system. */
    private var appLanguage by mutableStateOf("")
    /** Open settings item; null - tiles. */
    private var settingsPage by mutableStateOf<SettingsPage?>(null)
    /** Moving to another phone: shown instead of the tabs. */
    var move by mutableStateOf<MoveScreen?>(null)
    /** Range of the active profile for the live chart; colored even with the alarm off. */
    private var corridor by mutableStateOf<IntRange?>(null)
    /** Finger on the date wheel: page scrolling is disabled, otherwise it steals the gesture from the wheel. */
    private var wheelTouched by mutableStateOf(false)
    private var autoJob: Job? = null

    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasPermissions()
        autoStartIfNearby()
    }

    private var stepsGranted by mutableStateOf(false)
    private var locationGranted by mutableStateOf(false)

    private val stepsLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        stepsGranted = ok
        prefs.stepsEnabled = ok
        stepsEnabled = ok
        HrService.refresh(this)
    }

    private val locationLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        locationGranted = has(Manifest.permission.ACCESS_FINE_LOCATION)
        prefs.gpsInTraining = locationGranted
        HrService.refresh(this)
    }

    private fun has(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    /** After a move: access the moved settings need; what is refused is switched off, as on manual setup. */
    private val movePermLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        stepsGranted = has(Manifest.permission.ACTIVITY_RECOGNITION)
        locationGranted = has(Manifest.permission.ACCESS_FINE_LOCATION)
        if (prefs.stepsEnabled && !stepsGranted) prefs.stepsEnabled = false
        if (prefs.gpsInTraining && !locationGranted) prefs.gpsInTraining = false
        stepsEnabled = prefs.stepsEnabled
        HrService.refresh(this)
        askHealthAfterMove()
    }

    private val hcLauncher = registerForActivityResult(PermissionController.createRequestPermissionResultContract()) { got ->
        if (HealthSync.PERMISSION in got) {
            prefs.hcEnabled = true
            refreshHealth()
            syncHealthNow()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        settingsPage?.let { outState.putString(STATE_SETTINGS_PAGE, it.name) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        age = prefs.age
        profile = prefs.profile
        autoProfile = prefs.autoProfile
        stepsEnabled = prefs.stepsEnabled
        corridorChanged()
        // Auto selection changes the profile in the service; the screen learns about it from LiveHr.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Profile changes only: on every sample the old value from the service
                // would roll back a profile just picked manually.
                LiveHr.state.map { it.profile }.distinctUntilChanged().collect { p ->
                    if (p != null && p != profile) {
                        profile = p
                        corridor = prefs.range(p)
                    }
                }
            }
        }
        // Auto selection can be turned on from the notification while the screen is open.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LiveHr.state.filter { it.profile != null }.map { it.autoProfile }.distinctUntilChanged().collect {
                    autoProfile = prefs.autoProfile
                }
            }
        }
        themeMode = prefs.theme
        colorsMode = prefs.colors
        appLanguage = currentAppLanguage()
        // A language change recreates the screen: stay on the same settings page.
        settingsPage = savedInstanceState?.getString(STATE_SETTINGS_PAGE)?.let { n -> SettingsPage.entries.firstOrNull { it.name == n } }
        granted = hasPermissions()
        if (!granted) permLauncher.launch(permissions)
        if (savedInstanceState == null) openMoveLink(intent)
        setContent {
            val dark = when (themeMode) {
                Prefs.THEME_LIGHT -> false
                Prefs.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            // Status bar icons follow the app theme, not the system one: otherwise the light theme
            // in a dark system gets white icons on white.
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            AppTheme(dark, systemColors = colorsMode == Prefs.COLORS_SYSTEM) { Surface(Modifier.fillMaxSize()) { Root() } }
        }
    }

    override fun onResume() {
        super.onResume()
        batteryUnrestricted = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        released = prefs.released
        stepsGranted = has(Manifest.permission.ACTIVITY_RECOGNITION)
        profile = prefs.profile
        autoProfile = prefs.autoProfile
        corridor = prefs.range(profile)
        locationGranted = has(Manifest.permission.ACCESS_FINE_LOCATION)
        promotedAllowed = Build.VERSION.SDK_INT < 36 ||
            getSystemService(NotificationManager::class.java).canPostPromotedNotifications()
        refreshHealth()
        autoStartIfNearby()
    }

    override fun onPause() {
        autoJob?.cancel()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openMoveLink(intent)
    }

    /** pulsar://move?u=<link>: the page the camera opened on the other phone's QR code. */
    private fun openMoveLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "pulsar" || data.host != "move") return
        val url = data.getQueryParameter("u") ?: return
        // Not twice from the same intent (the activity recreated by a language change).
        intent.data = null
        move = MoveScreen.Receive(url)
    }

    /**
     * Installed from the other phone's page (or from GitHub), the app starts without the link;
     * the page put it into the clipboard. Looked at once per install or update, and only soon
     * after it: Android tells the user every time an app reads the clipboard.
     */
    private fun moveLinkFromClipboard() {
        if (move != null) return
        val installed = runCatching { packageManager.getPackageInfo(packageName, 0).lastUpdateTime }.getOrNull() ?: return
        if (System.currentTimeMillis() - installed > CLIP_WINDOW_MS) return
        val local = getSharedPreferences(LOCAL_PREFS, MODE_PRIVATE)
        if (local.getLong(CLIP_CHECKED, 0) == installed) return
        local.edit().putLong(CLIP_CHECKED, installed).apply()
        val cm = getSystemService(ClipboardManager::class.java) ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        val text = clip.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim() ?: return
        if (Move.parseLink(text) == null) return
        // The key of the move has done its job there.
        runCatching { cm.clearPrimaryClip() }
        move = MoveScreen.Receive(text)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // The clipboard is readable only with the input focus, not yet in onResume.
        if (hasFocus) moveLinkFromClipboard()
    }

    /** The receiving side from inside the app: scan the other phone's code with the Google scanner. */
    fun scanMove() {
        GmsBarcodeScanning.getClient(
            this,
            GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
        ).startScan()
            .addOnSuccessListener { b ->
                val url = b.rawValue ?: return@addOnSuccessListener
                if (Move.parseLink(url) == null) Toast.makeText(this, R.string.move_err_not_ours, Toast.LENGTH_LONG).show()
                else move = MoveScreen.Receive(url)
            }
            .addOnFailureListener { e -> Toast.makeText(this, getString(R.string.move_scan_failed, e.message ?: ""), Toast.LENGTH_LONG).show() }
    }

    fun closeMove() {
        move = null
    }

    /**
     * Settings from another phone may need access this phone has not given: steps, location,
     * Health Connect. Asked at once, so the new phone does not wait for the user to find out.
     */
    fun askPermissionsAfterMove() {
        val need = buildList {
            if (prefs.stepsEnabled && !has(Manifest.permission.ACTIVITY_RECOGNITION)) add(Manifest.permission.ACTIVITY_RECOGNITION)
            if (prefs.gpsInTraining && !has(Manifest.permission.ACCESS_FINE_LOCATION)) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
        if (need.isEmpty()) askHealthAfterMove() else movePermLauncher.launch(need.toTypedArray())
    }

    private fun askHealthAfterMove() {
        if (!prefs.hcEnabled || !HealthSync.isAvailable(this)) return
        lifecycleScope.launch {
            if (!runCatching { HealthSync.hasPermission(this@MainActivity) }.getOrDefault(false)) {
                hcLauncher.launch(setOf(HealthSync.PERMISSION))
            }
        }
    }

    /**
     * After a move every screen state read from the settings is stale (mode, ranges, theme,
     * sensor): recreate. A new language recreates the activity by itself.
     */
    fun finishMove(language: String?) {
        move = null
        settingsPage = null
        if (language == null || !MoveStore.setLanguage(this, language)) recreate()
    }

    /** Collection is stopped but the sensor is nearby - start it ourselves, without the "Start" button. */
    private fun autoStartIfNearby() {
        val address = prefs.deviceAddress ?: return
        if (prefs.released) return
        if (!granted || LiveHr.state.value.conn != ConnState.IDLE || autoJob?.isActive == true) return
        val scanner = HrScanner(this)
        if (!scanner.isBluetoothOn) return
        autoJob = lifecycleScope.launch {
            autoSearching = true
            try {
                if (scanner.isAdvertising(address, AUTO_START_SCAN_MS) && LiveHr.state.value.conn == ConnState.IDLE) {
                    HrService.start(this@MainActivity)
                }
            } finally {
                autoSearching = false
            }
        }
    }

    private fun refreshHealth() {
        lifecycleScope.launch {
            hcGranted = runCatching { HealthSync.hasPermission(this@MainActivity) }.getOrDefault(false)
            hcSyncedUntil = prefs.hcSyncedUntil
            hcEnabled = prefs.hcEnabled
        }
    }

    /** Sending on a button press: show what is going on and how it ended, otherwise the press looks wasted. */
    private fun syncHealthNow() {
        if (hcBusy) return
        hcBusy = true
        hcResult = null
        lifecycleScope.launch {
            hcResult = runCatching { HealthSync.sync(this@MainActivity) }.fold(
                { n -> if (n > 0) getString(R.string.hc_sent_n, n) else getString(R.string.hc_sent_none) },
                { e -> getString(R.string.history_failed, e.message ?: e.javaClass.simpleName) },
            )
            hcSyncedUntil = prefs.hcSyncedUntil
            hcBusy = false
        }
    }

    private fun hasPermissions() = permissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryUnrestricted() {
        startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
    }

    @SuppressLint("InlinedApi")
    private fun openPromotionSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Root() {
        var picking by remember { mutableStateOf(prefs.deviceAddress == null) }
        val pager = rememberPagerState { 3 }
        val scope = rememberCoroutineScope()

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            // Before the permission and sensor screens: a fresh install opened from the other
            // phone's page has neither yet.
            move?.let { m ->
                Column(Modifier.padding(16.dp)) { MoveHost(this@MainActivity, m) }
                return@Column
            }
            if (!granted) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.perm_needed))
                    Button(onClick = { permLauncher.launch(permissions) }) { Text(stringResource(R.string.perm_grant)) }
                }
                return@Column
            }
            if (picking) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DevicePicker(
                        onPick = { d ->
                            prefs.deviceAddress = d.address
                            prefs.deviceName = d.name
                            picking = false
                            autoJob?.cancel()
                            HrService.start(this@MainActivity)
                        },
                        onCancel = if (prefs.deviceAddress != null) ({ picking = false }) else null,
                    )
                }
                return@Column
            }
            PrimaryTabRow(selectedTabIndex = pager.currentPage) {
                listOf(R.string.tab_now, R.string.tab_history, R.string.tab_settings).forEachIndexed { i, title ->
                    Tab(
                        selected = pager.currentPage == i,
                        onClick = { scope.launch { pager.animateScrollToPage(i) } },
                        // With a large system font the label shrinks instead of breaking into two lines.
                        text = { OneLineText(stringResource(title)) },
                    )
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    when (page) {
                        0 -> NowTab()
                        1 -> HistoryScreen()
                        else -> SettingsTab(onChangeDevice = {
                            autoJob?.cancel()
                            HrService.stop(this@MainActivity)
                            picking = true
                        })
                    }
                }
            }
        }
    }

    @Composable
    private fun NowTab() {
        val live by LiveHr.state.collectAsStateWithLifecycle()
        val recent by LiveHr.recent.collectAsStateWithLifecycle()
        var now by remember { mutableStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1_000)
            }
        }

        // The chart of the last minutes stretches to the bottom of the screen so the screen is not empty.
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!batteryUnrestricted) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.battery_hint))
                        Button(onClick = ::requestBatteryUnrestricted) { Text(stringResource(R.string.battery_unrestrict)) }
                    }
                }
            }
            if (live.alarm != AlarmZone.NORMAL) AlarmBanner(live)
            LivePanel(live)
            MainProfileChips()
            if (!stepsAvailable()) {
                Text(
                    if (hasStepSensor()) stringResource(R.string.profile_auto_no_steps, stringResource(R.string.steps_speed_title))
                    else stringResource(R.string.profile_auto_no_sensor),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.last_5_min),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HrChart(
                points = recent.map { (t, b) -> ChartPoint(t, b, b.toDouble(), b) },
                from = now - LiveHr.RECENT_WINDOW_MS, to = now, gapMs = 5_000,
                height = null,
                modifier = Modifier.weight(1f),
                spans = listOf(ChartSpan(now - LiveHr.RECENT_WINDOW_MS, now + 1, corridor)),
            )
            if (released && live.conn == ConnState.IDLE) {
                Text(
                    stringResource(R.string.released_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (autoSearching && live.conn == ConnState.IDLE) {
                Text(
                    stringResource(R.string.auto_search_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    private fun LivePanel(s: LiveState) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Text(
                s.bpm?.takeIf { s.conn == ConnState.CONNECTED }?.toString() ?: "--",
                fontSize = 110.sp,
                fontWeight = FontWeight.Bold,
                color = when (s.alarm) {
                    AlarmZone.HIGH -> ZoneColors.High
                    AlarmZone.LOW -> ZoneColors.Low
                    AlarmZone.NORMAL -> MaterialTheme.colorScheme.primary
                },
            )
            Text(stringResource(R.string.bpm_unit), style = MaterialTheme.typography.titleMedium)
            s.speedKmh?.let { Text(stringResource(R.string.speed_now, it), style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.height(8.dp))
            Text(statusText(this@MainActivity, s))
            Text(
                deviceLine(this@MainActivity, s.deviceName ?: prefs.deviceName, s.battery),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Collection can be stopped in the notification or in the sensor settings: on the main screen
            // the button is easy to hit by accident, and a gap in the history would remain. Start is needed only when collection is stopped.
            if (s.conn == ConnState.IDLE) {
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = ::startCollecting) { Text(stringResource(R.string.btn_start)) }
            }
        }
    }

    private fun startCollecting() {
        autoJob?.cancel()
        released = false
        HrService.start(this)
    }

    @Composable
    private fun AlarmBanner(s: LiveState) {
        val high = s.alarm == AlarmZone.HIGH
        val b = s.bounds ?: prefs.range(profile)
        val text = if (high) stringResource(R.string.alarm_above, b.last) else stringResource(R.string.alarm_below, b.first)
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                // Above the range - red, below - yellow, as on the chart and the widget.
                containerColor = if (high) ZoneColors.High else ZoneColors.Low,
                contentColor = if (high) Color.White else Color.Black,
            ),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(text, style = MaterialTheme.typography.titleMedium)
                    if (s.alarmMuted) Text(stringResource(R.string.alarm_muted_hint), style = MaterialTheme.typography.bodySmall)
                }
                if (!s.alarmMuted && s.alarmVibrates) {
                    Button(
                        onClick = { HrService.mute(this@MainActivity) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (high) Color.White else Color.Black,
                            contentColor = if (high) ZoneColors.High else ZoneColors.Low,
                        ),
                    ) { Text(stringResource(R.string.action_mute)) }
                }
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    /**
     * Profile buttons; the label size is picked by FitRow so all three fit in a row.
     * auto - the profile was chosen automatically: the selected chip label is in the profile color.
     * A color, not an icon: an icon widens the chip, and the row drops to a smaller font.
     */
    private fun ProfileChips(selected: Profile, auto: Boolean = false, onSelect: (Profile) -> Unit) {
        FitRow { style ->
            Profile.entries.forEach { p ->
                FilterChip(
                    selected = selected == p,
                    onClick = { onSelect(p) },
                    label = {
                        Text(
                            stringResource(p.label), maxLines = 1, style = style,
                            color = if (auto && selected == p) {
                                profileTextColor(p, dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f)
                            } else {
                                Color.Unspecified
                            },
                        )
                    },
                )
            }
        }
    }

    /**
     * Main screen: chips show the active profile, the switch below them - auto selection.
     * "Auto" is a separate switch, not a fourth chip: four chips with a large
     * font do not fit in a row, and besides it is a mode, not a profile.
     */
    @Composable
    private fun MainProfileChips() {
        val available = stepsAvailable()
        val auto = autoProfile && available
        ProfileChips(profile, auto = auto, onSelect = ::activate)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(if (auto) R.string.profile_auto_on else R.string.profile_auto_off),
                Modifier.weight(1f),
                color = if (available) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Switch(checked = auto, enabled = available, onCheckedChange = { if (it) enableAuto() else disableAuto() })
        }
    }

    /** Auto selection needs a pedometer: without steps a walk cannot be told from rest. */
    private fun stepsAvailable(): Boolean = stepsEnabled && stepsGranted && hasStepSensor()

    /** Without a pedometer in the phone there is nothing to turn on - and the hint is different then. */
    private fun hasStepSensor(): Boolean =
        getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    private fun enableAuto() {
        if (autoProfile) return
        prefs.autoProfile = true
        autoProfile = true
        HrService.refresh(this)
    }

    /** Auto selection turned off: the profile it chose last stays. */
    private fun disableAuto() {
        activate(profile)
    }

    /**
     * A profile is activated only from the main screen; in settings a profile is only edited.
     * A manual choice turns auto selection off: took control - so do it yourself.
     */
    private fun activate(p: Profile) {
        prefs.autoProfile = false
        autoProfile = false
        prefs.profile = p
        profile = p
        corridorChanged()
    }

    /** The range or the profile changed: update the screen, the notification and the log for the history. */
    private fun corridorChanged(log: Boolean = true) {
        corridor = prefs.range(prefs.profile)
        HrService.refresh(this)
        if (log) lifecycleScope.launch(Dispatchers.IO) { runCatching { ProfileLog.record(this@MainActivity) } }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ModeSettings() {
        // Which profile is being edited; the active one opens first, but choosing here does not activate it.
        var p by remember { mutableStateOf(profile) }
        var enabled by remember(p) { mutableStateOf(prefs.alarmEnabled(p)) }
        var lo by remember(p, age) { mutableStateOf(prefs.range(p).first) }
        var hi by remember(p, age) { mutableStateOf(prefs.range(p).last) }
        var auto by remember { mutableStateOf(prefs.walkAuto) }
        var vibrate by remember(p) { mutableStateOf(prefs.vibrate(p)) }
        val a = age
        val locked = p == Profile.WALK && auto && a != null
        // The slider and buttons are easy to hit while scrolling, so the range is edited only after "Edit".
        var editing by remember(p) { mutableStateOf(false) }
        var isDefault by remember(p, age) { mutableStateOf(prefs.isDefaultRange(p)) }
        fun save(newLo: Int, newHi: Int, log: Boolean) {
            lo = newLo.coerceIn(ALARM_MIN, newHi - 1)
            hi = newHi.coerceIn(lo + 1, ALARM_MAX)
            prefs.setRange(p, lo, hi)
            isDefault = prefs.isDefaultRange(p)
            corridorChanged(log)
        }
        SettingsCard(
            stringResource(R.string.tile_modes_title),
            help = stringResource(R.string.profile_hint) + "\n\n" + stringResource(R.string.alarm_title) + "\n" +
                stringResource(R.string.alarm_desc) + "\n\n" + stringResource(R.string.profile_auto_hint),
            helpExtra = { ZonesTable(age) },
        ) {
            ProfileChips(p) { p = it }
            if (p != profile) {
                Text(
                    stringResource(R.string.profile_active_note, stringResource(profile.label)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (enabled) R.string.alarm_on else R.string.alarm_off), Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    prefs.setAlarmEnabled(p, it)
                    corridorChanged()
                })
            }
            Text(stringResource(R.string.corridor, lo, hi), style = MaterialTheme.typography.titleMedium)
            RangeSlider(
                value = lo.toFloat()..hi.toFloat(),
                onValueChange = { r -> save(r.start.roundToInt(), r.endInclusive.roundToInt(), log = false) },
                // The slider changes the value many times a second; the log is written when the finger is released.
                onValueChangeFinished = { corridorChanged() },
                valueRange = ALARM_MIN.toFloat()..ALARM_MAX.toFloat(),
                // The range is needed for history coloring too, so it is editable even with the alarm off.
                enabled = editing && !locked,
            )
            ReferenceScale(p, a)
            if (editing && !locked) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.from), Modifier.width(28.dp))
                    StepButtons(true, { save(lo - 1, hi, log = true) }, { save(lo + 1, hi, log = true) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.to), Modifier.width(28.dp))
                    StepButtons(true, { save(lo, hi - 1, log = true) }, { save(lo, hi + 1, log = true) })
                }
            }
            FitRow { style ->
                OutlinedButton(onClick = { editing = !editing }) {
                    Text(stringResource(if (editing) R.string.birth_done else R.string.birth_edit), maxLines = 1, style = style)
                }
                OutlinedButton(enabled = !isDefault, onClick = {
                    prefs.resetRange(p)
                    auto = prefs.walkAuto
                    lo = prefs.range(p).first
                    hi = prefs.range(p).last
                    isDefault = prefs.isDefaultRange(p)
                    editing = false
                    corridorChanged()
                }) { Text(stringResource(R.string.corridor_default), maxLines = 1, style = style) }
            }
            // The age-based calculation switch is part of the range too, so only in edit mode.
            if (p == Profile.WALK && (editing || a == null)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.walk_auto), Modifier.weight(1f))
                    Switch(checked = auto && a != null, enabled = a != null, onCheckedChange = {
                        auto = it
                        prefs.walkAuto = it
                        // Auto turned off - manual editing starts from the calculated range.
                        if (!it && a != null) HrZones.walkZone(a).let { w -> prefs.setRange(p, w.first, w.last) }
                        lo = prefs.range(p).first
                        hi = prefs.range(p).last
                        isDefault = prefs.isDefaultRange(p)
                        corridorChanged()
                    })
                }
                if (a == null) {
                    Text(
                        stringResource(R.string.walk_auto_need_birth, stringResource(R.string.about_title)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (p == Profile.TRAINING) {
                var gps by remember { mutableStateOf(prefs.gpsInTraining) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.gps_training), Modifier.weight(1f))
                    Switch(checked = gps && locationGranted, onCheckedChange = {
                        gps = it
                        if (it && !locationGranted) {
                            locationLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        } else {
                            prefs.gpsInTraining = it
                            HrService.refresh(this@MainActivity)
                        }
                    })
                }
                Text(
                    stringResource(R.string.gps_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (vibrate) R.string.vibrate_on else R.string.vibrate_off), Modifier.weight(1f))
                Switch(checked = vibrate, enabled = enabled, onCheckedChange = {
                    vibrate = it
                    prefs.setVibrate(p, it)
                    HrService.refresh(this@MainActivity)
                })
            }
        }
    }

    @Composable
    private fun SpeedSettings() {
        var on by remember { mutableStateOf(prefs.stepsEnabled) }
        SettingsCard(stringResource(R.string.steps_speed_title), help = stringResource(R.string.speed_desc)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // The switch is for the pedometer only: GPS in training is turned on on the modes page.
                Text(stringResource(if (on && stepsGranted) R.string.steps_on else R.string.steps_off), Modifier.weight(1f))
                Switch(checked = on && stepsGranted, onCheckedChange = {
                    on = it
                    if (it && !stepsGranted) {
                        stepsLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                    } else {
                        prefs.stepsEnabled = it
                        stepsEnabled = it
                        HrService.refresh(this@MainActivity)
                    }
                })
            }
            if (on && stepsGranted && prefs.heightCm <= 0) {
                Text(
                    stringResource(R.string.speed_need_height),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    private fun NightSettings() {
        var quiet by remember { mutableStateOf(prefs.nightQuiet) }
        var from by remember { mutableStateOf(prefs.nightFrom) }
        var to by remember { mutableStateOf(prefs.nightTo) }
        fun hm(min: Int) = "%02d:%02d".format(min / 60, min % 60)
        fun shift(min: Int, delta: Int) = Math.floorMod(min + delta, 24 * 60)
        var sleepLow by remember { mutableStateOf(prefs.sleepLow) }
        fun setSleepLow(v: Int) {
            sleepLow = v.coerceIn(SLEEP_LOW_MIN, SLEEP_LOW_MAX)
            prefs.sleepLow = sleepLow
            HrService.refresh(this@MainActivity)
        }
        var sampleMin by remember { mutableStateOf(prefs.sleepSampleMin) }
        fun stepSample(delta: Int) {
            val steps = SleepSampling.INTERVALS
            val i = steps.indexOf(sampleMin).takeIf { it >= 0 } ?: steps.indexOf(SleepSampling.DEFAULT_INTERVAL)
            sampleMin = steps[(i + delta).coerceIn(0, steps.lastIndex)]
            prefs.sleepSampleMin = sampleMin
            HrService.refresh(this@MainActivity)
        }
        // Night hours are shared: both vibration silence and the sleep bound use them, so they are always editable.
        SettingsCard(stringResource(R.string.tile_night_title), help = stringResource(R.string.night_desc)) {
            // The switch shows vibration, not silence: "No vibration" turned on read backwards.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (quiet) R.string.night_vibrate_off else R.string.night_vibrate_on), Modifier.weight(1f))
                Switch(checked = !quiet, onCheckedChange = {
                    quiet = !it
                    prefs.nightQuiet = !it
                })
            }
            for (isFrom in listOf(true, false)) {
                val v = if (isFrom) from else to
                fun set(nv: Int) {
                    if (isFrom) { from = nv; prefs.nightFrom = nv } else { to = nv; prefs.nightTo = nv }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (isFrom) R.string.night_from else R.string.night_to, hm(v)),
                        Modifier.width(88.dp),
                    )
                    StepButtons(true, { set(shift(v, -NIGHT_STEP_MIN)) }, { set(shift(v, NIGHT_STEP_MIN)) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.sleep_low, sleepLow), Modifier.weight(1f))
                StepButtons(true, { setSleepLow(sleepLow - 1) }, { setSleepLow(sleepLow + 1) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (sampleMin == 0) stringResource(R.string.sleep_sample_always)
                    else stringResource(R.string.sleep_sample_every, sampleMin),
                    Modifier.weight(1f),
                )
                StepButtons(true, { stepSample(-1) }, { stepSample(1) })
            }
        }
    }

    /**
     * Reference band under the slider for the selected profile: normal resting heart rate, the walk zone
     * or the training zone by age. Without a date of birth walk and training have none.
     */
    @Composable
    private fun ReferenceScale(p: Profile, age: Int?) {
        val range = when (p) {
            Profile.REST -> Prefs.REST_LOW..Prefs.REST_HIGH
            Profile.WALK -> age?.let { HrZones.walkZone(it) }
            Profile.TRAINING -> age?.let { HrZones.trainingZone(it) }
        } ?: return
        val caption = stringResource(
            when (p) {
                Profile.REST -> R.string.rest_norm
                Profile.WALK -> R.string.walk_zone
                Profile.TRAINING -> R.string.training_zone
            }
        )
        val measurer = rememberTextMeasurer()
        val labelStyle = TextStyle(fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val color = profileColor(p)
        Canvas(Modifier.fillMaxWidth().height(34.dp)) {
            // RangeSlider (Material 3) values span almost the whole track width; the padding is checked by measurement.
            val inset = SLIDER_THUMB_INSET.toPx()
            val w = size.width - inset * 2
            fun x(v: Int) = inset + (v - ALARM_MIN).toFloat() / (ALARM_MAX - ALARM_MIN) * w
            val x0 = x(range.first)
            val x1 = x(range.last)
            drawRoundRect(color, Offset(x0, 0f), Size(x1 - x0, 4.dp.toPx()), CornerRadius(2.dp.toPx()))
            val y = 6.dp.toPx()
            for (v in listOf(range.first, range.last)) {
                val tl = measurer.measure(v.toString(), labelStyle)
                drawText(tl, topLeft = Offset((x(v) - tl.size.width / 2).coerceIn(0f, size.width - tl.size.width), y))
            }
            val tl = measurer.measure(caption, labelStyle)
            val cx = ((x0 + x1) / 2 - tl.size.width / 2).coerceIn(0f, size.width - tl.size.width)
            drawText(tl, topLeft = Offset(cx, y + tl.size.height))
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun HistorySettings() {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val count by remember { HrDb.get(ctx).dao().count() }.collectAsState(0)
        var busy by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<String?>(null) }
        var toHealth by remember { mutableStateOf(true) }
        val exportDone = stringResource(R.string.history_exported)
        val importDone = stringResource(R.string.history_imported)
        val failed = stringResource(R.string.history_failed)

        val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/gzip")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            busy = true
            scope.launch {
                result = runCatching { HistoryTransfer.export(ctx, uri) }
                    .fold({ exportDone.format(it) }, { failed.format(it.message ?: it.javaClass.simpleName) })
                busy = false
            }
        }
        val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            busy = true
            scope.launch {
                result = runCatching { HistoryTransfer.import(ctx, uri, toHealth) }
                    .fold({ importDone.format(it.added, it.existing, it.skipped) }, { failed.format(it.message ?: it.javaClass.simpleName) })
                busy = false
            }
        }
        SettingsCard(
            stringResource(R.string.transfer_title),
            stringResource(R.string.history_count, count),
            help = stringResource(R.string.history_help),
        ) {
            FitRow { style ->
                OutlinedButton(enabled = !busy && count > 0, onClick = {
                    val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    exportLauncher.launch("pulsar-history-$date.csv.gz")
                }) { Text(stringResource(R.string.history_export), maxLines = 1, style = style) }
                OutlinedButton(enabled = !busy, onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.history_import), maxLines = 1, style = style)
                }
            }
            HealthCheck(toHealth) { toHealth = it }
            if (busy) Text(stringResource(R.string.history_busy), style = MaterialTheme.typography.bodySmall)
            result?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        // A card of its own under the page's one, not a second page header with a back arrow.
        CompositionLocalProvider(LocalSettingsBack provides null) {
            SettingsCard(stringResource(R.string.move_title), help = stringResource(R.string.move_help)) {
                FitRow { style ->
                    OutlinedButton(enabled = !busy, onClick = { move = MoveScreen.Send }) {
                        Text(stringResource(R.string.move_send), maxLines = 1, style = style)
                    }
                    OutlinedButton(enabled = !busy, onClick = ::scanMove) {
                        Text(stringResource(R.string.move_receive), maxLines = 1, style = style)
                    }
                }
            }
        }
    }

    @Composable
    private fun AboutSettings() {
        var height by remember { mutableStateOf(prefs.heightCm) }
        val heights = remember { listOf(0) + (HEIGHT_MIN..HEIGHT_MAX) }
        fun setHeight(v: Int) {
            height = v
            // The service reads the height on every speed calculation, no need to restart it.
            prefs.heightCm = v
        }
        var y by remember { mutableStateOf(prefs.birthYear) }
        var m by remember { mutableStateOf(prefs.birthMonth) }
        var d by remember { mutableStateOf(prefs.birthDay) }
        val maxYear = LocalDate.now().year - 5
        val years = remember(maxYear) { listOf(0) + (maxYear downTo 1920) }
        val locale = LocalConfiguration.current.locales[0]
        val months = remember(locale) {
            listOf(UNSET) + Month.entries.map { it.getDisplayName(java.time.format.TextStyle.SHORT_STANDALONE, locale) }
        }
        val dayCount = if (y > 0 && m > 0) YearMonth.of(y, m).lengthOfMonth() else 31

        fun save(ny: Int, nm: Int, nd: Int) {
            y = ny
            m = if (ny == 0) 0 else nm
            d = if (m == 0) 0 else nd.coerceAtMost(YearMonth.of(y, m).lengthOfMonth())
            prefs.birthYear = y
            prefs.birthMonth = m
            prefs.birthDay = d
            age = prefs.age
            // The walk range in "auto" mode depends on age.
            corridorChanged()
        }

        val a = age
        // The wheels and buttons are easy to hit while scrolling settings, so by default data is only displayed.
        var editing by remember { mutableStateOf(false) }
        SettingsCard(stringResource(R.string.about_title), help = stringResource(R.string.about_desc)) {
            if (!editing) {
                AboutLine(stringResource(R.string.birth_title), birthText(y, m, d, locale) ?: stringResource(R.string.birth_unset))
                AboutLine(
                    stringResource(R.string.height_title),
                    if (height > 0) stringResource(R.string.height_value, height) else stringResource(R.string.height_unset),
                )
                if (a != null) {
                    Text(
                        stringResource(R.string.about_age, a, HrZones.maxHr(a)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { editing = true }) { Text(stringResource(R.string.birth_edit)) }
                return@SettingsCard
            }
            Text(stringResource(R.string.birth_title), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Wheel(
                    stringResource(R.string.birth_year),
                    years.map { if (it == 0) UNSET else it.toString() },
                    if (y == 0) 0 else years.indexOf(y).coerceAtLeast(0),
                    enabled = true,
                    onChange = { save(years[it], m, d) },
                    modifier = Modifier.weight(1.2f),
                )
                Wheel(
                    stringResource(R.string.birth_month),
                    months,
                    m,
                    enabled = y > 0,
                    onChange = { save(y, it, d) },
                    modifier = Modifier.weight(1f),
                )
                Wheel(
                    stringResource(R.string.birth_day),
                    listOf(UNSET) + (1..dayCount).map { it.toString() },
                    d,
                    enabled = m > 0,
                    onChange = { save(y, m, it) },
                    modifier = Modifier.weight(1f),
                )
            }
            Text(stringResource(R.string.height_title), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Wheel(
                    stringResource(R.string.height_wheel),
                    heights.map { if (it == 0) UNSET else it.toString() },
                    heights.indexOf(height).coerceAtLeast(0),
                    enabled = true,
                    onChange = { setHeight(heights[it]) },
                    modifier = Modifier.weight(1.2f),
                )
                // Wheel width - the same as for the birth year.
                Spacer(Modifier.weight(2f))
            }
            OutlinedButton(onClick = { editing = false }) { Text(stringResource(R.string.birth_done)) }
        }
    }

    /**
     * Heart rate zones table for the help in the alarm card: number in a colored circle,
     * share of max, heart rate for the age (if known), and below them - what kind of load it is.
     */
    @Composable
    private fun ZonesTable(age: Int?) {
        val descs = listOf(R.string.zone1_desc, R.string.zone2_desc, R.string.zone3_desc, R.string.zone4_desc, R.string.zone5_desc)
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(8.dp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (age != null) stringResource(R.string.zones_title_age, HrZones.maxHr(age)) else stringResource(R.string.zones_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, colors.outlineVariant, shape)) {
                Row(Modifier.fillMaxWidth().background(colors.surfaceVariant).padding(horizontal = 8.dp, vertical = 6.dp)) {
                    val head = MaterialTheme.typography.labelMedium
                    Text(stringResource(R.string.zones_col_zone), Modifier.width(ZONE_BADGE_COLUMN), style = head, color = colors.onSurfaceVariant)
                    Text(stringResource(R.string.zones_col_pct), Modifier.weight(1f), style = head, color = colors.onSurfaceVariant)
                    if (age != null) Text(stringResource(R.string.zones_col_bpm), Modifier.weight(1f), style = head, color = colors.onSurfaceVariant)
                }
                HrZones.ZONE_PCT.forEachIndexed { i, (lo, hi) ->
                    HorizontalDivider(color = colors.outlineVariant)
                    Row(Modifier.fillMaxWidth().padding(8.dp)) {
                        Box(Modifier.width(ZONE_BADGE_COLUMN)) {
                            Box(
                                Modifier.size(24.dp).background(ZONE_COLORS[i], CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Row {
                                Text(stringResource(R.string.zone_pct, lo, hi), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                age?.let { HrZones.pctRange(it, lo, hi) }?.let {
                                    Text(stringResource(R.string.zone_bpm, it.first, it.last), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Text(stringResource(descs[i]), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            Text(stringResource(R.string.zones_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }

    /** A pair of "less / more" buttons in the style of the other settings buttons: outlined, with arrows. */
    @Composable
    private fun StepButtons(enabled: Boolean, onDec: () -> Unit, onInc: () -> Unit) {
        OutlinedButton(enabled = enabled, onClick = onDec) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.step_down))
        }
        OutlinedButton(enabled = enabled, onClick = onInc) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.step_up))
        }
    }

    @Composable
    private fun AboutLine(label: String, value: String) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f).padding(end = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }

    /** Date of birth as text: "15 March 1975", "March 1975" or "1975"; null - not set. */
    private fun birthText(y: Int, m: Int, d: Int, locale: Locale): String? = when {
        y == 0 -> null
        m == 0 -> y.toString()
        d == 0 -> YearMonth.of(y, m).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        else -> LocalDate.of(y, m, d).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
    }

    /** Picker wheel (system NumberPicker); values[index] - the current value. */
    @Composable
    private fun Wheel(
        label: String,
        values: List<String>,
        index: Int,
        enabled: Boolean,
        onChange: (Int) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
        val onChangeState = rememberUpdatedState(onChange)
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AndroidView(
                factory = { ctx ->
                    NumberPicker(ctx).apply {
                        descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS
                        setOnValueChangedListener { _, _, v -> onChangeState.value(v) }
                        setOnTouchListener { _, e ->
                            when (e.actionMasked) {
                                MotionEvent.ACTION_DOWN -> wheelTouched = true
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> wheelTouched = false
                            }
                            false
                        }
                    }
                },
                update = { p ->
                    if (p.displayedValues?.toList() != values) {
                        // Remove the old labels first: otherwise changing maxValue crashes on a length mismatch.
                        p.displayedValues = null
                        p.minValue = 0
                        p.maxValue = values.size - 1
                        p.displayedValues = values.toTypedArray()
                        p.wrapSelectorWheel = false
                    }
                    p.value = index.coerceIn(0, values.size - 1)
                    p.isEnabled = enabled
                    p.alpha = if (enabled) 1f else 0.4f
                    p.textColor = textColor
                },
            )
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun VoiceSettings() {
        val ctx = LocalContext.current
        val voice = remember { HrVoice(ctx, prefs) }
        DisposableEffect(Unit) { onDispose { voice.shutdown() } }
        var enabled by remember { mutableStateOf(prefs.voiceEnabled) }
        var interval by remember { mutableStateOf(prefs.voiceIntervalMin) }
        var shake by remember { mutableStateOf(prefs.shakeEnabled) }
        val headphones = remember { voice.headphonesConnected() }
        val lang by voice.lang.collectAsStateWithLifecycle()
        // Back from voice installation - re-check.
        LifecycleResumeEffect(Unit) {
            voice.recheckLanguage()
            onPauseOrDispose {}
        }
        SettingsCard(
            stringResource(R.string.voice_title),
            stringResource(if (headphones) R.string.headphones_on else R.string.headphones_off),
            help = stringResource(R.string.voice_desc) + "\n\n" + stringResource(R.string.shake_hint),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (enabled) R.string.enabled else R.string.disabled), Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    prefs.voiceEnabled = it
                    HrService.refresh(this@MainActivity)
                })
            }
            Text(stringResource(R.string.voice_every), style = MaterialTheme.typography.bodyMedium)
            FitRow { style ->
                listOf(0, 1, 2, 5).forEach { v ->
                    val label = if (v == 0) stringResource(R.string.voice_on_change) else stringResource(R.string.minutes_n, v)
                    FilterChip(
                        selected = interval == v,
                        enabled = enabled,
                        onClick = {
                            interval = v
                            prefs.voiceIntervalMin = v
                        },
                        label = { Text(label, maxLines = 1, style = style) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.shake_label), Modifier.weight(1f))
                Switch(checked = shake, enabled = enabled, onCheckedChange = {
                    shake = it
                    prefs.shakeEnabled = it
                    HrService.refresh(this@MainActivity)
                })
            }
            if (lang == VoiceLang.ENGLISH || lang == VoiceLang.NONE) {
                Text(
                    stringResource(if (lang == VoiceLang.ENGLISH) R.string.voice_lang_english else R.string.voice_lang_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { installVoice(voice.enginePackage()) }) { Text(stringResource(R.string.voice_install)) }
            }
            OutlinedButton(onClick = { voice.test(LiveHr.state.value.bpm) }) { Text(stringResource(R.string.voice_test_btn)) }
        }
    }

    /**
     * Voice installation in the default TTS engine (without a package the system asks which
     * engine to use); if it does not support that - speech synthesis settings.
     */
    private fun installVoice(engine: String?) {
        runCatching { startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(engine)) }
            .recoverCatching { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun SettingsTab(onChangeDevice: () -> Unit) {
        val page = settingsPage
        if (page == null) {
            SettingsGrid()
            return
        }
        // Item page: back goes to the tiles, both with the arrow in the title and with the system gesture.
        BackHandler { settingsPage = null }
        CompositionLocalProvider(LocalSettingsBack provides { settingsPage = null }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), enabled = !wheelTouched),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (page) {
                    SettingsPage.SENSOR -> SensorSettings(onChangeDevice)
                    SettingsPage.ABOUT -> AboutSettings()
                    SettingsPage.SPEED -> SpeedSettings()
                    SettingsPage.MODES -> ModeSettings()
                    SettingsPage.NIGHT -> NightSettings()
                    SettingsPage.VOICE -> VoiceSettings()
                    SettingsPage.NOTIFICATION -> NotificationSettings()
                    SettingsPage.THEME -> ThemeSettings()
                    SettingsPage.LANGUAGE -> LanguageSettings()
                    SettingsPage.HISTORY -> HistorySettings()
                    SettingsPage.HEALTH -> HealthSettings()
                }
            }
        }
    }

    /**
     * Main settings page: tiles in two columns with an icon, a title and a short
     * status. Above them - what needs action (no Now Bar permission, battery restrictions).
     */
    @Composable
    private fun SettingsGrid() {
        val live by LiveHr.state.collectAsStateWithLifecycle()
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (Build.VERSION.SDK_INT >= 36 && !promotedAllowed) {
                SettingsCard(stringResource(R.string.nowbar_title), stringResource(R.string.nowbar_off)) {
                    Button(onClick = ::openPromotionSettings) { Text(stringResource(R.string.enable)) }
                }
            }
            if (!batteryUnrestricted) {
                SettingsCard(stringResource(R.string.bg_title), stringResource(R.string.bg_bad)) {
                    Button(onClick = ::requestBatteryUnrestricted) { Text(stringResource(R.string.battery_unrestrict)) }
                }
            }
            // The system has per-app language selection only since Android 13.
            val pages = SettingsPage.entries.filter { it != SettingsPage.LANGUAGE || Build.VERSION.SDK_INT >= 33 }
            pages.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { p -> SettingsTile(p, tileStatus(p, live), Modifier.weight(1f).fillMaxHeight()) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    @Composable
    private fun SettingsTile(p: SettingsPage, status: String, modifier: Modifier) {
        Card(onClick = { settingsPage = p }, modifier = modifier) {
            // Icon and title in a row, status below them: this way ten tiles fit on one screen.
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.size(32.dp).background(p.color.copy(alpha = 0.18f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(p.icon), null, tint = p.color, modifier = Modifier.size(20.dp))
                    }
                    // A long title ("Health Connect") shrinks, a too long one wraps.
                    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleSmall) {
                        TileTitle(tileTitle(p), Modifier.weight(1f))
                    }
                }
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
    }

    /** Short item status for the tile: the main value, so the item is not opened in vain. */
    @Composable
    private fun tileStatus(p: SettingsPage, live: LiveState): String = when (p) {
        SettingsPage.SENSOR -> stringResource(
            when {
                released -> R.string.tile_sensor_released
                live.conn == ConnState.IDLE -> R.string.tile_sensor_stopped
                else -> R.string.tile_sensor_running
            }
        )
        SettingsPage.ABOUT -> {
            val h = prefs.heightCm
            val a = age
            when {
                a != null && h > 0 -> stringResource(R.string.tile_about, a, h)
                a != null -> stringResource(R.string.tile_about_no_height, a)
                h > 0 -> stringResource(R.string.tile_about_no_age, h)
                else -> stringResource(R.string.tile_about_empty)
            }
        }
        SettingsPage.SPEED -> {
            // Speed comes from the pedometer (height needed) and from GPS in training - independently of each other.
            val steps = prefs.stepsEnabled && stepsGranted
            val gps = prefs.gpsInTraining && locationGranted
            when {
                steps && prefs.heightCm <= 0 -> stringResource(R.string.tile_speed_no_height)
                steps && gps -> stringResource(R.string.tile_speed_gps)
                gps -> stringResource(R.string.tile_speed_gps_only)
                steps -> stringResource(R.string.tile_speed_steps)
                else -> stringResource(R.string.tile_speed_off)
            }
        }
        // With auto selection the alarm uses the overall bounds, the mode range says nothing here.
        SettingsPage.MODES -> if (autoProfile && stepsAvailable()) {
            stringResource(R.string.tile_modes_auto, stringResource(profile.label))
        } else prefs.range(profile).let { r ->
            if (prefs.alarmEnabled(profile)) stringResource(R.string.tile_alarm, stringResource(profile.label), r.first, r.last)
            else stringResource(R.string.tile_alarm_off, stringResource(profile.label))
        }
        // Night hours apply even without vibration silence: the sleep bound uses them.
        SettingsPage.NIGHT -> "%02d:%02d-%02d:%02d".format(prefs.nightFrom / 60, prefs.nightFrom % 60, prefs.nightTo / 60, prefs.nightTo % 60)
        SettingsPage.VOICE -> when {
            !prefs.voiceEnabled -> stringResource(R.string.disabled)
            prefs.voiceIntervalMin == 0 -> stringResource(R.string.tile_voice_events)
            else -> stringResource(R.string.tile_voice_every, prefs.voiceIntervalMin)
        }
        SettingsPage.NOTIFICATION -> stringResource(if (prefs.showInNotification) R.string.tile_notif_on else R.string.tile_notif_off)
        SettingsPage.THEME -> stringResource(
            when (themeMode) {
                Prefs.THEME_LIGHT -> R.string.theme_light
                Prefs.THEME_DARK -> R.string.theme_dark
                else -> R.string.theme_system
            }
        )
        SettingsPage.LANGUAGE -> APP_LANGUAGES.firstOrNull { it.first == appLanguage }?.second ?: systemLanguageLabel()
        SettingsPage.HISTORY -> {
            val ctx = LocalContext.current
            val count by remember { HrDb.get(ctx).dao().count() }.collectAsState(0)
            stringResource(R.string.tile_history, count)
        }
        SettingsPage.HEALTH -> when {
            !HealthSync.isAvailable(this) -> stringResource(R.string.tile_hc_unavailable)
            hcEnabled && hcGranted && hcSyncedUntil > 0 ->
                stringResource(R.string.tile_hc_sent, SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(hcSyncedUntil)))
            hcEnabled && hcGranted -> stringResource(R.string.hc_nothing_sent)
            else -> stringResource(R.string.tile_hc_off)
        }
    }

    @Composable
    private fun SensorSettings(onChangeDevice: () -> Unit) {
        var search by remember { mutableStateOf(prefs.sensorSearchMin) }
        SettingsCard(
            stringResource(R.string.sensor_title),
            prefs.deviceName ?: prefs.deviceAddress ?: stringResource(R.string.sensor_none),
            help = stringResource(R.string.sensor_search_hint),
        ) {
            OutlinedButton(onClick = onChangeDevice) { Text(stringResource(R.string.change_sensor)) }
            val live by LiveHr.state.collectAsStateWithLifecycle()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.collect_switch), Modifier.weight(1f))
                Switch(checked = live.conn != ConnState.IDLE, onCheckedChange = {
                    if (it) startCollecting() else HrService.stop(this@MainActivity)
                })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.release_switch), Modifier.weight(1f))
                Switch(checked = released, onCheckedChange = {
                    autoJob?.cancel()
                    released = it
                    if (it) {
                        HrService.release(this@MainActivity)
                    } else {
                        prefs.released = false
                        autoStartIfNearby()
                    }
                })
            }
            if (released) {
                Text(
                    stringResource(R.string.released_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(stringResource(R.string.sensor_search, search), style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = search.toFloat(),
                onValueChange = {
                    search = it.roundToInt()
                    prefs.sensorSearchMin = search
                },
                valueRange = SEARCH_MIN_MIN.toFloat()..SEARCH_MAX_MIN.toFloat(),
                steps = SEARCH_MAX_MIN - SEARCH_MIN_MIN - 1,
            )
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun HealthSettings() {
        val timeFmt = remember { SimpleDateFormat(dayMonthPattern() + " HH:mm", Locale.getDefault()) }
        // Sending is done by the service; while the card is on screen we re-read the mark ourselves.
        LaunchedEffect(Unit) {
            while (true) {
                hcSyncedUntil = prefs.hcSyncedUntil
                delay(30_000)
            }
        }
            val hcText = when {
                !HealthSync.isAvailable(this@MainActivity) -> stringResource(R.string.hc_unavailable)
                hcEnabled && hcGranted -> stringResource(R.string.hc_on) + " " +
                    if (hcSyncedUntil > 0) stringResource(R.string.hc_synced_until, timeFmt.format(Date(hcSyncedUntil)))
                    else stringResource(R.string.hc_nothing_sent)
                else -> stringResource(R.string.hc_offer)
            }
            SettingsCard(stringResource(R.string.tile_hc_title), hcText) {
                if (HealthSync.isAvailable(this@MainActivity)) {
                    if (hcEnabled && hcGranted) {
                        FitRow { style ->
                            OutlinedButton(enabled = !hcBusy, onClick = ::syncHealthNow) {
                                Text(stringResource(R.string.hc_send_now), maxLines = 1, style = style)
                            }
                            OutlinedButton(onClick = {
                                prefs.hcEnabled = false
                                refreshHealth()
                            }) { Text(stringResource(R.string.hc_disable), maxLines = 1, style = style) }
                        }
                        hcResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    } else {
                        OutlinedButton(onClick = {
                            if (hcGranted) {
                                prefs.hcEnabled = true
                                refreshHealth()
                                syncHealthNow()
                            } else {
                                hcLauncher.launch(setOf(HealthSync.PERMISSION))
                            }
                        }) { Text(stringResource(R.string.hc_connect)) }
                    }
                }
            }
    }

    @Composable
    private fun ThemeSettings() {
        val help = stringResource(R.string.theme_desc) + "\n\n" + stringResource(R.string.colors_help)
        SettingsCard(stringResource(R.string.theme_title), help = help) {
            FitRow { style ->
                listOf(
                    Prefs.THEME_SYSTEM to R.string.theme_system,
                    Prefs.THEME_LIGHT to R.string.theme_light,
                    Prefs.THEME_DARK to R.string.theme_dark,
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = {
                            themeMode = mode
                            prefs.theme = mode
                        },
                        label = { Text(stringResource(label), maxLines = 1, style = style) },
                    )
                }
            }
            Text(stringResource(R.string.colors_title), style = MaterialTheme.typography.bodyMedium)
            FitRow { style ->
                listOf(Prefs.COLORS_APP to R.string.colors_app, Prefs.COLORS_SYSTEM to R.string.colors_system).forEach { (mode, label) ->
                    FilterChip(
                        selected = colorsMode == mode,
                        onClick = {
                            colorsMode = mode
                            prefs.colors = mode
                        },
                        label = { Text(stringResource(label), maxLines = 1, style = style) },
                    )
                }
            }
        }
    }

    /**
     * Tile title. For language it is always in English: someone who ended up in an unfamiliar language
     * finds the tile by the word "Language". A bilingual title does not fit in the tile.
     */
    @Composable
    private fun tileTitle(p: SettingsPage): String =
        if (p == SettingsPage.LANGUAGE) LANGUAGE_EN else stringResource(p.title)

    /** The language is stored by the system (LocaleManager): the same choice is visible in Android settings. */
    private fun currentAppLanguage(): String {
        if (Build.VERSION.SDK_INT < 33) return ""
        val list = getSystemService(LocaleManager::class.java).applicationLocales
        return if (list.isEmpty) "" else list[0].toLanguageTag()
    }

    /**
     * "System (Russian)": the word "system" is in the current app language, and the system
     * language is in its native name, so that someone who cannot read the current language recognizes it.
     */
    @Composable
    private fun systemLanguageLabel(): String {
        val word = stringResource(R.string.lang_system)
        if (Build.VERSION.SDK_INT < 33) return word
        val sys = getSystemService(LocaleManager::class.java).systemLocales
        if (sys.isEmpty) return word
        val own = sys[0].getDisplayLanguage(sys[0]).replaceFirstChar { it.titlecase(sys[0]) }
        return "$word ($own)"
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun LanguageSettings() {
        SettingsCard(stringResource(R.string.lang_title), help = stringResource(R.string.lang_desc)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf("" to systemLanguageLabel()) + APP_LANGUAGES).forEach { (tag, name) ->
                    FilterChip(
                        selected = appLanguage == tag,
                        onClick = {
                            if (appLanguage == tag || Build.VERSION.SDK_INT < 33) return@FilterChip
                            appLanguage = tag
                            // The system recreates the screen in the new language by itself.
                            getSystemService(LocaleManager::class.java).applicationLocales =
                                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
                        },
                        label = { Text(name, maxLines = 1) },
                    )
                }
            }
        }
    }

    @Composable
    private fun NotificationSettings() {
        var show by remember { mutableStateOf(prefs.showInNotification) }
        SettingsCard(
            stringResource(R.string.notif_setting_title),
            help = stringResource(if (show) R.string.notif_setting_on else R.string.notif_setting_off),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (show) R.string.enabled else R.string.disabled), Modifier.weight(1f))
                Switch(checked = show, onCheckedChange = {
                    show = it
                    prefs.showInNotification = it
                    HrService.refresh(this@MainActivity)
                })
            }
        }
    }

    @Composable
    /**
     * Settings card. text - short status, always visible; help - explanation, hidden
     * and expanded with an icon next to the title so it does not take space.
     */
    private fun SettingsCard(
        title: String,
        text: String? = null,
        help: String? = null,
        /** Addition to the explanation that cannot be put into text (for example, a table). */
        helpExtra: (@Composable () -> Unit)? = null,
        actions: @Composable () -> Unit,
    ) {
        var showHelp by rememberSaveable(title) { mutableStateOf(false) }
        val back = LocalSettingsBack.current
        val body: @Composable () -> Unit = {
            if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium)
            if (help != null && showHelp) {
                Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                helpExtra?.invoke()
            }
            actions()
        }
        val helpButton: @Composable () -> Unit = {
            if (help != null) {
                IconButton(onClick = { showHelp = !showHelp }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (showHelp) Icons.Filled.Info else Icons.Outlined.Info,
                        stringResource(R.string.help_toggle),
                        tint = if (showHelp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (back != null) {
            // Separate item page: a title with a back arrow, the content in a tile,
            // as on the main settings page.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    helpButton()
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { body() }
                }
            }
            return
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    helpButton()
                }
                body()
            }
        }
    }

    @Composable
    private fun DevicePicker(onPick: (FoundDevice) -> Unit, onCancel: (() -> Unit)?) {
        val ctx = LocalContext.current
        val scanner = remember { HrScanner(ctx) }
        val found = remember { mutableStateMapOf<String, FoundDevice>() }
        var showAll by remember { mutableStateOf(false) }
        var failed by remember { mutableStateOf(false) }
        // Search attempt number: "Search again" starts the search from an empty list.
        var round by remember { mutableIntStateOf(0) }
        // The system silently throttles frequent scan starts; after a press the button rests.
        var rescanAt by remember { mutableLongStateOf(0L) }
        // Every couple of seconds: whether Bluetooth was turned on and which devices went off the air.
        val tick by produceState(SystemClock.elapsedRealtime()) {
            while (true) {
                delay(2_000)
                value = SystemClock.elapsedRealtime()
            }
        }
        val btOn = remember(tick) { scanner.isBluetoothOn }

        DisposableEffect(btOn, round) {
            var job: Job? = null
            found.clear()
            failed = false
            if (btOn) {
                job = lifecycleScope.launch {
                    runCatching { scanner.scan().collect { found.putAll(it) } }
                        .onFailure { if (it is ScanFailed) failed = true else if (it is CancellationException) throw it }
                }
            }
            onDispose { job?.cancel() }
        }

        Text(stringResource(R.string.pick_title), style = MaterialTheme.typography.titleLarge)
        if (!btOn) {
            Text(stringResource(R.string.bt_off))
        } else {
            Text(
                stringResource(R.string.pick_hint),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (failed) Text(stringResource(R.string.scan_failed), style = MaterialTheme.typography.bodySmall)
        FitRow { style ->
            onCancel?.let { OutlinedButton(onClick = it) { Text(stringResource(R.string.cancel), maxLines = 1, style = style) } }
            OutlinedButton(enabled = btOn && tick - rescanAt >= RESCAN_PAUSE_MS, onClick = {
                rescanAt = SystemClock.elapsedRealtime()
                round++
            }) {
                Text(stringResource(R.string.scan_again), maxLines = 1, style = style)
            }
        }
        // A sensor not heard for longer than FOUND_STALE_MS is off or went to another phone.
        val fresh = found.values.filter { tick - it.seenAt < FOUND_STALE_MS }
        val others = fresh.count { !it.isHrSensor }
        val list = fresh
            .filter { showAll || it.isHrSensor }
            .sortedWith(compareByDescending<FoundDevice> { it.isHrSensor }.thenByDescending { it.rssi })
        if (others > 0) {
            TextButton(onClick = { showAll = !showAll }) {
                Text(if (showAll) stringResource(R.string.show_hr_only) else stringResource(R.string.show_all_devices, others))
            }
        }
        val sensorPrefix = stringResource(R.string.hr_sensor_prefix)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.address }) { d ->
                Card(Modifier.fillMaxWidth().clickable { onPick(d) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(d.name ?: d.address, fontWeight = if (d.isHrSensor) FontWeight.Bold else FontWeight.Normal)
                        Text(
                            (if (d.isHrSensor) sensorPrefix else "") + "${d.rssi} dBm - ${d.address}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
