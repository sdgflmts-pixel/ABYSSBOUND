package com.abyssbound.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 10, 18)
        window.navigationBarColor = Color.rgb(8, 10, 18)
        setContentView(AbyssView(this))
    }
}

private data class Orb(var x: Float, var y: Float, val radius: Float)
private data class Shade(var x: Float, var y: Float, val radius: Float, val speed: Float)

private class AbyssView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val random = Random(System.currentTimeMillis())
    private val shards = mutableListOf<Orb>()
    private val shades = mutableListOf<Shade>()
    private var running = false
    private var gameOver = false
    private var playerX = 0f
    private var playerY = 0f
    private var score = 0
    private var health = 3
    private var lastHit = 0L
    private var lastSpawn = 0L
    private var initialized = false

    private fun reset() {
        score = 0
        health = 3
        shards.clear()
        shades.clear()
        playerX = width * .5f
        playerY = height * .68f
        repeat(4) { spawnShard() }
        repeat(2) { spawnShade() }
        running = true
        gameOver = false
        lastHit = 0L
        lastSpawn = System.currentTimeMillis()
        invalidate()
    }

    private fun spawnShard() {
        if (width <= 0 || height <= 0) return
        shards.add(Orb(width * (.12f + random.nextFloat() * .76f),
            height * (.27f + random.nextFloat() * .48f), 10f))
    }

    private fun spawnShade() {
        if (width <= 0 || height <= 0) return
        shades.add(Shade(width * (.12f + random.nextFloat() * .76f),
            height * (.30f + random.nextFloat() * .35f), 13f,
            1.0f + random.nextFloat() * 0.7f + score * .015f))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Color.rgb(8, 10, 18))
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(17, 22, 38)
        canvas.drawCircle(w * .5f, h * .49f, w * .46f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.rgb(55, 66, 94)
        canvas.drawCircle(w * .5f, h * .49f, w * .39f, paint)
        canvas.drawCircle(w * .5f, h * .49f, w * .31f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.rgb(224, 225, 245)
        paint.textSize = 34f
        canvas.drawText("ABYSSBOUND", w * .5f, h * .105f, paint)
        paint.color = Color.rgb(142, 151, 185)
        paint.textSize = 13f
        canvas.drawText("THE SHATTERED DEPTHS", w * .5f, h * .145f, paint)

        if (!initialized) {
            initialized = true
            reset()
        }

        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 18f
        paint.color = Color.rgb(235, 196, 128)
        canvas.drawText("Осколки: $score", w * .10f, h * .205f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = Color.rgb(225, 115, 135)
        canvas.drawText("Жизни: $health", w * .90f, h * .205f, paint)

        if (running) {
            paint.color = Color.rgb(85, 220, 220)
            for (orb in shards) {
                paint.setShadowLayer(14f, 0f, 0f, Color.rgb(55, 190, 220))
                canvas.drawCircle(orb.x, orb.y, orb.radius, paint)
                paint.clearShadowLayer()
            }
            paint.color = Color.rgb(150, 65, 105)
            for (shade in shades) {
                canvas.drawCircle(shade.x, shade.y, shade.radius, paint)
                paint.color = Color.rgb(225, 135, 165)
                canvas.drawCircle(shade.x - 3f, shade.y - 3f, 3f, paint)
                paint.color = Color.rgb(150, 65, 105)
            }
            paint.color = Color.rgb(80, 210, 225)
            paint.setShadowLayer(18f, 0f, 0f, Color.rgb(50, 180, 220))
            canvas.drawCircle(playerX, playerY, 17f, paint)
            paint.clearShadowLayer()
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 14f
            canvas.drawText("Перемещай героя пальцем", w * .5f, h * .91f, paint)
            updateWorld()
            postInvalidateDelayed(16)
        } else {
            paint.textAlign = Paint.Align.CENTER
            paint.color = Color.WHITE
            paint.textSize = 25f
            canvas.drawText(if (gameOver) "ПУТЬ ЗАВЕРШЁН" else "КОСНИСЬ, ЧТОБЫ НАЧАТЬ",
                w * .5f, h * .65f, paint)
            paint.color = Color.rgb(170, 180, 205)
            paint.textSize = 15f
            canvas.drawText(if (gameOver) "Собрано осколков: $score" else "Собирай свет, избегай теней",
                w * .5f, h * .70f, paint)
            paint.color = Color.rgb(105, 190, 205)
            canvas.drawRoundRect(RectF(w*.28f,h*.75f,w*.72f,h*.82f),18f,18f,paint)
            paint.color = Color.rgb(8, 15, 25)
            paint.textSize = 16f
            canvas.drawText("НАЧАТЬ", w*.5f, h*.795f, paint)
        }
    }

    private fun updateWorld() {
        val now = System.currentTimeMillis()
        for (shade in shades) {
            val dx = playerX - shade.x
            val dy = playerY - shade.y
            val distance = hypot(dx, dy).coerceAtLeast(1f)
            shade.x += dx / distance * shade.speed
            shade.y += dy / distance * shade.speed
            if (distance < shade.radius + 17f && now - lastHit > 1100L) {
                health--
                lastHit = now
                if (health <= 0) {
                    running = false
                    gameOver = true
                    return
                }
                shade.x = random.nextFloat() * width
                shade.y = height * (.28f + random.nextFloat() * .30f)
            }
        }
        val iterator = shards.iterator()
        while (iterator.hasNext()) {
            val orb = iterator.next()
            if (hypot(playerX - orb.x, playerY - orb.y) < 27f) {
                iterator.remove()
                score++
                spawnShard()
                if (score % 5 == 0) spawnShade()
            }
        }
        if (now - lastSpawn > 9000L && shades.size < 7) {
            spawnShade()
            lastSpawn = now
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (!running) reset()
                else {
                    playerX = event.x.coerceIn(25f, width - 25f)
                    playerY = event.y.coerceIn(height * .25f, height * .86f)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (running) {
                    playerX = event.x.coerceIn(25f, width - 25f)
                    playerY = event.y.coerceIn(height * .25f, height * .86f)
                    invalidate()
                }
                return true
            }
        }
        return true
    }
}
