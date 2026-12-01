package com.example.myapplication.campaign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.myapplication.game.Bug
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random


// Босс 3 уровня: три одинаковых жука с ОДНОЙ общей полоской HP.
// Всегда уязвим только один из них, остальные под щитом. Уязвимый периодически меняется.
// Зелёные кружки здесь, наоборот, вредят игроку: жук, коснувшийся кружка, лечит босса.
// Игрок может убрать кружок тапом (без лечения), пока его не подобрали.

class TripleBossBattle(config: LevelConfig) : BossBattle(config) {

    private val bugCount = 3
    private val bugSpeed = 260f
    private val bossDamage = 1
    private val switchIntervalMin = 3f
    private val switchIntervalMax = 5f

    private val maxOrbs = 3
    private val orbSpawnInterval = 1.5f
    private val orbLifetime = 8f
    private val orbRadius = 55f
    private val orbHeal = 3
    private val orbAttraction = 1.5f
    private val minOrbDistanceFromBugs = 180f

    private var vulnerableId = 0L
    private var switchTimer = 0f
    private var orbTimer = orbSpawnInterval
    private var nextOrbId = 0L

    override val shieldedBugIds: Set<Long>
        get() = bosses.filter { it.id != vulnerableId }.map { it.id }.toSet()

    override fun onStart(bounds: Size) {
        val size = config.bossSize
        repeat(bugCount) { i ->
            val v = randomVelocity()
            bosses += Bug(
                id = i.toLong(),
                position = Offset(
                    (bounds.width - size) * (i + 1) / (bugCount + 1),
                    (bounds.height - size) * (0.3f + 0.2f * i)
                ),
                velocity = v,
                baseVelocity = v,
                size = size,
                imageRes = config.bossImage
            )
        }
        vulnerableId = Random.nextInt(bugCount).toLong()
        switchTimer = nextSwitchInterval()
    }

    override fun handleTap(tap: Offset) {
        val orb = orbs.firstOrNull { it.contains(tap) }
        if (orb != null) {
            orbs.remove(orb)
            return
        }

        val target = bosses.firstOrNull { it.id == vulnerableId }
        if (target != null && target.contains(tap)) {
            damageBoss(bossDamage)
        }
    }

    override fun updateMechanics(dsec: Float, bounds: Size) {
        switchTimer -= dsec
        if (switchTimer <= 0f) {
            switchVulnerable()
            switchTimer = nextSwitchInterval()
        }

        bosses.forEach { b ->
            steerToNearestOrb(b, dsec)
            b.update(dsec, bounds, 1f)
            keepSpeed(b)
        }

        pickUpOrbs()

        orbs.forEach { it.ttl -= dsec }
        orbs.removeAll { it.ttl <= 0f }

        orbTimer -= dsec
        if (orbTimer <= 0f) {
            if (orbs.size < maxOrbs) spawnOrb(bounds)
            orbTimer = orbSpawnInterval
        }
    }

    private fun switchVulnerable() {
        val others = bosses.map { it.id }.filter { it != vulnerableId }
        if (others.isNotEmpty()) vulnerableId = others.random()
    }

    private fun steerToNearestOrb(bug: Bug, dsec: Float) {
        if (orbAttraction <= 0f || orbs.isEmpty()) return
        val c = center(bug)
        val target = orbs.minByOrNull { (it.center - c).getDistance() } ?: return
        val d = target.center - c
        val dist = d.getDistance()
        if (dist < 1f) return
        val desired = d * (bugSpeed / dist)
        val k = (orbAttraction * dsec).coerceIn(0f, 1f)
        bug.velocity = bug.velocity + (desired - bug.velocity) * k
    }

    private fun pickUpOrbs() {
        val iter = orbs.iterator()
        while (iter.hasNext()) {
            val orb = iter.next()
            if (bosses.any { touches(it, orb) }) {
                iter.remove()
                healBoss(orbHeal)
            }
        }
    }

    private fun touches(bug: Bug, orb: Orb): Boolean {
        val nx = orb.center.x.coerceIn(bug.position.x, bug.position.x + bug.size)
        val ny = orb.center.y.coerceIn(bug.position.y, bug.position.y + bug.size)
        return (Offset(nx, ny) - orb.center).getDistance() <= orb.radius
    }

    private fun spawnOrb(bounds: Size) {
        repeat(10) {
            val c = Offset(
                orbRadius + Random.nextFloat() * (bounds.width - 2f * orbRadius),
                orbRadius + Random.nextFloat() * (bounds.height - 2f * orbRadius)
            )
            val farFromBugs = bosses.all { (center(it) - c).getDistance() > minOrbDistanceFromBugs }
            val freeOfOrbs = orbs.none { (it.center - c).getDistance() < orbRadius * 2.2f }
            if (farFromBugs && freeOfOrbs) {
                orbs += Orb(nextOrbId++, c, orbRadius, orbLifetime)
                return
            }
        }
    }

    private fun center(bug: Bug) = Offset(bug.position.x + bug.size / 2f, bug.position.y + bug.size / 2f)

    private fun randomVelocity(): Offset {
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        return Offset(cos(angle) * bugSpeed, sin(angle) * bugSpeed)
    }

    private fun nextSwitchInterval(): Float =
        switchIntervalMin + Random.nextFloat() * (switchIntervalMax - switchIntervalMin)
}
