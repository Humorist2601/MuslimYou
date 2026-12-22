@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.ay.muslimyou

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/*
 * The dialogs of Settings, built the way Brief You builds its choice dialogs: the setting's icon on a cookie, the title, a muted line,
 * the choices as a joined group (the chosen one filled and ticked) and a Cancel. A tap on a choice applies it and closes the dialog.
 * The page behind is blurred (the window's blur-behind, Android 12 and later) and dimmed; before Android 12 it is only dimmed more.
 */

/** The dialog's surface: the page's card colour with a little of the text colour on it, so the choices can sit one step lighter. */
private fun surface(p: Pal) = Color(p.on).copy(alpha = 0.05f).compositeOver(Color(p.card))

private fun joined(i: Int, n: Int, big: Dp = 20.dp, small: Dp = 6.dp) = RoundedCornerShape(
    topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small,
    bottomEnd = if (i == n - 1) big else small, bottomStart = if (i == n - 1) big else small,
)

@Composable
private fun DialogShell(p: Pal, onDismiss: () -> Unit, tall: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                if (Build.VERSION.SDK_INT >= 31) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val attrs = window.attributes
                    attrs.blurBehindRadius = 28
                    window.attributes = attrs
                }
                window.setDimAmount(if (Build.VERSION.SDK_INT >= 31) 0.3f else 0.6f)
            }
        }
        val t = remember { Animatable(0f) }
        LaunchedEffect(Unit) { t.animateTo(1f, tween(220)) }
        Column(
            Modifier.padding(horizontal = 28.dp, vertical = 32.dp).fillMaxWidth().widthIn(max = 420.dp)
                .let { if (tall) it.fillMaxHeight(0.82f) else it.heightIn(max = 620.dp) }
                .graphicsLayer { alpha = t.value; scaleX = 0.92f + 0.08f * t.value; scaleY = scaleX }
                .clip(RoundedCornerShape(32.dp)).background(surface(p)).padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
            content = content,
        )
    }
}

@Composable
private fun DialogHeader(p: Pal, icon: MIcon, title: String, hint: String?, tint: Color = Color(p.pri), onTint: Color = Color(p.onPri)) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(52.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(tint))
            Canvas(Modifier.size(24.dp)) { drawMIcon(icon, onTint) }
        }
        Txt(title, 20, 600, Color(p.on), Modifier.padding(top = 10.dp), TextAlign.Center)
        if (hint != null) Txt(hint, 14, 400, Color(p.mut), Modifier.padding(top = 4.dp), TextAlign.Center)
    }
}

@Composable
private fun Tick(color: Color) = Canvas(Modifier.size(20.dp)) {
    val w = size.width
    val path = Path().apply { moveTo(w * 0.2f, w * 0.52f); lineTo(w * 0.42f, w * 0.74f); lineTo(w * 0.82f, w * 0.28f) }
    drawPath(path, color, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
private fun OptionRow(p: Pal, title: String, sub: String?, selected: Boolean, shape: RoundedCornerShape, onClick: () -> Unit) {
    val fg = if (selected) Color(p.onPri) else Color(p.on)
    Row(
        Modifier.fillMaxWidth().pressClick(0.98f, tick = true, onClick = onClick).clip(shape)
            .background(if (selected) Color(p.pri) else Color(p.on).copy(alpha = 0.08f)).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Txt(title, 16, 600, fg)
            if (sub != null) Txt(sub, 12, 400, if (selected) Color(p.onPri).copy(alpha = 0.75f) else Color(p.mut), Modifier.padding(top = 1.dp))
        }
        if (selected) Box(Modifier.padding(start = 10.dp)) { Tick(fg) }
    }
}

@Composable
private fun TextAction(p: Pal, text: String, onClick: () -> Unit, color: Color = Color(p.pri)) =
    Txt(text, 16, 600, color, Modifier.clip(CircleShape).pressClick(0.95f, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp))

/** One choice from a short list, each with a line saying what it means. A tap applies it and closes the dialog. */
@Composable
fun ChoiceDialog(p: Pal, icon: MIcon, title: String, hint: String?, options: List<Pair<String, String?>>, selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    DialogShell(p, onDismiss) {
        DialogHeader(p, icon, title, hint)
        val scroll = rememberScrollState()
        Column(Modifier.padding(top = 16.dp).weight(1f, fill = false).scrollFades(scroll, surface(p)).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            options.forEachIndexed { i, (label, sub) -> OptionRow(p, label, sub, i == selected, joined(i, options.size)) { onSelect(i); onDismiss() } }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) { TextAction(p, "Cancel", onDismiss) }
    }
}

/** A dialog that holds your own rows (switches, buttons) under a title, with a Done button. */
@Composable
fun SheetDialog(p: Pal, icon: MIcon, title: String, hint: String?, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DialogShell(p, onDismiss) {
        DialogHeader(p, icon, title, hint)
        val scroll = rememberScrollState()
        Column(Modifier.padding(top = 8.dp).weight(1f, fill = false).scrollFades(scroll, surface(p)).verticalScroll(scroll), content = content)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) { TextAction(p, "Done", onDismiss) }
    }
}

/** A question before something that cannot be undone. */
@Composable
fun ConfirmDialog(p: Pal, icon: MIcon, title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    // something that cannot be undone: the icon's cookie and the button are in the error colour, as the Clear button on the Quran page is
    val err = Tint.error(Color(p.bg).luminance() > 0.5f)
    DialogShell(p, onDismiss) {
        DialogHeader(p, icon, title, text, tint = err, onTint = Tint.onError(Color(p.bg).luminance() > 0.5f))
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End) {
            TextAction(p, "Cancel", onDismiss)
            TextAction(p, confirm, { onConfirm(); onDismiss() }, err)
        }
    }
}

private sealed interface CityRow {
    class Head(val text: String) : CityRow
    object Locate : CityRow
    class Item(val city: City, val i: Int, val n: Int) : CityRow
}

/** The city, searched by name or country, grouped by country; the first row sets it from where you are. */
@Composable
fun CityDialog(p: Pal, s: Settings, message: String?, locationOff: Boolean, onChange: (Settings) -> Unit, onUseLocation: () -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val rows = remember(q) {
        buildList<CityRow> {
            if (q.isEmpty()) {
                add(CityRow.Locate)
                Cities.byCountry.forEach { (country, list) ->
                    add(CityRow.Head(country))
                    list.forEachIndexed { i, c -> add(CityRow.Item(c, i, list.size)) }
                }
            } else {
                val found = Cities.all.filter { it.name.contains(q, ignoreCase = true) || it.country.contains(q, ignoreCase = true) }
                found.forEachIndexed { i, c -> add(CityRow.Item(c, i, found.size)) }
            }
        }
    }
    DialogShell(p, onDismiss, tall = true) {
        DialogHeader(p, MIcon.EXPLORE, "City", "Prayer times are worked out for it.")
        Box(Modifier.padding(top = 14.dp, bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(p.on).copy(alpha = 0.08f)).padding(horizontal = 24.dp, vertical = 14.dp)) {
            if (query.isEmpty()) Txt("Search ${Cities.all.size} cities", 16, 400, Color(p.mut))
            BasicTextField(
                value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = Color(p.on), fontSize = 16.sp, fontFamily = Sans), cursorBrush = SolidColor(Color(p.pri)),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val cityList = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(Modifier.fillMaxWidth().listFades(cityList, surface(p)), state = cityList, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // keyed, so as you type the cities that stay slide up into place and the others fade in and out, as the Quran page's search does
                items(rows, key = { when (it) { is CityRow.Head -> "h" + it.text; is CityRow.Locate -> "locate"; is CityRow.Item -> "c" + it.city.name } }) { row ->
                    Box(Modifier.animateItem()) {
                        when (row) {
                            is CityRow.Head -> Txt(row.text, 14, 600, Color(p.mut), Modifier.padding(start = 10.dp, top = 14.dp, bottom = 4.dp))
                            is CityRow.Locate -> OptionRow(
                                p, "Use my location", message ?: if (locationOff) "Asks to allow approximate location" else "Set from where you are",
                                false, RoundedCornerShape(20.dp),
                            ) { onUseLocation(); onDismiss() }
                            is CityRow.Item -> OptionRow(
                                p, row.city.name, if (q.isNotEmpty()) row.city.country else null, row.city.name == s.placeName, joined(row.i, row.n),
                            ) { onChange(s.copy(placeName = row.city.name, lat = row.city.lat, lng = row.city.lng)); onDismiss() }
                        }
                    }
                }
                if (rows.isEmpty()) item(key = "none") { Txt("No city matches", 14, 400, Color(p.mut), Modifier.fillMaxWidth().padding(24.dp), TextAlign.Center) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) { TextAction(p, "Cancel", onDismiss) }
    }
}
