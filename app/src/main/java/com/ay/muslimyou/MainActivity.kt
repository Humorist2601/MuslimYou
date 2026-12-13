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
            val dark = isSystemInDarkTheme()
            var settings by remember { mutableStateOf(SettingsStore.load(this)) }
            var showSettings by remember { mutableStateOf(false) }
            var showQibla by remember { mutableStateOf(false) }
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
            val qiblaProg = remember { androidx.compose.animation.core.Animatable(0f) }
            val blur = (14f * qiblaProg.value.coerceIn(0f, 1f)).dp
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxSize().then(if (blur > 0.1.dp) androidx.compose.ui.Modifier.blur(blur) else androidx.compose.ui.Modifier),
                ) { HomeScreen(settings, dark, { showQibla = true }) { showSettings = true } }
                if (showQibla) QiblaSheet(settings, palAt(skyMin, if (settings.followSky) null else dark), qiblaProg) { showQibla = false }
            }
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
