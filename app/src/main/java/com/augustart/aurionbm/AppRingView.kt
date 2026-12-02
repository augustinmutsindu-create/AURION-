package com.augustart.aurionbm

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Applications disposées en arc ; un glissement vertical fait tourner l'arc.
class AppRingView(ctx: Context) : View(ctx) {

    private data class Hit(val app: AppInfo, val x: Float, val y: Float)

    private var apps: List<AppInfo> = emptyList()
    var onPick: ((AppInfo) -> Unit)? = null
    private var sc = Style.schemes[0]
    private var rot = 0f
    private var lastY = 0f
    private var downY = 0f
    private var moved = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stepDeg = 24f

    fun setScheme(s: Style.Scheme) {
        sc = s
        invalidate()
    }

    fun setApps(list: List<AppInfo>) {
        apps = list
        rot = 0f
        invalidate()
    }

    private fun dpf(v: Float): Float = v * resources.displayMetrics.density

    private fun norm(a: Float): Float = ((a % 360f) + 360f) % 360f

    private fun positions(): List<Hit> {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w * 1.05f
        val cy = h * 0.5f
        val rad = w * 0.85f
        val out = ArrayList<Hit>()
        apps.forEachIndexed { i, app ->
            val a = norm(180f + rot + i * stepDeg)
            if (a < 120f || a > 240f) return@forEachIndexed
            val rr = Math.toRadians(a.toDouble())
            out.add(Hit(app, cx + rad * cos(rr).toFloat(), cy + rad * sin(rr).toFloat()))
        }
        return out
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val size = dpf(54f)
        for (hit in positions()) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dpf(2f)
            paint.color = sc.gold
            c.drawCircle(hit.x, hit.y, size / 2f + dpf(4f), paint)
            paint.style = Paint.Style.FILL
            paint.color = sc.fill
            c.drawCircle(hit.x, hit.y, size / 2f, paint)
            val half = size * 0.4f
            hit.app.icon.setBounds(
                (hit.x - half).toInt(), (hit.y - half).toInt(),
                (hit.x + half).toInt(), (hit.y + half).toInt()
            )
            hit.app.icon.draw(c)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastY = e.y
                downY = e.y
                moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = e.y - lastY
                lastY = e.y
                if (abs(e.y - downY) > dpf(8f)) moved = true
                rot += dy * 0.12f
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    val hit = positions().minByOrNull { hypot(it.x - e.x, it.y - e.y) }
                    if (hit != null && hypot(hit.x - e.x, hit.y - e.y) < dpf(40f)) {
                        onPick?.invoke(hit.app)
                    }
                }
            }
        }
        return true
    }
}
