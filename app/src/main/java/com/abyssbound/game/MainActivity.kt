package com.abyssbound.game

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 12, 20)
        window.navigationBarColor = Color.rgb(10, 12, 20)
        setContentView(AbyssView(this))
    }
}

private class AbyssView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var started = false
    private var heroX = 0f
    private var heroY = 0f
    private var shards = 0

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawColor(Color.rgb(10, 12, 20))
        val w = width.toFloat()
        val h = height.toFloat()
        p.color = Color.rgb(22, 27, 43)
        c.drawCircle(w * .5f, h * .46f, min(w, h) * .42f, p)
        p.color = Color.rgb(53, 65, 92)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        c.drawCircle(w * .5f, h * .46f, min(w, h) * .34f, p)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(128, 83, 190)
        for (i in 0..7) {
            val a = i * Math.PI / 4
            c.drawCircle((w * .5 + kotlin.math.cos(a) * w * .29).toFloat(),
                (h * .46 + kotlin.math.sin(a) * h * .2).toFloat(), 7f, p)
        }
        p.color = Color.rgb(220, 224, 242)
        p.textSize = 34f
        p.textAlign = Paint.Align.CENTER
        c.drawText("ABYSSBOUND", w / 2, h * .12f, p)
        p.textSize = 17f
        p.color = Color.rgb(150, 160, 190)
        c.drawText("THE SHATTERED DEPTHS", w / 2, h * .16f, p)
        if (!started) {
            p.textSize = 22f
            p.color = Color.WHITE
            c.drawText("Коснись, чтобы войти", w / 2, h * .72f, p)
            p.textSize = 15f
            p.color = Color.rgb(160, 170, 195)
            c.drawText("Собирай осколки. Избегай теней.", w / 2, h * .76f, p)
        } else {
            if (heroX == 0f) {
                heroX = w / 2
                heroY = h * .58f
            }
            p.color = Color.rgb(80, 210, 220)
            c.drawCircle(heroX, heroY, 18f, p)
            p.color = Color.rgb(235, 190, 120)
            c.drawText("Осколки: $shards", w / 2, h * .22f, p)
            p.color = Color.rgb(175, 80, 100)
            c.drawCircle(w * .25f, h * .39f, 13f, p)
            c.drawCircle(w * .75f, h * .49f, 13f, p)
            p.color = Color.WHITE
            p.textSize = 14f
            c.drawText("Веди героя касанием", w / 2, h * .88f, p)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
            if (!started) started = true
            else {
                heroX = e.x
                heroY = e.y
                shards++
            }
            invalidate()
            return true
        }
        return true
    }
}
