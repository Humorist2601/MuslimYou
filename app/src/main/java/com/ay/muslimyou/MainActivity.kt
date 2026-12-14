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
            var showQuran by remember { mutableStateOf(false) }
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
            HomeScreen(settings, dark, { showQibla = true }, { showQuran = true }) { showSettings = true }
            // the Quran slides in from the right; leaving is drawn by the Quran itself, so it follows the back gesture
            androidx.compose.animation.AnimatedVisibility(
                visible = showQuran,
                enter = androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it },
                exit = androidx.compose.animation.ExitTransition.None,
            ) { QuranSection(palAt(skyMin, if (settings.followSky) null else dark)) { showQuran = false } }
            if (showQibla) QiblaSheet(settings, palAt(skyMin, if (settings.followSky) null else dark)) { showQibla = false }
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
