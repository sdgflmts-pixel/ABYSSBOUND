package com.abyssbound.game

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioTrack
import android.media.AudioFormat
import android.media.AudioManager
import android.media.ToneGenerator
import kotlin.math.PI
import kotlin.math.sin
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.random.Random

class MainActivity : Activity() {
    private lateinit var gameView: AbyssView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 10, 18)
        window.navigationBarColor = Color.rgb(8, 10, 18)
        gameView = AbyssView(this)
        setContentView(gameView)
    }

    override fun onPause() {
        if (::gameView.isInitialized) { gameView.persist(); gameView.pauseAudio() }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::gameView.isInitialized) gameView.resumeAudio()
    }
}

private data class Orb(val x: Float, val y: Float, val radius: Float)
private data class Shade(var x: Float, var y: Float, val radius: Float, val speed: Float, var hp: Int, val elite: Boolean, val boss: Boolean = false)

private class AbyssView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val random = Random(System.currentTimeMillis())
    private val prefs: SharedPreferences = context.getSharedPreferences("abyssbound_save", Context.MODE_PRIVATE)
    private var inventoryOpen = false
    private var settingsOpen = false
    private var musicEnabled = true
    private var effectsEnabled = true
    private var highGraphics = true
    private var musicVolume = 45
    private var effectsVolume = 75
    private var soundEngine: AbyssAudio? = null
    private var selectedEquipment = 0
    private var paused = false
    private var inMenu = true
    private var artifactLevel = 0
    private var zone = 1
    private var potions = 1
    private var lifetimeShards = 0
    private var bestLevel = 1
    private var bestScore = 0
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

    init {
        musicEnabled = prefs.getBoolean("music_enabled", true)
        effectsEnabled = prefs.getBoolean("effects_enabled", true)
        highGraphics = prefs.getBoolean("high_graphics", true)
        musicVolume = prefs.getInt("music_volume", 45).coerceIn(0, 100)
        effectsVolume = prefs.getInt("effects_volume", 75).coerceIn(0, 100)
        soundEngine = AbyssAudio()
        loadProgress()
    }

    private fun playSound(kind: String) {
        if (effectsEnabled) soundEngine?.effect(kind, effectsVolume / 100f)
    }

    private fun toggleMusic() {
        musicEnabled = !musicEnabled
        prefs.edit().putBoolean("music_enabled", musicEnabled).apply()
        if (musicEnabled) soundEngine?.startMusic(musicVolume / 100f) else soundEngine?.stopMusic()
    }

    private fun saveAudioSettings() {
        prefs.edit().putBoolean("music_enabled", musicEnabled)
            .putBoolean("effects_enabled", effectsEnabled)
            .putInt("music_volume", musicVolume).putInt("effects_volume", effectsVolume)
            .putBoolean("high_graphics", highGraphics).apply()
        if (musicEnabled) soundEngine?.startMusic(musicVolume / 100f) else soundEngine?.stopMusic()
    }

    fun persist() = saveProgress()
    fun pauseAudio() { soundEngine?.stopMusic() }
    fun resumeAudio() { if (musicEnabled) soundEngine?.startMusic(musicVolume / 100f) }

    private fun saveProgress() {
        prefs.edit().putInt("lifetime_shards", lifetimeShards)
            .putInt("best_level", bestLevel).putInt("best_score", bestScore)
            .putInt("potions", potions)
            .putInt("level", level).putInt("xp", xp).putInt("xp_goal", xpGoal)
            .putInt("health", health).putInt("max_health", maxHealth)
            .putInt("weapon", weaponLevel).putInt("armor", armorLevel)
            .putInt("kills", kills).putInt("artifact", artifactLevel)
            .putInt("zone", zone).apply()
    }

    private fun loadProgress() {
        lifetimeShards = prefs.getInt("lifetime_shards", 0)
        bestLevel = prefs.getInt("best_level", 1)
        bestScore = prefs.getInt("best_score", 0)
        potions = prefs.getInt("potions", 1)
        level = prefs.getInt("level", 1)
        xp = prefs.getInt("xp", 0)
        xpGoal = prefs.getInt("xp_goal", 5)
        maxHealth = prefs.getInt("max_health", 3)
        health = prefs.getInt("health", maxHealth).coerceIn(1, maxHealth)
        weaponLevel = prefs.getInt("weapon", 1)
        armorLevel = prefs.getInt("armor", 0)
        kills = prefs.getInt("kills", 0)
        artifactLevel = prefs.getInt("artifact", 0)
        zone = prefs.getInt("zone", 1)
    }

    private fun usePotion() {
        if (potions > 0 && health < maxHealth) {
            potions--
            health = (health + 2).coerceAtMost(maxHealth)
            message = "Зелье восстановило здоровье"
        } else {
            message = if (potions == 0) "Зелий нет" else "Здоровье уже полное"
        }
        messageUntil = System.currentTimeMillis() + 1500L
        saveProgress()
    }

    private fun reset() {
        settingsOpen = false
        score = 0
        inventoryOpen = false
        paused = false
        inMenu = false
        loadProgress()
        if (level == 1 && bestLevel == 1 && bestScore == 0) {
            health = 3; maxHealth = 3; xp = 0; xpGoal = 5
            weaponLevel = 1; armorLevel = 0; kills = 0; zone = 1
        }
        health = maxHealth
        shards.clear()
        shades.clear()
        playerX = width * .5f
        playerY = height * .68f
        repeat(5) { spawnShard() }
        repeat(2) { spawnShade(false) }
        running = true
        gameOver = false
        playSound("level")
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

    private fun spawnShade(elite: Boolean, boss: Boolean = false) {
        if (width <= 0 || height <= 0) return
        val speed = (if (boss) .82f else if (elite) 1.65f else 1.0f) + random.nextFloat() * (if (boss) .18f else .65f) + level * .05f
        shades.add(Shade(width * (.12f + random.nextFloat() * .76f),
            height * (.30f + random.nextFloat() * .32f),
            if (boss) 27f else if (elite) 18f else 13f,
            speed, if (boss) 14 + level else if (elite) 2 else 1, elite, boss))
        if (boss) { message = "БОСС ГЛУБИНЫ ПРОБУДИЛСЯ"; messageUntil = System.currentTimeMillis() + 2600L }
    }

    private fun gainXp(amount: Int) {
        xp += amount
        while (xp >= xpGoal) {
            xp -= xpGoal
            level++
            zone = ((level - 1) / 5) + 1
            xpGoal += 3
            maxHealth++
            health = (health + 1).coerceAtMost(maxHealth)
            if (level % 2 == 0) weaponLevel++
            if (level % 3 == 0) armorLevel++
            if (level % 5 == 0) spawnShade(true, true)
            bestLevel = maxOf(bestLevel, level)
            saveProgress()
            playSound("level")
            message = "Уровень $level! Сила и экипировка улучшены"
            messageUntil = System.currentTimeMillis() + 2200L
        }
    }

    private fun attack(now: Long) {
        if (now - lastAttack < 650L) return
        lastAttack = now
        playSound("hit")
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
                    if (enemy.elite && random.nextFloat() < .5f) { potions++; message = "Найдено зелье лечения"; messageUntil = System.currentTimeMillis() + 1600L; saveProgress() }
                    if (enemy.boss) { artifactLevel++; potions++; message = "Реликвия глубины получена"; messageUntil = System.currentTimeMillis() + 2200L; saveProgress() }
                    gainXp(if (enemy.boss) 10 else if (enemy.elite) 3 else 2)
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
        val zoneColors = arrayOf(Color.rgb(17,22,38), Color.rgb(25,18,38), Color.rgb(17,31,38), Color.rgb(38,22,30))
        paint.color = zoneColors[(zone - 1).coerceIn(0, zoneColors.lastIndex)]
        canvas.drawCircle(w * .5f, h * .49f, w * .46f, paint)
        drawDungeon(canvas, w, h)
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
        canvas.drawText("THE SHATTERED DEPTHS  •  ЗОНА $zone", w * .5f, h * .135f, paint)

        if (!initialized) { initialized = true; loadProgress() }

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

        if (settingsOpen) {
            drawSettings(canvas, w, h)
            return
        }

        if (running) {
            paint.color = Color.rgb(85, 220, 220)
            for (orb in shards) {
                paint.setShadowLayer(12f, 0f, 0f, Color.rgb(55, 190, 220))
                canvas.drawCircle(orb.x, orb.y, orb.radius, paint)
                paint.clearShadowLayer()
            }
            for (enemy in shades) {
                paint.color = if (enemy.boss) Color.rgb(210, 75, 105) else if (enemy.elite) Color.rgb(185, 75, 145) else Color.rgb(135, 60, 100)
                canvas.drawCircle(enemy.x, enemy.y, enemy.radius, paint)
                if (enemy.boss) {
                    paint.color = Color.rgb(245, 190, 125)
                    paint.textSize = 11f
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText("БОСС", enemy.x, enemy.y-enemy.radius-8f, paint)
                    paint.color = Color.rgb(65, 30, 45)
                    canvas.drawRoundRect(RectF(enemy.x-25f, enemy.y-enemy.radius-5f, enemy.x+25f, enemy.y-enemy.radius), 3f, 3f, paint)
                    paint.color = Color.rgb(235, 90, 115)
                    canvas.drawRoundRect(RectF(enemy.x-25f, enemy.y-enemy.radius-5f, enemy.x-25f+50f*enemy.hp/(14f+level), enemy.y-enemy.radius), 3f, 3f, paint)
                }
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

            val bagButton = RectF(w*.06f,h*.79f,w*.29f,h*.89f)
            paint.color = Color.rgb(45, 65, 88)
            canvas.drawRoundRect(bagButton, 18f, 18f, paint)
            paint.color = Color.rgb(220, 235, 245)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13f
            canvas.drawText("ИНВЕНТАРЬ", w*.175f, h*.85f, paint)

            val button = RectF(w*.72f,h*.79f,w*.94f,h*.89f)
            paint.color = Color.rgb(76, 52, 112)
            canvas.drawRoundRect(button,22f,22f,paint)
            paint.color = Color.rgb(230, 220, 255)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13f
            canvas.drawText("ИМПУЛЬС", w*.83f, h*.85f, paint)
            paint.color = Color.rgb(150, 165, 195)
            paint.textSize = 11f
            canvas.drawText("Оружие $weaponLevel  •  Броня $armorLevel  •  Реликвии $artifactLevel", w*.5f, h*.92f, paint)
            paint.color = Color.rgb(90, 105, 135)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Ⅱ", w*.94f, h*.065f, paint)
            if (paused) {
                paint.color = Color.argb(225, 7, 10, 18)
                canvas.drawRoundRect(RectF(w*.10f,h*.30f,w*.90f,h*.68f),24f,24f,paint)
                paint.textAlign = Paint.Align.CENTER
                paint.color = Color.WHITE; paint.textSize = 25f
                canvas.drawText("ПАУЗА",w*.5f,h*.40f,paint)
                paint.color = Color.rgb(90,175,195)
                canvas.drawRoundRect(RectF(w*.25f,h*.47f,w*.75f,h*.54f),14f,14f,paint)
                paint.color = Color.rgb(8,15,25); paint.textSize = 15f
                canvas.drawText("ПРОДОЛЖИТЬ",w*.5f,h*.515f,paint)
                paint.color = Color.rgb(180,150,205)
                canvas.drawRoundRect(RectF(w*.25f,h*.57f,w*.75f,h*.64f),14f,14f,paint)
                paint.color = Color.WHITE
                canvas.drawText("В МЕНЮ",w*.5f,h*.615f,paint)
                paint.color = Color.rgb(70, 90, 120)
                canvas.drawRoundRect(RectF(w*.25f,h*.68f,w*.75f,h*.75f),14f,14f,paint)
                paint.color = Color.WHITE
                canvas.drawText("НАСТРОЙКИ",w*.5f,h*.725f,paint)
            }
            if (inventoryOpen) {
                paint.color = Color.argb(235, 15, 20, 34)
                canvas.drawRoundRect(RectF(w*.09f,h*.32f,w*.91f,h*.73f),22f,22f,paint)
                paint.color = Color.rgb(225, 220, 245)
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = 22f
                canvas.drawText("ИНВЕНТАРЬ ГЕРОЯ", w*.5f, h*.385f, paint)
                paint.textSize = 15f
                paint.color = Color.rgb(135, 215, 225)
                val weaponName = when ((weaponLevel - 1) % 4) { 0 -> "Клинок странника"; 1 -> "Сабля пепла"; 2 -> "Меч сумрака"; else -> "Реликтовый клинок" }
                canvas.drawText("ОРУЖИЕ • $weaponName • ур. $weaponLevel", w*.5f, h*.45f, paint)
                paint.color = Color.rgb(190, 195, 220)
                val armorName = when (armorLevel % 4) { 0 -> "Поношенный доспех"; 1 -> "Кольчуга дозорного"; 2 -> "Латы бездны"; else -> "Панцирь хранителя" }
                canvas.drawText("БРОНЯ • $armorName • ур. $armorLevel", w*.5f, h*.495f, paint)
                paint.color = Color.rgb(235, 195, 125)
                canvas.drawText("ПОЯС ЗЕЛИЙ  •  $potions", w*.5f, h*.54f, paint)
                paint.color = Color.rgb(155, 175, 205)
                canvas.drawText("Всего осколков: $lifetimeShards", w*.5f, h*.585f, paint)
                paint.color = Color.rgb(205,165,235)
                canvas.drawText("РЕЛИКВИИ: $artifactLevel  •  ЗОНА: $zone", w*.5f, h*.61f, paint)
                paint.color = Color.rgb(155,175,205)
                canvas.drawText("Лучший уровень: $bestLevel   Рекорд: $bestScore", w*.5f, h*.635f, paint)
                paint.color = Color.rgb(90, 175, 195)
                canvas.drawRoundRect(RectF(w*.30f,h*.655f,w*.70f,h*.705f),14f,14f,paint)
                paint.color = Color.rgb(8,15,25)
                paint.textSize = 14f
                canvas.drawText("ЗАКРЫТЬ", w*.5f, h*.688f, paint)
            }
            if (System.currentTimeMillis() < messageUntil) {
                paint.color = Color.rgb(245, 215, 160)
                paint.textSize = 13f
                canvas.drawText(message, w*.5f, h*.275f, paint)
            }
            if (!inventoryOpen && !paused) updateWorld()
            postInvalidateDelayed(16)
        } else {
            paint.textAlign = Paint.Align.CENTER
            paint.color = Color.rgb(230, 224, 245)
            paint.textSize = if (inMenu) 27f else 25f
            canvas.drawText(if (gameOver) "ПУТЬ ЗАВЕРШЁН" else "АБИСС: ОСКОЛКИ БЕЗДНЫ",
                w * .5f, h * .55f, paint)
            paint.color = Color.rgb(170, 180, 205)
            paint.textSize = 14f
            val subtitle = when {
                gameOver -> "Осколки: $score   Убийства: $kills   Уровень: $level"
                else -> "Тёмное фэнтези • Выживание • Исследование"
            }
            canvas.drawText(subtitle, w * .5f, h * .62f, paint)
            if (inMenu) {
                paint.color = Color.rgb(205, 180, 235)
                paint.textSize = 13f
                canvas.drawText("ЛУЧШИЙ УРОВЕНЬ $bestLevel   •   РЕКОРД $bestScore", w*.5f, h*.68f, paint)
            }
            paint.color = Color.rgb(105, 190, 205)
            canvas.drawRoundRect(RectF(w*.24f,h*.73f,w*.76f,h*.82f),18f,18f,paint)
            paint.color = Color.rgb(8, 15, 25)
            paint.textSize = 16f
            canvas.drawText(if (gameOver) "НОВАЯ ЭКСПЕДИЦИЯ" else "НАЧАТЬ ЭКСПЕДИЦИЮ", w*.5f, h*.785f, paint)
            paint.color = Color.rgb(80, 95, 125)
            canvas.drawRoundRect(RectF(w*.24f,h*.85f,w*.76f,h*.92f),14f,14f,paint)
            paint.color = Color.rgb(225,220,245)
            paint.textSize = 14f
            canvas.drawText("НАСТРОЙКИ  •  ЗВУК  •  ГРАФИКА", w*.5f, h*.895f, paint)
        }
    }

    private fun drawDungeon(canvas: Canvas, w: Float, h: Float) {
        paint.style = Paint.Style.FILL
        val floor = Color.argb(55, 120, 130, 165)
        paint.color = floor
        val lineCount = if (zone % 4 == 1) 6 else if (zone % 4 == 2) 4 else if (zone % 4 == 3) 8 else 5
        for (i in 0 until lineCount) {
            val yy = h * (.31f + i * (.34f / lineCount))
            canvas.drawLine(w*.12f, yy, w*.88f, yy, paint)
        }
        val pillars = when (zone % 4) { 1 -> 5; 2 -> 3; 3 -> 7; else -> 4 }
        for (i in 0 until pillars) {
            val xx = w * (.12f + i * (.76f / pillars.coerceAtLeast(1)))
            paint.color = Color.argb(75, 4, 6, 14)
            canvas.drawRoundRect(RectF(xx-10f,h*.30f,xx+10f,h*.66f),8f,8f,paint)
            paint.color = Color.argb(90, 105, 120, 155)
            canvas.drawRect(xx-7f,h*.30f,xx-3f,h*.66f,paint)
            if (zone % 4 == 2) {
                paint.color = Color.argb(65, 80, 145, 180)
                canvas.drawCircle(xx, h*.49f, 19f, paint)
            }
        }
        paint.color = Color.argb(90, 110, 75, 145)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawCircle(w*.5f,h*.49f,w*.22f,paint)
        if (highGraphics) {
            paint.color = Color.argb(55, 115, 175, 205)
            canvas.drawCircle(w*.5f,h*.49f,w*.27f,paint)
            canvas.drawCircle(w*.5f,h*.49f,w*.18f,paint)
            for (i in 0..11) {
                val angle = i * (PI.toFloat() / 6f)
                val px = w*.5f + kotlin.math.cos(angle)*w*.22f
                val py = h*.49f + kotlin.math.sin(angle)*w*.22f
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(130, 120, 185, 210)
                canvas.drawCircle(px,py,2.5f,paint)
                paint.style = Paint.Style.STROKE
            }
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawSettings(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(245, 10, 13, 24)
        canvas.drawRect(0f,0f,w,h,paint)
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.rgb(225,220,245)
        paint.textSize = 26f
        canvas.drawText("НАСТРОЙКИ",w*.5f,h*.20f,paint)
        paint.textSize = 15f
        paint.color = Color.rgb(155,185,215)
        canvas.drawText("ЗВУК И МУЗЫКА",w*.5f,h*.28f,paint)
        paint.color = if (musicEnabled) Color.rgb(80,175,145) else Color.rgb(100,75,85)
        canvas.drawRoundRect(RectF(w*.12f,h*.34f,w*.88f,h*.42f),14f,14f,paint)
        paint.color = Color.WHITE
        canvas.drawText("МУЗЫКА: ${if (musicEnabled) "ВКЛ" else "ВЫКЛ"}",w*.5f,h*.39f,paint)
        paint.color = if (effectsEnabled) Color.rgb(80,145,175) else Color.rgb(100,75,85)
        canvas.drawRoundRect(RectF(w*.12f,h*.45f,w*.88f,h*.53f),14f,14f,paint)
        paint.color = Color.WHITE
        canvas.drawText("ЗВУКИ ЭФФЕКТОВ: ${if (effectsEnabled) "ВКЛ" else "ВЫКЛ"}",w*.5f,h*.50f,paint)
        drawVolume(canvas,w,h,.59f,"ГРОМКОСТЬ МУЗЫКИ",musicVolume)
        drawVolume(canvas,w,h,.70f,"ГРОМКОСТЬ ЭФФЕКТОВ",effectsVolume)
        paint.color = Color.rgb(65,85,115)
        canvas.drawRoundRect(RectF(w*.12f,h*.77f,w*.88f,h*.82f),12f,12f,paint)
        paint.color = Color.WHITE
        paint.textSize = 13f
        canvas.drawText("ГРАФИКА: ${if (highGraphics) "УЛУЧШЕННАЯ" else "ЭКОНОМНАЯ"}",w*.5f,h*.805f,paint)
        paint.color = Color.rgb(85,125,155)
        canvas.drawRoundRect(RectF(w*.25f,h*.84f,w*.75f,h*.91f),14f,14f,paint)
        paint.color = Color.WHITE
        canvas.drawText("НАЗАД",w*.5f,h*.885f,paint)
        paint.textSize = 11f
        paint.color = Color.rgb(115,130,155)
        canvas.drawText("Удар • Получение урона • Блок • Осколки • Уровень",w*.5f,h*.95f,paint)
    }

    private fun drawVolume(canvas: Canvas,w:Float,h:Float,top:Float,label:String,value:Int) {
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f
        paint.color = Color.rgb(195,200,220)
        canvas.drawText("$label: $value%",w*.5f,h*(top-.025f),paint)
        paint.color = Color.rgb(55,65,90)
        canvas.drawRoundRect(RectF(w*.15f,h*top,w*.85f,h*(top+.025f)),8f,8f,paint)
        paint.color = Color.rgb(105,190,205)
        canvas.drawRoundRect(RectF(w*.15f,h*top,w*(.15f+.70f*value/100f),h*(top+.025f)),8f,8f,paint)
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
                playSound(if (damage == 0) "block" else "damage")
                lastHit = now
                message = if (damage == 0) "Броня отразила удар" else "Тень нанесла урон"
                messageUntil = now + 1000L
                if (health <= 0) {
                    health = 0
                    running = false
                    gameOver = true
                    bestScore = maxOf(bestScore, score)
                    bestLevel = maxOf(bestLevel, level)
                    saveProgress()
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
                playSound("pickup")
                lifetimeShards++
                bestScore = maxOf(bestScore, score)
                saveProgress()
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
                    if (event.y > height*.83f && event.y < height*.95f) { settingsOpen = true; invalidate() }
                    else if (event.y > height*.70f) reset()
                } else if (settingsOpen) {
                    val y = event.y / height
                    when {
                        y in .34f.. .43f -> { musicEnabled = !musicEnabled; saveAudioSettings() }
                        y in .44f.. .53f -> { effectsEnabled = !effectsEnabled; saveAudioSettings(); playSound("hit") }
                        y in .54f.. .64f -> { musicVolume = ((event.x / width) * 100).toInt().coerceIn(0,100); saveAudioSettings() }
                        y in .65f.. .75f -> { effectsVolume = ((event.x / width) * 100).toInt().coerceIn(0,100); saveAudioSettings() }
                        y in .76f.. .83f -> { highGraphics = !highGraphics; saveAudioSettings() }
                        y > .83f -> settingsOpen = false
                    }
                } else if (paused) {
                    if (event.y > height*.46f && event.y < height*.56f) paused = false
                    else if (event.y > height*.56f && event.y < height*.67f) { saveProgress(); inMenu = true; running = false; paused = false }
                    else if (event.y > height*.68f && event.y < height*.78f) { settingsOpen = true; paused = false }
                } else if (inventoryOpen) {
                    if (event.y > height * .64f) inventoryOpen = false
                    else if (event.y > height * .50f && event.y < height * .58f) usePotion()
                } else if (event.x > width*.86f && event.y < height*.12f) {
                    paused = true
                    saveProgress()
                } else if (event.x < width * .34f && event.y > height * .76f) {
                    inventoryOpen = true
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
                if (running && !inventoryOpen && !(event.x > width * .68f && event.y > height * .76f) && !(event.x < width * .34f && event.y > height * .76f)) {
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


private class AbyssAudio {
    private var toneVolume = 65
    private var tone = ToneGenerator(AudioManager.STREAM_MUSIC, toneVolume)
    private var musicTrack: AudioTrack? = null
    private var musicThread: Thread? = null
    @Volatile private var musicRunning = false

    @Synchronized fun startMusic(volume: Float) {
        stopMusic()
        val sampleRate = 22050
        val samples = sampleRate * 6
        val data = ShortArray(samples)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val beat = (sin(2.0 * PI * 55.0 * t) * 0.18 +
                sin(2.0 * PI * 82.4 * t) * 0.10 +
                sin(2.0 * PI * 110.0 * t) * 0.06)
            val swell = 0.55 + 0.45 * sin(2.0 * PI * t / 6.0)
            data[i] = (beat * swell * volume.coerceIn(0f,1f) * Short.MAX_VALUE).toInt().toShort()
        }
        try {
            val track = AudioTrack(AudioManager.STREAM_MUSIC, sampleRate,
                AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                data.size * 2, AudioTrack.MODE_STATIC)
            track.write(data,0,data.size)
            track.setLoopPoints(0,data.size,-1)
            track.setVolume(volume.coerceIn(0f,1f))
            musicTrack = track
            track.play()
        } catch (_: Exception) { musicTrack = null }
    }

    @Synchronized fun stopMusic() {
        try { musicTrack?.stop(); musicTrack?.release() } catch (_: Exception) {}
        musicTrack = null
    }

    fun effect(kind: String, volume: Float) {
        val v = (volume.coerceIn(0f,1f) * 100).toInt().coerceIn(0,100)
        if (v != toneVolume) {
            synchronized(this) {
                if (v != toneVolume) {
                    tone.release()
                    tone = ToneGenerator(AudioManager.STREAM_MUSIC, v)
                    toneVolume = v
                }
            }
        }
        when(kind) {
            "hit" -> tone.startTone(ToneGenerator.TONE_PROP_BEEP2,100)
            "damage" -> tone.startTone(ToneGenerator.TONE_PROP_NACK,180)
            "block" -> tone.startTone(ToneGenerator.TONE_PROP_ACK,100)
            "pickup" -> tone.startTone(ToneGenerator.TONE_PROP_BEEP,70)
            "level" -> tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,260)
        }
    }

    fun release() {
        stopMusic()
        tone.release()
    }
}
