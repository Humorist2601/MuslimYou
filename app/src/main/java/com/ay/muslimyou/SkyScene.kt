package com.ay.muslimyou

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as APath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * The Home sky, drawn the way the sky viewer drew it: 60 frames of the landscape (sky, ridges, trees) from "The 25th Hour"
 * by Louis Coyle, with the mosque, sun, moon, clouds, mist, flare, stars and lake reflections drawn live on top.
 * Everything is 824 x 860 pixels (the viewer's 412 x 430 units, doubled).
 */
class SkyRenderer(private val ctx: Context) {
    companion object {
        const val W = 824
        const val H = 860
        const val NF = 60
        private const val CX = 206f
        private const val CY = 262f
        private const val RX = 192f
        private const val RY = 172f
        private const val SYNODIC = 29.530588853
    }

    /** The colour of the sky's top edge, for the status bar area above the picture. */
    @Volatile var topColor: Int = 0xFF0B1030.toInt()

    // ---------- time: the sky clock to a frame of the loop ----------
    private val anch = arrayOf(
        floatArrayOf(0f, 0f), floatArrayOf(12f, 350f), floatArrayOf(19.5f, 420f),
        floatArrayOf(37.5f, 1020f), floatArrayOf(46f, 1170f), floatArrayOf(50f, 1440f),
    )

    private fun secOf(m: Float): Float {
        for (i in 0 until anch.size - 1) {
            val a = anch[i][0]; val x = anch[i][1]; val b = anch[i + 1][0]; val y = anch[i + 1][1]
            if (m <= y) return a + (b - a) * (m - x) / (y - x)
        }
        return 50f
    }

    private fun clamp(v: Float, a: Float, b: Float) = max(a, min(b, v))
    private fun sstep(a: Float, b: Float, v: Float): Float {
        val x = clamp((v - a) / (b - a), 0f, 1f)
        return x * x * (3 - 2 * x)
    }

    private fun pathAt(p: Float) = floatArrayOf(CX - RX * cos(PI.toFloat() * p), CY - RY * sin(PI.toFloat() * p))

    // ---------- bitmaps and frames ----------
    private fun bmp() = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    private val mB = bmp(); private val m = Canvas(mB)
    private val acB = bmp(); private val ac = Canvas(acB)
    private val ccB = bmp(); private val cc = Canvas(ccB)
    private val wcB = bmp(); private val wc = Canvas(wcB)
    private val wqB = bmp(); private val wq = Canvas(wqB)
    private val ocB = bmp(); private val oc = Canvas(ocB)
    private val rcB = bmp(); private val rc = Canvas(rcB)
    private val mxB = bmp(); private val mx = Canvas(mxB)
    // four finished pictures in turn, so the one the screen may still be drawing is never the one being written
    private val outs = Array(4) { bmp() }
    private val copyP = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }
    private var outI = 0

    private val cache = object : LruCache<Int, Bitmap>(16) {}
    private fun load(layer: Char, i: Int): Bitmap {
        val key = layer.code * 100 + i
        cache.get(key)?.let { return it }
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val b = ctx.assets.open("sky/$layer${"%02d".format(i)}.webp").use { BitmapFactory.decodeStream(it, null, opts) }
            ?: Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        cache.put(key, b)
        return b
    }

    private val bp = Paint(Paint.FILTER_BITMAP_FLAG)
    private fun blit(c: Canvas, layer: Char, i: Int, alpha: Float) {
        bp.alpha = (alpha * 255).toInt().coerceIn(0, 255)
        bp.xfermode = null
        c.drawBitmap(load(layer, i), 0f, 0f, bp)
    }

    /** How much of the loop's first (night) frame is laid over the last stretch of the day, so midnight has no jump. */
    private var wrapW = 0f

    private fun blend(c: Canvas, layer: Char, i0: Int, i1: Int, fr: Float) {
        blit(c, layer, i0, 1f)
        if (fr > 0.002f) blit(c, layer, i1, fr)
        if (wrapW > 0.002f) blit(c, layer, 0, wrapW)
    }

    private fun argb(r: Int, g: Int, b: Int, a: Float) =
        AColor.argb((a * 255).toInt().coerceIn(0, 255), r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    private fun rgbOf(c: Int) = intArrayOf((c shr 16) and 255, (c shr 8) and 255, c and 255)

    // ---------- stars from the original sky, found once per frame so they can twinkle ----------
    private val det = HashMap<Int, IntArray>()
    private fun detect(i: Int): IntArray {
        det[i]?.let { return it }
        val w = W; val h = 420
        val px = IntArray(w * h)
        load('A', i).getPixels(px, 0, w, 0, 0, w, h)
        fun lum(x: Int, y: Int): Float {
            val c = px[y * w + x]
            return ((c shr 16) and 255) * .3f + ((c shr 8) and 255) * .59f + (c and 255) * .11f
        }
        val out = ArrayList<Int>()
        loop@ for (y in 5 until h - 5) for (x in 5 until w - 5) {
            val v = lum(x, y)
            if (v < 85f) continue
            val av = (lum(x - 4, y) + lum(x + 4, y) + lum(x, y - 4) + lum(x, y + 4)) / 4f
            if (v - av < 26f) continue
            if (v < lum(x - 1, y) || v < lum(x + 1, y) || v < lum(x, y - 1) || v < lum(x, y + 1)) continue
            val a = px[y * w + x - 4]; val b = px[y * w + x + 4]; val c = px[(y - 4) * w + x]; val d = px[(y + 4) * w + x]
            fun ch(s: Int) = ((((a shr s) and 255) + ((b shr s) and 255) + ((c shr s) and 255) + ((d shr s) and 255)) / 4)
            out.add(x); out.add(y); out.add(AColor.rgb(ch(16), ch(8), ch(0)))
            if (out.size > 1260) break@loop
        }
        return out.toIntArray().also { det[i] = it }
    }

    // ---------- the mosque ----------
    private fun onion(cx: Float, b: Float, r: Float, h: Float) =
        "M${cx - r} ${b}C${cx - r * 1.25f} ${b - h * .28f} ${cx - r * .45f} ${b - h * .55f} $cx ${b - h}C${cx + r * .45f} ${b - h * .55f} ${cx + r * 1.25f} ${b - h * .28f} ${cx + r} ${b}Z"

    private fun hemi(cx: Float, b: Float, r: Float, h: Float) = "M${cx - r} ${b}A$r $h 0 0 1 ${cx + r} ${b}Z"
    private fun arch(cx: Float, b: Float, hw: Float, top: Float) =
        "M${cx - hw} ${b}V${top + hw * 1.2f}Q${cx - hw} ${top + hw * .3f} $cx ${top}Q${cx + hw} ${top + hw * .3f} ${cx + hw} ${top + hw * 1.2f}V${b}Z"

    private fun crescent(x: Float, y: Float, r: Float) = "M$x ${y - r}A$r $r 0 1 0 $x ${y + r}A${r * .72f} $r 0 1 1 $x ${y - r}Z"
    private fun rect(x: Float, y: Float, w: Float, h: Float) = "M$x ${y}h${w}v${h}h${-w}Z"
    private fun toPath(d: String): APath = PathParser().parsePathString(d).toPath().asAndroidPath()

    /** The two small open pavilions (thin posts under a little dome), left and right, which lean a touch in the wind. */
    private val posts: List<List<APath>> = listOf(-1f, 1f).map { sx ->
        listOf(rect(sx * 74 - 7, -54f, 2f, 14f), rect(sx * 74 + 5, -54f, 2f, 14f), hemi(sx * 74, -60f, 9f, 10f)).map { toPath(it) }
    }
    private fun sway(rt: Double, side: Int): Float {
        val ph = side * 2.1
        return (-.09 * (.7 * sin(rt * .9 + ph) + .3 * sin(rt * 2.1 + ph * 1.7))).toFloat()
    }
    /** Skewed about the posts' base (y = -54 in the mosque's own coordinates). */
    private fun drawPosts(c: Canvas, rt: Double, paintFor: () -> Paint) {
        for ((i, parts) in posts.withIndex()) {
            c.save(); c.translate(0f, -54f); c.skew(sway(rt, i), 0f); c.translate(0f, 54f)
            for (p in parts) c.drawPath(p, paintFor())
            c.restore()
        }
    }

    private val sil: List<APath> = run {
        val d = ArrayList<String>()
        d.add(rect(-72f, -54f, 144f, 56f))
        d.add(rect(-22f, -80f, 44f, 28f)); d.add(onion(0f, -80f, 32f, 58f)); d.add(rect(-1f, -150f, 2f, 16f)); d.add(crescent(0f, -155f, 5f))
        for (sx in listOf(-1f, 1f)) {
            d.add(hemi(sx * 47, -54f, 23f, 22f)); d.add(rect(sx * 47 - 1, -80f, 2f, 8f))
            val x = sx * 102
            d.add("M${x - 6} 0L${x - 3.4f} -118L${x + 3.4f} -118L${x + 6} 0Z")
            d.add(rect(x - 8, -122f, 16f, 4f)); d.add(rect(x - 4.5f, -134f, 9f, 12f)); d.add(onion(x, -134f, 6f, 15f))
            d.add(rect(x - .9f, -158f, 1.8f, 10f)); d.add(crescent(x, -162f, 4f))
            d.add(rect(x - 7.5f, -92f, 15f, 3.5f))
        }
        d.map { toPath(it) }
    }
    private val win: List<APath> = run {
        val d = ArrayList<String>()
        for (x in listOf(-58f, -44f, -30f, 30f, 44f, 58f)) d.add(arch(x, -12f, 4f, -40f))
        d.add(arch(0f, -6f, 12f, -46f))
        for (x in listOf(-9f, 0f, 9f)) d.add(arch(x, -56f, 3f, -72f))
        d.map { toPath(it) }
    }

    // ---------- soft mist texture (wraps left to right) ----------
    private val mist: Bitmap = run {
        val w = 1024; val h = 128
        var s = 11L
        fun rnd(): Double { s = (s * 1664525L + 1013904223L) and 0xFFFFFFFFL; return s / 4294967296.0 }
        class Wave(val fx: Int, val fy: Int, val ph: Double, val py: Double, val a: Double, val w: Double)
        val waves = (0 until 7).map { j ->
            val fx = 2 + j * 2 + (rnd() * 2).toInt(); val fy = 1 + (j % 3)
            val ph = rnd() * 6.283; val py = rnd() * 6.283
            Wave(fx, fy, ph, py, .55 / (1 + j * .35), rnd() * 2 + 1)
        }
        val px = IntArray(w * h)
        for (y in 0 until h) {
            val env = sin(PI * (y + .5) / h).pow(1.4)
            for (x in 0 until w) {
                var v = 0.0
                for (q in waves) v += q.a * sin(6.2832 * q.fx * x / w + q.ph + q.w * sin(6.2832 * q.fy * y / h + q.py))
                val a = ((v + .35) * .9).coerceIn(0.0, 1.0)
                val al = a.pow(1.5) * env
                px[y * w + x] = ((al * 255).toInt().coerceIn(0, 255) shl 24) or 0xFFFFFF
            }
        }
        Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    // ---------- clouds and moving things ----------
    private val clouds = arrayOf(
        floatArrayOf(40f, 92f, 1.0f, 1f, .95f), floatArrayOf(250f, 150f, 1.4f, 2f, .75f), floatArrayOf(120f, 210f, .9f, 1f, .6f),
        floatArrayOf(330f, 58f, .7f, 2f, .85f), floatArrayOf(-40f, 182f, 1.2f, 1f, .55f),
    )
    private val blobs = arrayOf(
        floatArrayOf(-45f, 6f, 34f, 12f), floatArrayOf(-20f, -2f, 38f, 15f), floatArrayOf(10f, -6f, 42f, 17f),
        floatArrayOf(40f, 0f, 36f, 14f), floatArrayOf(62f, 7f, 26f, 9f), floatArrayOf(0f, 9f, 64f, 10f),
    )

    private class Meteor(val b: Double, val x0: Float, val y0: Float, val dx: Float, val dy: Float, val life: Float)
    private val meteors = ArrayList<Meteor>()
    private var nextMeteor = 0.0
    private val mistOffs = floatArrayOf(0f, 300f, 700f)
    private var cloudOff = 0f
    private var lastRt = 0.0

    private val add = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun paint(color: Int = 0, xf: PorterDuffXfermode? = null): Paint = fillP.apply {
        reset(); isAntiAlias = true; style = Paint.Style.FILL
        // A colour of 0 means "the shader decides". A paint's own alpha multiplies its shader, so it must stay opaque then,
        // otherwise every gradient drawn this way (water, clouds, moon glow, the mosque's reflection fade) vanishes.
        this.color = if (color == 0) AColor.BLACK else color
        xfermode = xf
    }

    // ---------- moon with its real phase and face ----------
    private fun moon(c: Canvas, x: Float, y: Float, r: Float, age: Float, a: Float, gm: Float) {
        val th = 2 * PI * age / SYNODIC
        val waxing = th < PI
        val ang = if (waxing) th else 2 * PI - th
        val k = cos(ang).toFloat()
        c.save()
        c.translate(x, y)
        val gl = paint(); gl.shader = RadialGradient(
            0f, 0f, r * 5, intArrayOf(argb(190, 208, 255, .30f * a * gm), argb(170, 190, 245, .10f * a * gm), argb(170, 190, 245, 0f)),
            floatArrayOf(.16f, .35f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawCircle(0f, 0f, r * 5, gl)
        if (!waxing) c.scale(-1f, 1f)
        val es = paint(); es.shader = RadialGradient(
            -r * .3f, -r * .3f, r * 1.3f, argb(120, 135, 175, .30f * a), argb(70, 82, 125, .30f * a), Shader.TileMode.CLAMP,
        )
        c.drawCircle(0f, 0f, r, es)
        // the lit part
        val lit = APath()
        lit.arcTo(RectF(-r, -r, r, r), -90f, 180f)
        val rx = max(.01f, r * abs(k))
        lit.arcTo(RectF(-rx, -r, rx, r), 90f, if (k > 0f) -180f else 180f)
        lit.close()
        c.save()
        c.clipPath(lit)
        if (!waxing) c.scale(-1f, 1f)
        val lg = paint(); lg.shader = RadialGradient(
            -r * .2f, -r * .2f, r * 1.25f,
            intArrayOf(argb(250, 248, 236, a), argb(232, 229, 214, a), argb(196, 196, 192, a)),
            floatArrayOf(0f, .75f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawRect(-r, -r, r, r, lg)
        fun sea(mx: Float, my: Float, rx2: Float, ry2: Float, rot: Float, al: Float) {
            c.save()
            c.translate(mx * r, my * r); c.rotate(rot * 57.2958f); c.scale(1f, ry2 / rx2)
            val p = paint(); p.shader = RadialGradient(
                0f, 0f, rx2 * r, intArrayOf(argb(96, 102, 122, al * a), argb(100, 106, 126, al * .8f * a), argb(100, 106, 126, 0f)),
                floatArrayOf(0f, .65f, 1f), Shader.TileMode.CLAMP,
            )
            c.drawCircle(0f, 0f, rx2 * r, p)
            c.restore()
        }
        sea(-.58f, -.02f, .42f, .40f, 0f, .5f)
        sea(-.28f, -.42f, .30f, .26f, 0f, .62f)
        sea(.10f, -.40f, .17f, .15f, 0f, .6f)
        sea(.30f, -.10f, .22f, .16f, .3f, .6f)
        sea(.52f, .22f, .14f, .11f, .5f, .5f)
        sea(.66f, -.30f, .09f, .065f, 0f, .65f)
        sea(-.16f, .34f, .20f, .13f, 0f, .5f)
        sea(-.56f, .36f, .10f, .10f, 0f, .5f)
        sea(-.02f, 0f, .12f, .1f, 0f, .4f)
        fun spot(mx: Float, my: Float, rr: Float, al: Float) {
            val p = paint(); p.shader = RadialGradient(
                mx * r, my * r, rr * r, argb(255, 255, 250, al * a), argb(255, 255, 250, 0f), Shader.TileMode.CLAMP,
            )
            c.drawCircle(mx * r, my * r, rr * r, p)
        }
        val ray = paint(argb(255, 255, 250, .22f * a)); ray.style = Paint.Style.STROKE; ray.strokeWidth = max(.3f, r * .025f)
        for (i in 0 until 9) {
            val an = -1.2f + i * .3f
            val len = r * .7f * (.7f + (i % 3) * .15f)
            c.drawLine(-.1f * r, .72f * r, -.1f * r + cos(an + PI.toFloat()) * len, .72f * r + sin(an + PI.toFloat()) * len, ray)
        }
        spot(-.1f, .72f, .16f, .95f); spot(-.34f, -.14f, .11f, .8f); spot(-.62f, -.04f, .08f, .7f); spot(-.24f, -.12f, .07f, .55f)
        for ((cx2, cy2, cr) in listOf(
            Triple(.4f, .5f, .07f), Triple(-.3f, .62f, .06f), Triple(.05f, -.7f, .05f), Triple(.58f, .55f, .05f), Triple(-.8f, .2f, .05f),
        )) {
            c.drawCircle(cx2 * r, cy2 * r, cr * r, paint(argb(120, 126, 142, .35f * a)))
            val rim = paint(argb(255, 255, 250, .3f * a)); rim.style = Paint.Style.STROKE; rim.strokeWidth = r * .03f
            c.drawArc(RectF((cx2 - cr) * r, (cy2 - cr) * r, (cx2 + cr) * r, (cy2 + cr) * r), 162f, 180f, false, rim)
        }
        val ld = paint(); ld.shader = RadialGradient(
            0f, 0f, r * 1.02f, intArrayOf(argb(60, 66, 90, 0f), argb(60, 66, 90, 0f), argb(60, 66, 90, .35f * a)),
            floatArrayOf(0f, .69f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawRect(-r, -r, r, r, ld)
        c.restore()
        c.restore()
    }

    // ---------- one frame ----------
    /** [t] is the sky clock (0 to 1440; sunrise 420, sunset 1020), [rt] real seconds, [age] the moon's age in days. */
    fun render(t0: Float, rt: Double, age: Float): Bitmap {
        val t = ((t0 % 1440f) + 1440f) % 1440f
        val dt = if (lastRt == 0.0) 0f else min(.1, rt - lastRt).toFloat()
        lastRt = rt
        for (i in 0 until 3) mistOffs[i] = (mistOffs[i] + dt * floatArrayOf(7f, 12f, 18f)[i] + 1648f) % 1648f
        cloudOff += dt * 2f

        val sec = secOf(t)
        val fp = max(0f, sec - .5f) % 60f
        wrapW = sstep(1330f, 1440f, t)
        val i0 = fp.toInt() % NF
        val i1 = (i0 + 1) % NF
        val fr = fp - fp.toInt()
        val dayish = t > 345f && t < 1110f
        val night = !dayish
        val day = t >= 420f && t < 1020f
        val lf = if (t >= 720f) sstep(1040f, 1110f, t) else 1f - sstep(340f, 420f, t)

        // 1 the sky, and the original's stars made to twinkle
        m.drawColor(0, PorterDuff.Mode.CLEAR)
        blend(m, 'A', i0, i1, fr)
        val nf = if (t >= 720f) sstep(1040f, 1160f, t) else 1f - sstep(330f, 450f, t)
        if (nf > .01f) {
            val d = detect(if (fr > .5f) i1 else i0)
            val sp = paint()
            var i = 0
            while (i < d.size) {
                val x = d[i]; val y = d[i + 1]
                val speed = 1.6 + 1.3 * sin(x * .045 + y * .031)
                val tw = .5 + .5 * sin(rt * speed + x * .07 + y * .11)
                val dim = (nf * (1 - (.3 + .7 * tw)) * .85).toFloat()
                if (dim >= .02f) {
                    sp.color = d[i + 2]; sp.alpha = (dim * 255).toInt().coerceIn(0, 255)
                    m.drawCircle(x.toFloat(), y.toFloat(), 2.3f, sp)
                }
                i += 3
            }
        }
        ac.drawColor(0, PorterDuff.Mode.CLEAR)
        ac.drawBitmap(mB, 0f, 0f, null)
        fun px(x: Int, y: Int) = rgbOf(mB.getPixel(x * 2, y * 2))
        val g = px(110, 268); val h = px(300, 232); val sk = px(206, 200); val dk = px(206, 60)

        // 2 clouds
        cc.drawColor(0, PorterDuff.Mode.CLEAR)
        run {
            val base = if (dayish) IntArray(3) { (255 * .62f + h[it] * .38f).toInt() } else intArrayOf(150, 165, 215)
            val a0 = if (dayish) .19f else .085f
            val span = 700f
            cc.save(); cc.scale(2f, 2f)
            for (cl in clouds) {
                val cxp = ((cl[0] + cl[3] * cloudOff) % span + span) % span - 130f
                for (b in blobs) {
                    val x = cxp + b[0] * cl[2]
                    val y = cl[1] + b[1] * cl[2] + sin(cloudOff * .15f + cl[0]) * 3f
                    val rx = b[2] * cl[2]; val ry = b[3] * cl[2]
                    val p = paint(); p.shader = RadialGradient(
                        0f, 0f, rx, argb(base[0], base[1], base[2], a0 * cl[4]), argb(base[0], base[1], base[2], 0f), Shader.TileMode.CLAMP,
                    )
                    cc.save(); cc.translate(x, y); cc.scale(1f, ry / rx)
                    cc.drawCircle(0f, 0f, rx, p)
                    cc.restore()
                }
            }
            cc.restore()
        }
        m.drawBitmap(ccB, 0f, 0f, null)

        // 3 the dotted path, moon, sun and shooting stars, all behind the mountains
        m.save(); m.scale(2f, 2f)
        val pathP = paint(argb(255, 255, 255, .4f)); pathP.style = Paint.Style.STROKE; pathP.strokeWidth = 2.2f
        pathP.strokeCap = Paint.Cap.ROUND; pathP.pathEffect = DashPathEffect(floatArrayOf(.1f, 9f), 0f)
        val arc = APath(); arc.addArc(RectF(CX - RX, CY - RY, CX + RX, CY + RY), 180f, 180f)
        m.drawPath(arc, pathP)
        val rise = 420f + age / SYNODIC.toFloat() * 1440f
        val pm = (((t - rise) % 1440f) + 1440f) % 1440f / 720f
        var moonAt: FloatArray? = null
        var sunAt: FloatArray? = null
        if (pm < 1f) {
            val (mx2, my2) = pathAt(pm).let { it[0] to it[1] }
            // fades with the daylight and in and out at the horizon, so it never pops or glares against a bright sky
            val a = (.35f + .65f * nf) * sstep(0f, .12f, min(pm, 1f - pm))
            try {
                moon(m, mx2, my2, 11f, age, a, .4f + .8f * nf)
            } catch (e: Throwable) {
                SkyDebug.error = "moon: ${e.javaClass.simpleName} ${e.message}"
                m.drawCircle(mx2, my2, 11f, paint(argb(244, 242, 230, a)))
            }
            moonAt = floatArrayOf(mx2, my2, a, pm)
        }
        if (day) {
            val p = (t - 420f) / 600f
            val s = pathAt(p)
            val low = max(0f, 1f - min(p, 1f - p) * 5f)
            val gr = 110f + low * 70f
            val gp = paint(); gp.shader = RadialGradient(
                s[0], s[1], gr,
                intArrayOf(
                    argb(255, (200 - low * 70).toInt(), (130 - low * 70).toInt(), .55f + low * .25f),
                    argb(255, (170 - low * 60).toInt(), (110 - low * 60).toInt(), .18f + low * .14f),
                    argb(255, 170, 110, 0f),
                ),
                floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP,
            )
            m.drawCircle(s[0], s[1], gr, gp)
            for ((rr, al) in listOf(44f to .10f, 30f to .16f)) {
                m.drawCircle(s[0], s[1], rr, paint(argb(255, (240 - low * 70).toInt(), (220 - low * 110).toInt(), al)))
            }
            val halo = paint(); halo.shader = RadialGradient(
                s[0], s[1], 24f, argb(255, 230, 180, .8f), argb(255, 230, 180, 0f), Shader.TileMode.CLAMP,
            )
            m.drawCircle(s[0], s[1], 24f, halo)
            m.drawCircle(s[0], s[1], 11f, paint(AColor.rgb(255, (253 - low * 52).toInt(), (242 - low * 104).toInt())))
            sunAt = floatArrayOf(s[0], s[1], low, p)
        }
        // shooting stars, now and then at night
        if (night) {
            if (rt > nextMeteor) {
                meteors.add(Meteor(rt, 40f + Random.nextFloat() * 340f, 20f + Random.nextFloat() * 90f, -(60f + Random.nextFloat() * 80f), 25f + Random.nextFloat() * 45f, 1.3f))
                nextMeteor = rt + 4 + Random.nextFloat() * 9
            }
        }
        val iter = meteors.iterator()
        while (iter.hasNext()) {
            val mt = iter.next()
            val u = ((rt - mt.b) / mt.life).toFloat()
            if (u > 1f || !night) { iter.remove(); continue }
            val hx = mt.x0 + mt.dx * u; val hy = mt.y0 + mt.dy * u
            val tx = hx - mt.dx * .28f; val ty = hy - mt.dy * .28f
            val al = sin(PI.toFloat() * u)
            val lp = paint(); lp.style = Paint.Style.STROKE; lp.strokeWidth = 1.8f; lp.strokeCap = Paint.Cap.ROUND
            lp.shader = LinearGradient(tx, ty, hx, hy, argb(255, 255, 255, 0f), argb(255, 255, 255, .95f * al), Shader.TileMode.CLAMP)
            m.drawLine(tx, ty, hx, hy, lp)
            m.drawCircle(hx, hy, 1.8f, paint(argb(255, 255, 255, al)))
        }
        m.restore()

        val moonPos = moonAt
        val sunPos = sunAt

        // 4 the ridges
        blend(m, 'B', i0, i1, fr)

        // mist: thin, drifting across the whole landscape, thicker at dawn and dusk
        val bump = exp(-((t - 390f) / 80f).pow(2)) + exp(-((t - 1040f) / 90f).pow(2))
        val mistAmt = (.1f + .3f * min(1f, bump)) * (if (dayish) 1f else .6f)
        val mtint = if (dayish) AColor.rgb((255 * .55f + h[0] * .45f).toInt(), (255 * .55f + h[1] * .45f).toInt(), (255 * .55f + h[2] * .45f).toInt())
        else AColor.rgb(170, 180, 225)
        val mp = Paint(Paint.FILTER_BITMAP_FLAG)
        fun drawMist(c: Canvas, band: Int, y0: Float, y1: Float, al: Float) {
            mx.drawColor(0, PorterDuff.Mode.CLEAR)
            mp.alpha = (min(1f, al * mistAmt) * 255).toInt()
            val off = mistOffs[band] % 1648f
            val ww = 1648f
            mx.drawBitmap(mist, null, RectF(-off, y0, ww - off, y1), mp)
            mx.drawBitmap(mist, null, RectF(ww - off, y0, 2 * ww - off, y1), mp)
            mx.drawColor(mtint, PorterDuff.Mode.SRC_ATOP)
            c.drawBitmap(mxB, 0f, 0f, null)
        }
        drawMist(m, 0, 420f, 545f, .5f)

        // 5 the lake: mirrored scenery, glitter, ripples and the mosque's reflection
        val sc = .575f; val mxX = 206f; val my = 283.5f; val sh = 287.5f; val kk = .55f
        val fillC = IntArray(3) { (g[it] * .5f * .72f + h[it] * .28f).toInt() }
        val wlow = IntArray(3) { (dk[it] * .7f + sk[it] * .3f).toInt() }
        val rcol = IntArray(3) { (fillC[it] * .65f + dk[it] * .35f).toInt() }
        wc.drawColor(0, PorterDuff.Mode.CLEAR)
        run {
            val wg = paint(); wg.shader = LinearGradient(0f, 570f, 0f, 705f, AColor.rgb(h[0], h[1], h[2]), AColor.rgb(wlow[0], wlow[1], wlow[2]), Shader.TileMode.CLAMP)
            wc.drawRect(190f, 570f, 690f, 705f, wg)
            val wy0 = 576; val wy1 = 690; val sk1 = 574f; val k = .3f
            wc.save()
            wc.clipRect(190f, wy0.toFloat(), 690f, wy1.toFloat())
            val rowP = Paint(Paint.FILTER_BITMAP_FLAG)
            var yy = wy0
            while (yy < wy1) {
                val s = sk1 - (yy - wy0) / k
                val dx = (sin(yy * .11 + rt * 3) * 2.4).toFloat()
                val f = (yy - wy0).toFloat() / (wy1 - wy0)
                val src = Rect(0, s.toInt().coerceIn(0, H - 8), W, (s + 2 / k).toInt().coerceIn(1, H))
                if (src.bottom <= src.top) src.bottom = src.top + 1
                val dst = RectF(dx, yy.toFloat(), W + dx, yy + 2f)
                rowP.alpha = (clamp(.82f * (1 - f * .5f), 0f, 1f) * 255).toInt()
                wc.drawBitmap(acB, src, dst, rowP)
                rowP.alpha = (clamp(.5f * (1 - f * .6f), 0f, 1f) * 255).toInt()
                wc.drawBitmap(ccB, src, dst, rowP)
                yy += 2
            }
            wc.drawRect(190f, wy0.toFloat(), 690f, wy1.toFloat(), paint(argb(wlow[0], wlow[1], wlow[2], .16f)))
            // glitter of the sun or moon, whenever it is up
            fun glit(px0: Float, alt: Float, warm: Boolean) {
                val x = 437f + (px0 - 437f) * .45f
                val a = clamp(alt, 0f, 1f)
                if (a <= .01f) return
                val cr = if (warm) 255 else 215; val cg = if (warm) 228 else 225; val cb = if (warm) 170 else 255
                wc.save()
                wc.translate(x, 596f); wc.scale(1f, .7f)
                val gp = paint(0, add); gp.shader = RadialGradient(0f, 0f, 70f, argb(cr, cg, cb, .30f * a), argb(cr, cg, cb, 0f), Shader.TileMode.CLAMP)
                wc.drawCircle(0f, 0f, 70f, gp)
                wc.restore()
                for (j in 0 until 22) {
                    val y2 = 582f + j * 4.6f
                    val sp = 4f + j * 1.1f
                    val shv = (.5 + .5 * sin(rt * (3 + (j % 5)) + j * 2.3)).toFloat()
                    val w = (5 + ((j * 37) % 17)) * (1 - j / 30f)
                    val gx = x + (sin(j * 1.9 + rt * .7) * sp * .6).toFloat() - w / 2
                    wc.drawRect(gx, y2, gx + w, y2 + 1.8f, paint(argb(cr, cg, cb, (.62f * a) * shv * (1 - j / 26f)), add))
                }
            }
            // ripples drifting on the water
            for (j in 0 until 16) {
                val y2 = 582f + j * 6.5f
                val ph = rt * (.25 + (j % 4) * .08) + j * 1.7
                val x2 = ((ph * 60 + j * 97) % 520).toFloat() + 170f
                val w = 30f + (j * 53) % 50
                val a = (.05 * (.5 + .5 * sin(rt * .9 + j))).toFloat()
                wc.drawRect(x2, y2, x2 + w, y2 + 1.4f, paint(argb(255, 255, 255, a), add))
            }
            if (sunPos != null) glit(sunPos[0] * 2, .35f + .65f * sstep(0f, .18f, sin(PI.toFloat() * sunPos[3])), true)
            if (moonPos != null && sunPos == null) glit(moonPos[0] * 2, (.25f + .75f * sstep(0f, .18f, sin(PI.toFloat() * moonPos[3]))) * moonPos[2], false)
            else if (moonPos != null) glit(moonPos[0] * 2, .5f * moonPos[2] * sstep(0f, .18f, sin(PI.toFloat() * moonPos[3])), false)
            wc.restore()
        }

        // the mosque, and its reflection
        oc.drawColor(0, PorterDuff.Mode.CLEAR)
        oc.save(); oc.translate(mxX * 2, my * 2); oc.scale(2 * sc, 2 * sc)
        val silP = paint(AColor.rgb(fillC[0], fillC[1], fillC[2]))
        for (p in sil) oc.drawPath(p, silP)
        drawPosts(oc, rt) { silP }
        oc.restore()
        val tintP = paint(0, PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP))
        tintP.shader = LinearGradient(0f, (my - 175 * sc) * 2, 0f, (my - 40 * sc) * 2, argb(h[0], h[1], h[2], .6f), argb(h[0], h[1], h[2], 0f), Shader.TileMode.CLAMP)
        oc.drawRect(0f, 0f, W.toFloat(), H.toFloat(), tintP)
        oc.save(); oc.translate(mxX * 2, my * 2); oc.scale(2 * sc, 2 * sc)
        val dayWin = paint(argb(h[0], h[1], h[2], .4f * .45f * (1 - lf)))
        for (p in win) oc.drawPath(p, dayWin)
        val lampP = paint(argb(255, 207, 115, .95f * lf))
        for (p in win) oc.drawPath(p, lampP)
        oc.restore()

        rc.drawColor(0, PorterDuff.Mode.CLEAR)
        rc.save(); rc.translate(mxX * 2, sh * 2); rc.scale(2 * sc, -2 * sc * kk)
        for (p in sil) rc.drawPath(p, paint(AColor.rgb(rcol[0], rcol[1], rcol[2])))
        drawPosts(rc, rt) { paint(AColor.rgb(rcol[0], rcol[1], rcol[2])) }
        for (p in win) rc.drawPath(p, paint(argb(h[0], h[1], h[2], .5f * .4f * (1 - lf))))
        for (p in win) rc.drawPath(p, paint(argb(255, 207, 115, .9f * lf)))
        rc.restore()
        val fadeP = paint(0, PorterDuffXfermode(PorterDuff.Mode.DST_IN))
        fadeP.shader = LinearGradient(0f, sh * 2, 0f, (sh + 46) * 2, argb(0, 0, 0, .85f), argb(0, 0, 0, 0f), Shader.TileMode.CLAMP)
        rc.drawRect(0f, 0f, W.toFloat(), H.toFloat(), fadeP)

        run {
            val sp = Paint(Paint.FILTER_BITMAP_FLAG)
            var y = (sh * 2).toInt()
            while (y < 706) {
                val dx = (sin(y * .11 + rt * 3) * 2.4).toFloat()
                wc.drawBitmap(rcB, Rect(0, y, W, y + 3), RectF(dx, y.toFloat(), W + dx, y + 3f), sp)
                y += 3
            }
            val fm = paint(0, PorterDuffXfermode(PorterDuff.Mode.DST_OUT))
            fm.shader = LinearGradient(0f, 668f, 0f, 706f, argb(0, 0, 0, 0f), argb(0, 0, 0, 1f), Shader.TileMode.CLAMP)
            wc.drawRect(0f, 668f, W.toFloat(), 708f, fm)
        }

        // the water only inside the lake's hole in the ridges
        wq.drawColor(0, PorterDuff.Mode.CLEAR)
        wq.drawBitmap(wcB, 0f, 0f, null)
        val cut = Paint(); cut.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        wq.drawBitmap(load('B', i0), 0f, 0f, cut)
        m.drawBitmap(wqB, 0f, 0f, null)
        m.drawBitmap(ocB, 0f, 0f, null)

        // the ridges in front of the mosque, then the water patch under it
        blend(m, 'F', i0, i1, fr)
        m.save()
        val patch = APath()
        patch.moveTo(262f, 602f); patch.quadTo(292f, 580f, 336f, 576f); patch.lineTo(490f, 576f); patch.quadTo(534f, 580f, 562f, 602f)
        patch.lineTo(562f, 640f); patch.lineTo(262f, 640f); patch.close()
        m.clipPath(patch)
        m.drawBitmap(wcB, 0f, 0f, null)
        m.restore()

        // mist in front, then the foreground trees
        drawMist(m, 1, 505f, 650f, .62f)
        drawMist(m, 2, 575f, 700f, .7f)
        blend(m, 'T', i0, i1, fr)
        // the artwork's layers fade out near the bottom; carry the last solid row down so no faint line shows
        run {
            val row = Bitmap.createBitmap(mB, 0, 742, W, 1)
            m.drawBitmap(row, Rect(0, 0, W, 1), Rect(0, 743, W, H), null)
            row.recycle()
        }

        // the sun's lens flare, only around midday
        sunPos?.let { s ->
            val p = s[3]
            val fa = sstep(.3f, .42f, p) * (1 - sstep(.58f, .7f, p)) * .8f
            if (fa > .01f) {
                val vx = 206f - s[0]; val vy = 225f - s[1]
                m.save(); m.scale(2f, 2f)
                for ((k, r, a, hx) in listOf(
                    floatArrayOf(.25f, 3f, .14f, 0f), floatArrayOf(.45f, 9f, .11f, 1f), floatArrayOf(.62f, 5f, .10f, 0f),
                    floatArrayOf(.78f, 14f, .08f, 1f), floatArrayOf(.92f, 7f, .09f, 1f),
                )) {
                    val x = s[0] + vx * k; val y = s[1] + vy * k
                    val fp2 = paint(argb(255, 236, 205, a * fa), add)
                    if (hx > 0f) {
                        val hp = APath()
                        for (i in 0 until 6) {
                            val an = .3f + i * PI.toFloat() / 3f
                            val px2 = x + r * cos(an); val py2 = y + r * sin(an)
                            if (i == 0) hp.moveTo(px2, py2) else hp.lineTo(px2, py2)
                        }
                        hp.close(); m.drawPath(hp, fp2)
                    } else m.drawCircle(x, y, r, fp2)
                }
                m.restore()
            }
        }

        var tr = 0; var tg = 0; var tb = 0
        for (i in 0 until 16) {
            val c = mB.getPixel(26 + i * 50, 3)
            tr += (c shr 16) and 255; tg += (c shr 8) and 255; tb += c and 255
        }
        topColor = AColor.rgb(tr / 16, tg / 16, tb / 16)

        outI = (outI + 1) % outs.size
        val out = outs[outI]
        // copied over in one step (SRC), never cleared first: a moment of empty picture would show as a flash
        Canvas(out).drawBitmap(mB, 0f, 0f, copyP)
        return out
    }
}

/** The last problem the sky drawing ran into, shown in the sky test bar. */
object SkyDebug {
    @Volatile var error: String? = null
}
