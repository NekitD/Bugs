package com.example.myapplication.campaign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.ViewModel
import com.example.myapplication.game.Bug
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CampaignViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BattleUiState())
    val uiState: StateFlow<BattleUiState> = _uiState.asStateFlow()

    private var battle: BossBattle? = null

    fun startLevel(level: Int, fieldSize: Size) {
        val b = Campaign.createBattle(level)
        b.start(fieldSize)
        battle = b
        publish(b)
    }

    fun update(deltaSec: Float, fieldSize: Size) {
        val b = battle ?: return
        b.update(deltaSec, fieldSize)
        publish(b)
    }

    fun onTap(offset: Offset) {
        val b = battle ?: return
        b.onTap(offset)
        publish(b)
    }

    fun reset() {
        battle = null
        _uiState.value = BattleUiState()
    }

    private fun publish(b: BossBattle) {
        _uiState.value = BattleUiState(
            started = true,
            level = b.config.level,
            status = b.status,
            timeLeft = b.timeLeft,
            bossHp = b.bossHp,
            bossMaxHp = b.config.bossMaxHp,
            shield = b.shield,
            shieldMax = b.shieldMax,
            boss = b.boss?.copy(),
            minions = b.minions.map { it.copy() },
            orbs = b.orbs.map { it.copy() },
            bosses = b.bosses.map { it.copy() },
            shieldedIds = b.shieldedBugIds
        )
    }
}

data class BattleUiState(
    val started: Boolean = false,
    val level: Int = 0,
    val status: BattleStatus = BattleStatus.RUNNING,
    val timeLeft: Float = 0f,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 1,
    val shield: Int = 0,
    val shieldMax: Int = 0,
    val boss: Bug? = null,
    val minions: List<Bug> = emptyList(),
    val orbs: List<Orb> = emptyList(),
    val bosses: List<Bug> = emptyList(),
    val shieldedIds: Set<Long> = emptySet()
)
