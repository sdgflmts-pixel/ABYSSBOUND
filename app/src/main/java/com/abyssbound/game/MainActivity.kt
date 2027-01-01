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

private data class Orb(val x: Float, val y: Float, val radius: Float)
private data class Shade(var x: Float, var y: Float, val radius: Float, val speed: Float, var hp: Int, val elite: Boolean)

private class AbyssView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val random = Random(System.currentTimeMillis())
    private val shards = mutableListOf<Orb>()
    private val shades = mutableListOf<Shade>()
    private var running = false
    private var gameOver = false
    private var initialized = false
    private var playerX = 0f
    private var playerY = 0f
    private var score = 0
    private var health = 3
    private var maxHealth = 3
    private var level = 1
    private var xp = 0
    private var xpGoal = 5
    private var weaponLevel = 1
    private var armorLevel = 0
    private var kills = 0
    private var lastHit = 0L
    private var lastAttack = 0L
    private var lastSpawn = 0L
    private var attackFlashUntil = 0L
    private var message = "Собирай свет, избегай теней"
    private var messageUntil = 0L

    private fun reset() {
        score = 0
        health = 3
        maxHealth = 3
        level = 1
        xp = 0
        xpGoal = 5
        weaponLevel = 1
        armorLevel = 0
        kills = 0
        shards.clear()
        shades.clear()
        playerX = width * .5f
        playerY = height * .68f
        repeat(5) { spawnShard() }
        repeat(2) { spawnShade(false) }
        running = true
        gameOver = false
        lastHit = 0L
        lastAttack = 0L
        lastSpawn = System.currentTimeMillis()
        message = "Собирай осколки, сражайся с тенями"
        messageUntil = System.currentTimeMillis() + 2500L
        invalidate()
    }

    private fun spawnShard() {
        if (width <= 0 || height <= 0) return
        shards.add(Orb(width * (.12f + random.nextFloat() * .76f),
            height * (.28f + random.nextFloat() * .43f), 9f))
    }

    private fun spawnShade(elite: Boolean) {
        if (width <= 0 || height <= 0) return
        val speed = (if (elite) 1.65f else 1.0f) + random.nextFloat() * .65f + level * .08f
        shades.add(Shade(width * (.12f + random.nextFloat() * .76f),
            height * (.30f + random.nextFloat() * .32f),
            if (elite) 18f else 13f, speed, if (elite) 2 else 1, elite))
    }

    private fun gainXp(amount: Int) {
        xp += amount
        while (xp >= xpGoal) {
            xp -= xpGoal
            level++
            xpGoal += 3
            maxHealth++
            health = (health + 1).coerceAtMost(maxHealth)
            if (level % 2 == 0) weaponLevel++
            if (level % 3 == 0) armorLevel++
            message = "Уровень $level! Сила и экипировка улучшены"
            messageUntil = System.currentTimeMillis() + 2200L
        }
    }

    private fun attack(now: Long) {
        if (now - lastAttack < 650L) return
        lastAttack = now
        attackFlashUntil = now + 180L
        var hitCount = 0
        val iterator = shades.iterator()
        while (iterator.hasNext()) {
            val enemy = iterator.next()
            if (hypot(playerX - enemy.x, playerY - enemy.y) < 112f) {
                enemy.hp -= weaponLevel
                hitCount++
                if (enemy.hp <= 0) {
                    iterator.remove()
                    kills++
                    gainXp(if (enemy.elite) 3 else 2)
                }
            }
        }
        if (hitCount == 0) {
            message = "Импульс пустил волну в темноту"
            messageUntil = now + 900L
        } else {
            message = "Удар! Поражено теней: $hitCount"
            messageUntil = now + 900L
        }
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
        canvas.drawText("ABYSSBOUND", w * .5f, h * .095f, paint)
        paint.color = Color.rgb(142, 151, 185)
        paint.textSize = 13f
        canvas.drawText("THE SHATTERED DEPTHS", w * .5f, h * .135f, paint)

        if (!initialized) {
            initialized = true
            reset()
        }

        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 15f
        paint.color = Color.rgb(235, 196, 128)
        canvas.drawText("Осколки: $score", w * .08f, h * .185f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = Color.rgb(225, 115, 135)
        canvas.drawText("Жизни: $health/$maxHealth", w * .92f, h * .185f, paint)
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.rgb(155, 190, 220)
        paint.textSize = 13f
        canvas.drawText("Уровень $level   Опыт $xp/$xpGoal   Убийства $kills", w*.5f, h*.22f, paint)
        paint.color = Color.rgb(70, 80, 105)
        canvas.drawRoundRect(RectF(w*.15f,h*.235f,w*.85f,h*.245f),6f,6f,paint)
        paint.color = Color.rgb(75, 190, 210)
        canvas.drawRoundRect(RectF(w*.15f,h*.235f,w*(.15f+.70f*xp/xpGoal),h*.245f),6f,6f,paint)

        if (running) {
            paint.color = Color.rgb(85, 220, 220)
            for (orb in shards) {
                paint.setShadowLayer(12f, 0f, 0f, Color.rgb(55, 190, 220))
                canvas.drawCircle(orb.x, orb.y, orb.radius, paint)
                paint.clearShadowLayer()
            }
            for (enemy in shades) {
                paint.color = if (enemy.elite) Color.rgb(185, 75, 145) else Color.rgb(135, 60, 100)
                canvas.drawCircle(enemy.x, enemy.y, enemy.radius, paint)
                paint.color = Color.rgb(240, 145, 180)
                canvas.drawCircle(enemy.x-3f, enemy.y-3f, 3f, paint)
                if (enemy.elite) {
                    paint.color = Color.rgb(240, 185, 110)
                    paint.textSize = 10f
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText("ЭЛИТА", enemy.x, enemy.y-enemy.radius-5f, paint)
                }
            }
            if (System.currentTimeMillis() < attackFlashUntil) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = Color.rgb(100, 220, 245)
                canvas.drawCircle(playerX, playerY, 112f, paint)
                paint.style = Paint.Style.FILL
            }
            paint.color = Color.rgb(80, 210, 225)
            paint.setShadowLayer(18f, 0f, 0f, Color.rgb(50, 180, 220))
            canvas.drawCircle(playerX, playerY, 17f, paint)
            paint.clearShadowLayer()

            val button = RectF(w*.72f,h*.79f,w*.94f,h*.89f)
            paint.color = Color.rgb(76, 52, 112)
            canvas.drawRoundRect(button,22f,22f,paint)
            paint.color = Color.rgb(230, 220, 255)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13f
            canvas.drawText("ИМПУЛЬС", w*.83f, h*.85f, paint)
            paint.color = Color.rgb(150, 165, 195)
            paint.textSize = 11f
            canvas.drawText("Оружие $weaponLevel  Броня $armorLevel", w*.5f, h*.92f, paint)
            if (System.currentTimeMillis() < messageUntil) {
                paint.color = Color.rgb(245, 215, 160)
                paint.textSize = 13f
                canvas.drawText(message, w*.5f, h*.275f, paint)
            }
            updateWorld()
            postInvalidateDelayed(16)
        } else {
            paint.textAlign = Paint.Align.CENTER
            paint.color = Color.WHITE
            paint.textSize = 25f
            canvas.drawText(if (gameOver) "ПУТЬ ЗАВЕРШЁН" else "КОСНИСЬ, ЧТОБЫ НАЧАТЬ",
                w * .5f, h * .64f, paint)
            paint.color = Color.rgb(170, 180, 205)
            paint.textSize = 15f
            canvas.drawText(if (gameOver) "Осколки: $score   Убийства: $kills   Уровень: $level" else "Собирай осколки и побеждай тени",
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
        for (enemy in shades) {
            val dx = playerX - enemy.x
            val dy = playerY - enemy.y
            val distance = hypot(dx, dy).coerceAtLeast(1f)
            enemy.x += dx / distance * enemy.speed
            enemy.y += dy / distance * enemy.speed
            if (distance < enemy.radius + 17f && now - lastHit > 1100L) {
                val damage = if (armorLevel > 0 && random.nextFloat() < .35f) 0 else 1
                health -= damage
                lastHit = now
                message = if (damage == 0) "Броня отразила удар" else "Тень нанесла урон"
                messageUntil = now + 1000L
                if (health <= 0) {
                    health = 0
                    running = false
                    gameOver = true
                    return
                }
                enemy.x = random.nextFloat() * width
                enemy.y = height * (.28f + random.nextFloat() * .30f)
            }
        }
        val iterator = shards.iterator()
        while (iterator.hasNext()) {
            val orb = iterator.next()
            if (hypot(playerX - orb.x, playerY - orb.y) < 27f) {
                iterator.remove()
                score++
                gainXp(1)
                spawnShard()
                if (score % 7 == 0) spawnShade(true)
            }
        }
        if (now - lastSpawn > 8500L && shades.size < 8) {
            spawnShade(level >= 4 && random.nextFloat() < .25f)
            lastSpawn = now
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (!running) {
                    reset()
                } else if (event.x > width * .68f && event.y > height * .76f) {
                    attack(System.currentTimeMillis())
                } else {
                    playerX = event.x.coerceIn(25f, width - 25f)
                    playerY = event.y.coerceIn(height * .28f, height * .84f)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (running && !(event.x > width * .68f && event.y > height * .76f)) {
                    playerX = event.x.coerceIn(25f, width - 25f)
                    playerY = event.y.coerceIn(height * .28f, height * .84f)
                    invalidate()
                }
                return true
            }
        }
        return true
    }
}
