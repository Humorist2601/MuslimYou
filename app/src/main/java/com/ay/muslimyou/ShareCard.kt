package com.ay.muslimyou

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * A verse as a picture to share: a deep green card with a gold frame and a faint eight-pointed star, the surah's calligraphy on top,
 * the ayah in the IndoPak font, the translation under it, and the reference at the bottom. Made with plain Android drawing so it needs no screen.
 */
object ShareCard {
    private const val W = 1080
    private const val H = 1350
    private const val GOLD = 0xFFD9B96E.toInt()
    private const val CREAM = 0xFFF6F0DA.toInt()

    /** One translation under the ayah; [urdu] picks the Nastaliq font and right-to-left setting. */
    class Part(val text: String, val urdu: Boolean)

    fun share(context: Context, arabic: String, parts: List<Part>, reference: String, surahGlyph: Int?) {
        send(context, render(context, arabic, parts, reference, surahGlyph))
    }

    private fun send(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /** A month's prayer times as a picture, in the same green and gold. [rows] and [header] have the same number of columns. */
    fun shareTable(context: Context, title: String, sub: String, header: List<String>, rows: List<List<String>>) {
        val height = 330 + rows.size * 50
        val bmp = Bitmap.createBitmap(W, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF0A2A21.toInt())
        val face = font(context, R.font.google_sans_flex)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create(face, Typeface.BOLD) }
        fun text(s: String, x: Float, y: Float, size: Float, color: Int) { p.textSize = size; p.color = color; c.drawText(s, x, y, p) }
        text(title, W / 2f, 90f, 52f, GOLD)
        text(sub, W / 2f, 140f, 30f, CREAM)
        // the first column (the date) is wider than the times
        val first = 250f
        val step = (W - 60f - first) / (header.size - 1)
        fun x(i: Int) = if (i == 0) 30f + first / 2f else 30f + first + step * (i - 0.5f)
        header.forEachIndexed { i, s -> text(s, x(i), 215f, 28f, GOLD) }
        rows.forEachIndexed { r, row -> row.forEachIndexed { i, s -> text(s, x(i), 270f + r * 50f, 28f, CREAM) } }
        text("Muslim You", W / 2f, height - 30f, 24f, 0x88F6F0DA.toInt())
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "times-${System.currentTimeMillis()}.png")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        send(context, out)
    }

    private fun font(context: Context, id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT

    private fun layout(text: String, paint: TextPaint, width: Int, rtl: Boolean, spacing: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(0f, spacing).setIncludePad(false).build()

    private fun render(context: Context, arabic: String, parts: List<Part>, reference: String, surahGlyph: Int?): File {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // background: deep green, a little lighter in the middle
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0xFF0C3328.toInt(), 0xFF061C16.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = RadialGradient(W / 2f, H * 0.45f, W * 0.8f, 0x331F7A5C, 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null
        // the star: two squares turned against each other, at three sizes
        p.style = Paint.Style.STROKE
        p.color = GOLD; p.alpha = 22; p.strokeWidth = 3f
        for (r in listOf(300f, 420f, 540f)) {
            for (turn in 0..1) {
                val path = Path()
                for (k in 0..3) {
                    val a = Math.toRadians(45.0 * turn + 90.0 * k + 45.0)
                    val x = W / 2f + r * cos(a).toFloat(); val y = H / 2f + r * sin(a).toFloat()
                    if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close(); c.drawPath(path, p)
            }
        }
        // the gold frame, two lines
        p.color = GOLD; p.alpha = 210; p.strokeWidth = 3f
        c.drawRoundRect(RectF(36f, 36f, W - 36f, H - 36f), 44f, 44f, p)
        p.alpha = 90; p.strokeWidth = 1.5f
        c.drawRoundRect(RectF(54f, 54f, W - 54f, H - 54f), 32f, 32f, p)
        p.style = Paint.Style.FILL

        val textW = W - 220
        // top: the surah in calligraphy
        var top = 130f
        if (surahGlyph != null) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; typeface = font(context, R.font.surah_names); textSize = 104f }
            val s = String(intArrayOf(surahGlyph, 0xE903), 0, 2)
            val l = layout(s, tp, textW, true, 1f)
            c.save(); c.translate(110f, top); l.draw(c); c.restore()
            top += l.height + 14f
        }
        // a small diamond between two lines
        fun ornament(y: Float) {
            p.color = GOLD; p.alpha = 150; p.strokeWidth = 2f
            c.drawRect(W / 2f - 180f, y, W / 2f - 28f, y + 2f, p)
            c.drawRect(W / 2f + 28f, y, W / 2f + 180f, y + 2f, p)
            val d = Path().apply { moveTo(W / 2f, y - 10f); lineTo(W / 2f + 10f, y + 1f); lineTo(W / 2f, y + 12f); lineTo(W / 2f - 10f, y + 1f); close() }
            p.alpha = 220; c.drawPath(d, p)
        }
        ornament(top + 6f)
        top += 50f

        // the ayah and the translation, shrunk together until they fit between the ornament and the footer
        val bottomLimit = H - 250f
        val avail = bottomLimit - top
        val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = font(context, R.font.digital_khatt_indopak) }
        val urduFace = font(context, R.font.mehr_nastaliq); val sansFace = font(context, R.font.google_sans_flex)
        var size = 66f
        var aL: StaticLayout; var tL: List<StaticLayout>
        while (true) {
            arabicPaint.textSize = size
            aL = layout(arabic, arabicPaint, textW, true, 0.72f)
            val ts = maxOf(24f, size * 0.56f)
            tL = parts.map { part ->
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFD7E6DD.toInt(); typeface = if (part.urdu) urduFace else sansFace
                    textSize = if (part.urdu) ts * 1.05f else ts
                }
                layout(part.text, tp, textW, part.urdu, if (part.urdu) 1.25f else 1.12f)
            }
            val total = aL.height + 40f + tL.sumOf { it.height + 26 }
            if (total <= avail || size <= 28f) break
            size -= 2f
        }
        val total = aL.height + 40f + tL.sumOf { it.height + 26 }
        var y = top + maxOf(0f, (avail - total) / 2f)
        c.save(); c.translate(110f, y); aL.draw(c); c.restore()
        y += aL.height + 40f
        tL.forEach { l ->
            c.save(); c.translate(110f, y); l.draw(c); c.restore()
            y += l.height + 26f
        }

        // footer: the reference, and the app's name
        ornament(H - 215f)
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; typeface = Typeface.create(sansFace, Typeface.BOLD); textSize = 40f }
        val rl = layout(reference, refPaint, textW, false, 1f)
        c.save(); c.translate(110f, H - 185f); rl.draw(c); c.restore()
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; alpha = 120; typeface = sansFace; textSize = 28f }
        val bl = layout("Muslim You", brandPaint, textW, false, 1f)
        c.save(); c.translate(110f, H - 125f); bl.draw(c); c.restore()

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "ayah-${System.currentTimeMillis()}.png")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return out
    }
}
