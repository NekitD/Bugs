package com.example.myapplication.campaign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.myapplication.game.Bug
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random


// Босс 2 уровня: маленький и очень быстрый.
// Тап по боссу отнимает у него 1 HP. На поле появляются зелёные кружки:
// тап по кружку лечит босса на 1 HP. Нужно попасть по боссу и не задеть кружок.
// Если тап пришёлся и на босса, и на кружок, засчитывается босс (он нарисован сверху).

class SpeedBossBattle(config: LevelConfig) : BossBattle(config) {

    private val bossSpeed = 520f
    private val turnIntervalMin = 0.5f
    private val turnIntervalMax = 1.3f
    private val hitSlop = 12f
    private val bossDamage = 1

    private val maxOrbs = 10
    private val orbSpawnInterval = 1.5f
    private val orbLifetime = 10f
    private val orbRadius = 55f
    private val orbHeal = 1
    private val minOrbDistanceFromBoss = 250f

    private var turnTimer = 0f
    private var orbTimer = orbSpawnInterval
    private var nextId = 0L

    override fun onStart(bounds: Size) {
        val size = config.bossSize
        val v = randomVelocity()
        boss = Bug(
            id = -1L,
            position = Offset((bounds.width - size) / 2f, (bounds.height - size) / 2f),
            velocity = v,
            baseVelocity = v,
            size = size,
            imageRes = config.bossImage
        )
        turnTimer = nextTurnInterval()
    }

    override fun handleTap(tap: Offset) {
        val b = boss ?: return

        val onBoss = tap.x in (b.position.x - hitSlop)..(b.position.x + b.size + hitSlop) &&
                tap.y in (b.position.y - hitSlop)..(b.position.y + b.size + hitSlop)
        if (onBoss) {
            damageBoss(bossDamage)
            return
        }

        val orb = orbs.firstOrNull { it.contains(tap) }
        if (orb != null) {
            orbs.remove(orb)
            healBoss(orbHeal)
        }
    }

    override fun updateMechanics(dsec: Float, bounds: Size) {
        boss?.let { b ->
            turnTimer -= dsec
            if (turnTimer <= 0f) {
                b.velocity = randomVelocity()
                turnTimer = nextTurnInterval()
            }
            b.update(dsec, bounds, 1f)
            keepSpeed(b)
        }

        orbs.forEach { it.ttl -= dsec }
        orbs.removeAll { it.ttl <= 0f }

        orbTimer -= dsec
        if (orbTimer <= 0f) {
            if (orbs.size < maxOrbs) spawnOrb(bounds)
            orbTimer = orbSpawnInterval
        }
    }

    private fun spawnOrb(bounds: Size) {
        val b = boss ?: return
        val bossCenter = Offset(b.position.x + b.size / 2f, b.position.y + b.size / 2f)
        repeat(10) {
            val c = Offset(
                orbRadius + Random.nextFloat() * (bounds.width - 2f * orbRadius),
                orbRadius + Random.nextFloat() * (bounds.height - 2f * orbRadius)
            )
            val farFromBoss = (c - bossCenter).getDistance() > minOrbDistanceFromBoss
            val freeOfOrbs = orbs.none { (it.center - c).getDistance() < orbRadius * 2.2f }
            if (farFromBoss && freeOfOrbs) {
                orbs += Orb(nextId++, c, orbRadius, orbLifetime)
                return
            }
        }
    }

    private fun randomVelocity(): Offset {
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        return Offset(cos(angle) * bossSpeed, sin(angle) * bossSpeed)
    }

    private fun nextTurnInterval(): Float =
        turnIntervalMin + Random.nextFloat() * (turnIntervalMax - turnIntervalMin)
}
