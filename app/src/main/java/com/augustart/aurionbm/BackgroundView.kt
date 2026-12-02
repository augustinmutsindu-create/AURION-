package com.augustart.aurionbm

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

class BackgroundView(ctx: Context) : View(ctx) {

    private class Fish(r: Random) {
        var x = r.nextFloat()
        val y = r.nextFloat()
        val s = 0.6f + r.nextFloat()
        val v = 0.02f + r.nextFloat() * 0.04f
        val dir = if (r.nextBoolean()) 1f else -1f
    }

    private class Cloud(r: Random) {
        var x = r.nextFloat()
        val y = r.nextFloat() * 0.85f
        val s = 0.4f + r.nextFloat() * 0.8f
        val v = 0.01f + r.nextFloat() * 0.025f
    }

    private class Leaf(r: Random) {
        val x = r.nextFloat()
        var y = r.nextFloat()
        val s = 0.6f + r.nextFloat()
        val v = 0.03f + r.nextFloat() * 0.04f
        val ph = r.nextFloat() * 6.28f
    }

    private class Pad(r: Random) {
        var x = r.nextFloat()
        var y = r.nextFloat()
        val s = 0.6f + r.nextFloat()
        val v = 0.01f + r.nextFloat() * 0.03f
        val ch = "ABXY"[r.nextInt(4)]
    }

    private val rnd = Random(7)
    private val fish = List(9) { Fish(rnd) }
    private val clouds = List(9) { Cloud(rnd) }
    private val leaves = List(16) { Leaf(rnd) }
    private val pads = List(10) { Pad(rnd) }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var sc = Style.schemes[0]
    private var animated = false
    private var kind = 0
    private var orees = true
    private var photo: Bitmap? = null
    private var t = 0f
    private var running = false
    private var lastNs = 0L

    fun setStyle(s: Style.Scheme, anim: Boolean, k: Int, photoIndex: Int, borders: Boolean) {
        sc = s
        animated = anim
        kind = k
        orees = borders
        photo = if (anim) null else loadPhoto(photoIndex)
        invalidate()
    }

    private fun loadPhoto(i: Int): Bitmap? = try {
        context.assets.open("fonds/fond_%02d.jpg".format(i + 1)).use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) {
        null
    }

    private val frame = object : Runnable {
        override fun run() {
            if (!running || !animated) {
                running = false
                return
            }
            val now = System.nanoTime()
            val dt = if (lastNs == 0L) 0.016f else ((now - lastNs) / 1_000_000_000f).coerceAtMost(0.05f)
            lastNs = now
            t += dt
            step(dt)
            invalidate()
            postOnAnimation(this)
        }
    }

    fun start() {
        if (animated && !running) {
            running = true
            lastNs = 0L
            postOnAnimation(frame)
        }
    }

    fun stop() {
        running = false
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun wrap(v: Float): Float = ((v % 1f) + 1f) % 1f

    private fun step(dt: Float) {
        for (f in fish) f.x = wrap(f.x + f.v * f.dir * dt)
        // La caméra survole les nuages : ils défilent vers la gauche
        for (c in clouds) c.x = wrap(c.x - c.v * dt)
        for (l in leaves) l.y = wrap(l.y + l.v * dt)
        for (p in pads) p.y = wrap(p.y - p.v * dt)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        c.drawColor(sc.bg)
        if (!animated) {
            photo?.let { b ->
                val s = maxOf(w / b.width, h / b.height)
                val dx = (w - b.width * s) / 2f
                val dy = (h - b.height * s) / 2f
                val m = Matrix().apply {
                    setScale(s, s)
                    postTranslate(dx, dy)
                }
                c.drawBitmap(b, m, paint)
            }
        } else {
            when (kind) {
                0 -> drawFish(c, w, h)
                1 -> drawClouds(c, w, h)
                2 -> drawNature(c, w, h)
                else -> drawPads(c, w, h)
            }
        }
        if (orees) drawOrees(c, w, h)
    }

    private fun drawFish(c: Canvas, w: Float, h: Float) {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(70, 60, 150, 220)
        c.drawRect(0f, h * 0.5f, w, h, paint)
        for (f in fish) {
            val cx = f.x * w
            val cy = h * (0.55f + f.y * 0.4f)
            val s = 26f * f.s
            paint.color = Color.argb(235, 255, 190, 80)
            c.drawOval(RectF(cx - s, cy - s * 0.5f, cx + s, cy + s * 0.5f), paint)
            val tail = Path().apply {
                moveTo(cx - f.dir * s, cy)
                lineTo(cx - f.dir * s * 1.7f, cy - s * 0.5f)
                lineTo(cx - f.dir * s * 1.7f, cy + s * 0.5f)
                close()
            }
            c.drawPath(tail, paint)
        }
    }

    private fun drawClouds(c: Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#1E5BA8"), Color.parseColor("#7FB6E6")),
            null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        for (cl in clouds) {
            val cx = cl.x * w
            val cy = cl.y * h
            val s = 90f * cl.s
            paint.color = Color.argb(200, 255, 255, 255)
            c.drawCircle(cx, cy, s, paint)
            c.drawCircle(cx - s * 0.9f, cy + s * 0.3f, s * 0.7f, paint)
            c.drawCircle(cx + s * 0.9f, cy + s * 0.35f, s * 0.75f, paint)
        }
    }

    private fun drawNature(c: Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#0F2A1D"), Color.parseColor("#2E7D4F")),
            null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.color = Color.parseColor("#3FA66B")
        val n = 28
        for (i in 0 until n) {
            val x = w * i / n
            val sway = sin(t * 1.5f + i) * 30f
            c.drawLine(x, h, x + sway, h * 0.8f, paint)
        }
        paint.style = Paint.Style.FILL
        for (l in leaves) {
            val x = l.x * w + sin(t + l.ph) * 20f
            val y = l.y * h
            paint.color = Color.argb(180, 120, 220, 150)
            c.drawOval(RectF(x - 10f * l.s, y - 5f * l.s, x + 10f * l.s, y + 5f * l.s), paint)
        }
    }

    private fun drawPads(c: Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#05080F"), Color.parseColor("#0A1A33")),
            null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = sc.gold
        }
        for (p in pads) {
            val cx = p.x * w
            val cy = p.y * h
            val r = 40f * p.s
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = sc.gold
            c.drawCircle(cx, cy, r, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(140, 30, 58, 138)
            c.drawCircle(cx, cy, r * 0.92f, paint)
            tp.textSize = 40f * p.s
            c.drawText(p.ch.toString(), cx, cy + tp.textSize / 3f, tp)
        }
    }

    private fun drawOrees(c: Canvas, w: Float, h: Float) {
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = sc.gold
        var x = 0f
        while (x < w) {
            c.drawPath(diamond(x, 18f), paint)
            c.drawPath(diamond(x, h - 38f), paint)
            x += 36f
        }
        // Battement de cœur doré, en bas
        val base = h - 22f
        val hb = Path()
        hb.moveTo(0f, base)
        var px = 0f
        while (px < w) {
            hb.lineTo(px + w * 0.10f, base)
            hb.lineTo(px + w * 0.12f, base - 16f)
            hb.lineTo(px + w * 0.14f, base + 18f)
            hb.lineTo(px + w * 0.16f, base)
            px += w * 0.2f
        }
        paint.strokeWidth = 3f
        c.drawPath(hb, paint)
    }

    private fun diamond(x: Float, y: Float): Path = Path().apply {
        moveTo(x, y - 9f)
        lineTo(x + 9f, y)
        lineTo(x, y + 9f)
        lineTo(x - 9f, y)
        close()
    }
}
