package com.example.myapplication.campaign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.myapplication.game.Bug
import kotlin.math.hypot

enum class BattleStatus { RUNNING, WON, LOST }

abstract class BossBattle(val config: LevelConfig) {

    var timeLeft: Float = config.timeLimit
        private set
    var bossHp: Int = config.bossMaxHp
        private set
    var status: BattleStatus = BattleStatus.RUNNING
        private set

    var boss: Bug? = null
        protected set

    val minions = mutableListOf<Bug>()

    val orbs = mutableListOf<Orb>()

    val bosses = mutableListOf<Bug>()
    open val shieldedBugIds: Set<Long> get() = emptySet()

    open val shield: Int get() = 0
    open val shieldMax: Int get() = 0

    fun start(bounds: Size) {
        onStart(bounds)
    }

    fun update(dsec: Float, bounds: Size) {
        if (status != BattleStatus.RUNNING) return
        timeLeft -= dsec
        updateMechanics(dsec, bounds)
        checkEnd()
    }

    fun onTap(tap: Offset) {
        if (status != BattleStatus.RUNNING) return
        handleTap(tap)
        checkEnd()
    }

    protected fun damageBoss(amount: Int) {
        bossHp = (bossHp - amount).coerceAtLeast(0)
    }

    protected fun healBoss(amount: Int) {
        bossHp = (bossHp + amount).coerceAtMost(config.bossMaxHp)
    }

    protected fun keepSpeed(bug: Bug) {
        val cur = hypot(bug.velocity.x, bug.velocity.y)
        val base = hypot(bug.baseVelocity.x, bug.baseVelocity.y)
        if (cur > 0.001f) bug.velocity = bug.velocity * (base / cur)
    }

    protected abstract fun onStart(bounds: Size)
    protected abstract fun updateMechanics(dsec: Float, bounds: Size)
    protected abstract fun handleTap(tap: Offset)

    private fun checkEnd() {
        if (bossHp <= 0) {
            status = BattleStatus.WON
        } else if (timeLeft <= 0f) {
            timeLeft = 0f
            status = BattleStatus.LOST
        }
    }
}
