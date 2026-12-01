package com.example.myapplication.campaign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.myapplication.R
import com.example.myapplication.game.Bug
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random


// Босс 1 уровня.
// Тап по боссу урона не наносит, а пробивает щит (целое число ударов).
// Пробили щит -> из босса постепенно вылезает волна жучков; каждый убивается одним тапом
// и отнимает у босса minionDamage HP. Когда волна уничтожена, щит восстанавливается.

class ShieldBossBattle(config: LevelConfig) : BossBattle(config) {

    private val shieldCapacity = 12
    private val minionsPerWave = 12
    private val minionSpawnInterval = 0.35f
    private val minionSize = 100f
    private val minionDamage = 1
    private val bossVelocity = Offset(90f, 70f)

    private val minionImages = listOf(
        R.drawable.bug1, R.drawable.bug2, R.drawable.bug3, R.drawable.bug4
    )

    private var shieldHp = shieldCapacity
    private var minionsLeftToSpawn = 0
    private var spawnTimer = 0f
    private var nextId = 0L

    override val shield: Int get() = shieldHp
    override val shieldMax: Int get() = shieldCapacity

    override fun onStart(bounds: Size) {
        val size = config.bossSize
        boss = Bug(
            id = -1L,
            position = Offset((bounds.width - size) / 2f, (bounds.height - size) / 3f),
            velocity = bossVelocity,
            baseVelocity = bossVelocity,
            size = size,
            imageRes = config.bossImage
        )
    }

    override fun handleTap(tap: Offset) {
        val hit = minions.firstOrNull { it.alive && it.contains(tap) }
        if (hit != null) {
            hit.alive = false
            damageBoss(minionDamage)
            return
        }
        val b = boss ?: return
        if (shieldHp > 0 && b.contains(tap)) {
            shieldHp--
            if (shieldHp == 0) startWave()
        }
    }

    override fun updateMechanics(dsec: Float, bounds: Size) {
        boss?.let {
            it.update(dsec, bounds, 1f)
            keepSpeed(it)
        }

        if (minionsLeftToSpawn > 0) {
            spawnTimer -= dsec
            if (spawnTimer <= 0f) {
                spawnMinion()
                minionsLeftToSpawn--
                spawnTimer = minionSpawnInterval
            }
        }

        minions.forEach {
            it.update(dsec, bounds, 1f)
            keepSpeed(it)
        }
        minions.removeAll { !it.alive }

        if (shieldHp == 0 && minionsLeftToSpawn == 0 && minions.isEmpty()) {
            shieldHp = shieldCapacity
        }
    }

    private fun startWave() {
        minionsLeftToSpawn = minionsPerWave
        spawnTimer = 0f
    }

    private fun spawnMinion() {
        val b = boss ?: return
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        val speed = 250f + Random.nextFloat() * 130f
        val v = Offset(cos(angle) * speed, sin(angle) * speed)
        val cx = b.position.x + b.size / 2f
        val cy = b.position.y + b.size / 2f
        minions += Bug(
            id = nextId++,
            position = Offset(cx - minionSize / 2f, cy - minionSize / 2f),
            velocity = v,
            baseVelocity = v,
            size = minionSize,
            imageRes = minionImages.random()
        )
    }
}
