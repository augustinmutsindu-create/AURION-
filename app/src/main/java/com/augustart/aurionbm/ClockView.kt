package com.augustart.aurionbm

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.View
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ClockView(ctx: Context) : View(ctx) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var sc = Style.schemes[0]
    private var tf: Typeface = Typeface.DEFAULT
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            handler.postDelayed(this, 1000L)
        }
    }

    fun applyScheme(s: Style.Scheme, f: Typeface) {
        sc = s
        tf = f
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.post(tick)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    private fun dpf(v: Float): Float = v * resources.displayMetrics.density

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        val r = min(h * 0.42f, w * 0.85f)
        val cx = 0f
        val cy = h / 2f

        // Anneau doré du demi-cercle
        paint.style = Paint.Style.STROKE
        paint.color = sc.gold
        paint.strokeWidth = dpf(3f)
        c.drawArc(cx - r, cy - r, cx + r, cy + r, -90f, 180f, false, paint)

        // Chiffres des heures visibles (de 12 à 6, côté droit)
        paint.style = Paint.Style.FILL
        paint.color = sc.text
        paint.typeface = tf
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = r * 0.13f
        for (i in 0..6) {
            val a = Math.toRadians((-90f + i * 30f).toDouble())
            val x = cx + (r * 0.78f * cos(a)).toFloat()
            val y = cy + (r * 0.78f * sin(a)).toFloat() + paint.textSize / 3f
            c.drawText(if (i == 0) "12" else "$i", x, y, paint)
        }

        val cal = Calendar.getInstance()
        val hh = cal.get(Calendar.HOUR)
        val mm = cal.get(Calendar.MINUTE)
        val ss = cal.get(Calendar.SECOND)
        val hourA = Math.toRadians(-90.0 + (hh + mm / 60.0) * 30.0)
        val minA = Math.toRadians(-90.0 + (mm + ss / 60.0) * 6.0)

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = sc.gold
        paint.strokeWidth = dpf(6f)
        c.drawLine(cx, cy, (cx + r * 0.5 * cos(hourA)).toFloat(), (cy + r * 0.5 * sin(hourA)).toFloat(), paint)
        paint.color = sc.text
        paint.strokeWidth = dpf(3f)
        c.drawLine(cx, cy, (cx + r * 0.75 * cos(minA)).toFloat(), (cy + r * 0.75 * sin(minA)).toFloat(), paint)

        // AM / PM
        paint.style = Paint.Style.FILL
        paint.color = sc.gold
        paint.textSize = r * 0.12f
        c.drawText(if (cal.get(Calendar.AM_PM) == Calendar.PM) "PM" else "AM", r * 0.35f, cy - r * 0.25f, paint)

        // Heure et date en chiffres
        val digital = String.format(Locale.FRANCE, "%d:%02d", if (hh == 0) 12 else hh, mm)
        val date = String.format(
            Locale.FRANCE, "%02d.%02d.%d",
            cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR)
        )
        paint.color = sc.text
        paint.textSize = r * 0.2f
        c.drawText(digital, r * 0.5f, cy + r * 0.9f, paint)
        paint.textSize = r * 0.11f
        c.drawText(date, r * 0.5f, cy + r * 1.05f, paint)
    }
}
