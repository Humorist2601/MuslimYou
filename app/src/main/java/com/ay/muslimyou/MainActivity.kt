package com.ay.muslimyou

import android.Manifest
import android.content.Context
import android.graphics.Color as AndroidColor
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    /** A tap on a daily notification: opens the verse, the hadith or the adhkar it was about (the others just land on the Namaz page). */
    private fun openFrom(i: android.content.Intent?) {
        if (i == null) return
        val key = i.getStringExtra("open") ?: return
        val date = java.time.LocalDate.ofEpochDay(i.getLongExtra("day", java.time.LocalDate.now().toEpochDay()))
        i.removeExtra("open")
        when (key) {
            "verse" -> {
                val v = Daily.verse(this, date)
                val idx = QuranData.surahs[v.surah - 1].start + v.ayah - 1
                QuranOpen.pendingAyah = idx; QuranOpen.pendingVerse = true; QuranOpen.pending = QuranData.pageOfAyah(idx)
            }
            "friday" -> fridayFirst().surah?.let {
                QuranData.load(this)   // not loaded yet when the tap starts the app
                val s = QuranData.surahs[it]
                QuranOpen.pendingAyah = s.start; QuranOpen.pending = s.page
            }
            "hadith" -> HadithOpen.pending = Daily.hadith(this, date).source
            "cardAdhkar" -> AdhkarOpen.pending = true
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openFrom(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        PrayerAlerts.reschedule(this)
        openFrom(intent)
        // the animated splash (Splash.kt) takes over from the system one at once: no fade of Android's own splash over it
        if (android.os.Build.VERSION.SDK_INT >= 31) splashScreen.setOnExitAnimationListener { it.remove() }
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
          // The same motion as Brief You: Material 3 Expressive springs for sheets, menus and anything that animates by the theme
          @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
          androidx.compose.material3.MaterialTheme(motionScheme = androidx.compose.material3.MotionScheme.expressive()) {
            val dark = isSystemInDarkTheme()
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalHapticFeedback provides rememberHaptics()) {
            var settings by remember { mutableStateOf(SettingsStore.load(this)) }
            var showSettings by remember { mutableStateOf(false) }
            var showTools by remember { mutableStateOf(false) }
            var readerOpen by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf<String?>(null) }
            var settingsBarHidden by remember { mutableStateOf(false) }
            val settingsOpen = showSettings || SettingsOpen.request != null

            fun change(s: Settings) {
                settings = s
                SettingsStore.save(this, s)
                PrayerAlerts.reschedule(this)
            }

            fun locate() {
                val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val last = lm.getProviders(true).mapNotNull {
                    try { lm.getLastKnownLocation(it) } catch (e: SecurityException) { null }
                }.maxByOrNull { it.time }
                fun use(fix: android.location.Location?) {
                    if (fix == null) {
                        message = "Couldn't find your location. Pick your city from the list."
                    } else {
                        val city = Cities.near(fix.latitude, fix.longitude)
                        change(settings.copy(placeName = city?.name ?: "My location", lat = fix.latitude, lng = fix.longitude))
                        message = null
                    }
                }
                val stale = last == null || System.currentTimeMillis() - last.time > 24 * 60 * 60 * 1000L
                val net = LocationManager.NETWORK_PROVIDER
                if (stale && try { lm.isProviderEnabled(net) } catch (e: Exception) { false }) {
                    // the stored fix is more than a day old (or there is none): ask once for a fresh one, and fall back to the old one
                    try {
                        val signal: android.os.CancellationSignal? = null
                        val done = androidx.core.util.Consumer<android.location.Location?> { fresh -> use(fresh ?: last) }
                        androidx.core.location.LocationManagerCompat.getCurrentLocation(lm, net, signal, androidx.core.content.ContextCompat.getMainExecutor(this), done)
                    } catch (e: SecurityException) { use(last) }
                } else use(last)
            }

            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) locate() else message = "Location is off for this app. Pick your city from the list."
            }

            // the clock the whole palette follows: ticks at every minute, so the Quran, Hadith and Dua pages recolour with the sky too
            var minuteTick by remember { mutableStateOf(0L) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                while (true) {
                    val ms = System.currentTimeMillis()
                    kotlinx.coroutines.delay(60_000L - ms % 60_000L + 50L)
                    minuteTick = System.currentTimeMillis() / 60_000L
                }
            }
            val nowZ = remember(minuteTick) { java.time.ZonedDateTime.now() }
            val skyMin = if (SkyTest.on) SkyTest.minute else Schedule.skyMinute(Schedule.moment(settings, nowZ).day, nowZ)
            val pal = palAt(skyMin, settings.forcedDark(dark))
            // a press lights up in the text colour everywhere (without this Material's default is plain black)
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalRippleConfiguration provides androidx.compose.material3.RippleConfiguration(color = androidx.compose.ui.graphics.Color(pal.on))) {
            // Namaz, Quran and Hadith sit side by side on one rail; the bar's pill follows the swipe
            val pager = androidx.compose.foundation.pager.rememberPagerState { BAR_TABS.size }
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            // the Quran's text is read in the background at start, so swiping to the Quran page finds it ready and has nothing heavy to build mid-swipe
            val appContext = androidx.compose.ui.platform.LocalContext.current
            androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { QuranData.load(appContext); DuaData.load(appContext) } }
            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            androidx.compose.runtime.LaunchedEffect(HadithOpen.pending) { if (HadithOpen.pending != null && pager.currentPage != 2) pager.animateScrollToPage(2) }
            androidx.compose.runtime.LaunchedEffect(QuranOpen.pending) { if (QuranOpen.pending != null && pager.currentPage != 1) pager.animateScrollToPage(1) }
            androidx.compose.runtime.LaunchedEffect(AdhkarOpen.pending) { if (AdhkarOpen.pending && pager.currentPage != 3) pager.animateScrollToPage(3) }
            androidx.activity.compose.BackHandler(enabled = pager.currentPage != 0 && !readerOpen && !settingsOpen) { scope.launch { pager.animateScrollToPage(0) } }
            ReaderHost(
                base = pal, readerOpen = settingsOpen, onBarHidden = { settingsBarHidden = it },
                onClosed = { showSettings = false; SettingsOpen.request = null },
                home = {
                Box(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.pager.HorizontalPager(
                        pager, Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(pal.bg)),
                        userScrollEnabled = !readerOpen && !settingsOpen, beyondViewportPageCount = 2,
                    ) { page ->
                      androidx.compose.runtime.CompositionLocalProvider(LocalPageActive provides (pager.currentPage == page && !pager.isScrollInProgress)) {
                        when (page) {
                            0 -> HomeScreen(settings, dark, { showTools = true }) { showSettings = true }
                            1 -> QuranSection(pal, embedded = true, bottomPad = 96, onReader = { readerOpen = it })
                            2 -> HadithPage(pal, bottomPad = 96, onReader = { readerOpen = it })
                            else -> DuaSection(pal, bottomPad = 96, onReader = { readerOpen = it })
                        }
                      }
                    }
                    // the lists fade into the screen's top and bottom edges, as in Brief You (not over the reader, which has its own strip)
                    androidx.compose.animation.AnimatedVisibility(!readerOpen && pager.currentPage == 2, Modifier.align(Alignment.TopCenter), enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                        // one soft S-curve, solid at the very top and gone 64 dp below the status bar (Brief You's list fade)
                        Box(Modifier.fillMaxWidth().background(edgeFadeBrush(androidx.compose.ui.graphics.Color(pal.bg), solidAtBottom = false)).windowInsetsPadding(WindowInsets.statusBars).height(64.dp))
                    }
                    androidx.compose.animation.AnimatedVisibility(!readerOpen, Modifier.align(Alignment.BottomCenter), enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                        // one soft S-curve behind the bar: no hard-edged slab, so the gesture line sits on a plain fade
                        Box(Modifier.fillMaxWidth().background(edgeFadeBrush(androidx.compose.ui.graphics.Color(pal.bg), solidAtBottom = true)).navigationBarsPadding().height(94.dp))
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !readerOpen && !settingsBarHidden,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it },
                        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it },
                    ) {
                        FloatingBar(pal, pager, { i -> scope.launch { pager.animateScrollToPage(i) } }, Modifier.navigationBarsPadding().padding(bottom = 16.dp))
                    }
                }
                },
                reader = {
                    SettingsPage(
                        start = SettingsOpen.request,
                        s = settings,
                        p = pal,
                        message = message,
                        onChange = { change(it) },
                        onUseLocation = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                        onClose = { showSettings = false; SettingsOpen.request = null },
                    )
                },
            )
            StatusIcons(pal, onSky = pager.currentPage == 0 && !settingsOpen, readerOpen = readerOpen && !settingsOpen)
            if (showTools) QiblaTasbihSheet(settings, pal) { showTools = false }
            var splashDone by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            if (!splashDone) SplashOverlay(pal) { splashDone = true }
            }
            }
          }
        }
    }
}
