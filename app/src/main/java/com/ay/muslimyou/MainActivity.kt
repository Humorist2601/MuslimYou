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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
          // The same motion as Brief You: Material 3 Expressive springs for sheets, menus and anything that animates by the theme
          @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
          androidx.compose.material3.MaterialTheme(motionScheme = androidx.compose.material3.MotionScheme.expressive()) {
            val dark = isSystemInDarkTheme()
            var settings by remember { mutableStateOf(SettingsStore.load(this)) }
            var showSettings by remember { mutableStateOf(false) }
            var showQibla by remember { mutableStateOf(false) }
            var readerOpen by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf<String?>(null) }

            fun change(s: Settings) {
                settings = s
                SettingsStore.save(this, s)
            }

            fun locate() {
                val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val fix = lm.getProviders(true).mapNotNull {
                    try { lm.getLastKnownLocation(it) } catch (e: SecurityException) { null }
                }.maxByOrNull { it.time }
                if (fix == null) {
                    message = "Couldn't find your location. Pick your city from the list."
                } else {
                    val city = Cities.near(fix.latitude, fix.longitude)
                    change(settings.copy(placeName = city?.name ?: "My location", lat = fix.latitude, lng = fix.longitude))
                    message = null
                }
            }

            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) locate() else message = "Location is off for this app. Pick your city from the list."
            }

            val nowZ = java.time.ZonedDateTime.now()
            val skyMin = if (SkyTest.on) SkyTest.minute else Schedule.skyMinute(Schedule.moment(settings, nowZ).day, nowZ)
            val pal = palAt(skyMin, if (settings.followSky) null else dark)
            // Namaz, Quran and Hadith sit side by side on one rail; the bar's pill follows the swipe
            val pager = androidx.compose.foundation.pager.rememberPagerState { BAR_TABS.size }
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            val near = (pager.currentPage + pager.currentPageOffsetFraction).let { Math.round(it) }.coerceIn(0, BAR_TABS.size - 1)
            androidx.compose.runtime.LaunchedEffect(near) { if (near != 0 || pager.currentPage != 0) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick) }
            androidx.activity.compose.BackHandler(enabled = pager.currentPage != 0 && !readerOpen) { scope.launch { pager.animateScrollToPage(0) } }
            Box(Modifier.fillMaxSize()) {
                androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !readerOpen) { page ->
                    when (page) {
                        0 -> HomeScreen(settings, dark, { showQibla = true }, {}) { showSettings = true }
                        1 -> QuranSection(pal, embedded = true, bottomPad = 96, onReader = { readerOpen = it })
                        else -> HadithPage(pal)
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = !readerOpen,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it },
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it },
                ) {
                    FloatingBar(pal, near, { i -> scope.launch { pager.animateScrollToPage(i) } }, Modifier.navigationBarsPadding().padding(bottom = 12.dp))
                }
            }
            if (showQibla) QiblaSheet(settings, pal) { showQibla = false }
            if (showSettings) {
                SettingsSheet(
                    s = settings,
                    p = palAt(skyMin, if (settings.followSky) null else dark),
                    message = message,
                    onChange = { change(it) },
                    onUseLocation = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    onClose = { showSettings = false },
                )
            }
          }
        }
    }
}
