package com.ay.muslimyou

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** The Hadith page of the home rail. For now it holds the hadith of the day; the room under it is for the collections to come. */
@Composable
fun HadithPage(p: Pal) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Color(p.bg))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp)) {
            Txt("Hadith", 34, 700, Color(p.on), Modifier.padding(start = 8.dp, top = 24.dp))
            Txt("A new one each day", 15, 500, Color(p.mut), Modifier.padding(start = 8.dp, top = 2.dp, bottom = 16.dp))
            HadithCard(Daily.hadith(context, LocalDate.now()), p)
            Box(Modifier.height(120.dp))
        }
    }
}
