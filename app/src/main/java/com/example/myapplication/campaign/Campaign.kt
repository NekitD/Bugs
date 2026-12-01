package com.example.myapplication.campaign

import androidx.annotation.DrawableRes
import com.example.myapplication.R

data class LevelConfig(
    val level: Int,
    val title: String,
    val hint: String,
    val timeLimit: Float,
    val bossMaxHp: Int,
    val bossSize: Float,
    @DrawableRes val bossImage: Int,
    @DrawableRes val background: Int
)

object Campaign {
    const val LEVEL_COUNT = 3

    val implementedLevels = setOf(1, 2, 3)

    fun config(level: Int): LevelConfig = when (level) {
        1 -> LevelConfig(
            level = 1,
            title = "Броненосец",
            hint = "Тапы по боссу пробивают его щит. " +
                    "Когда щит пробит, из босса вылезают жучки: " +
                    "каждый тап по жучку отнимает у босса 1 HP. " +
                    "Успейте убить босса до конца времени!",
            timeLimit = 60f,
            bossMaxHp = 40,
            bossSize = 380f,
            bossImage = R.drawable.boss1,
            background = R.drawable.cback1
        )
        2 -> LevelConfig(
            level = 2,
            title = "Проныра",
            hint = "Босс маленький и очень быстрый: каждый тап по нему отнимает 1 HP. " +
                    "Зелёные кружки лечат босса на 1 HP, не задевайте их!",
            timeLimit = 45f,
            bossMaxHp = 75,
            bossSize = 140f,
            bossImage = R.drawable.golden,
            background = R.drawable.cback2
        )
        3 -> LevelConfig(
            level = 3,
            title = "Триумвират",
            hint = "Три жука делят одну полоску HP, но уязвим только один, без щита. " +
                    "Уязвимый жук периодически меняется, следите, кого бьёте! " +
                    "Зелёные кружки, которые подбирают жуки, лечат босса: тапайте их первыми.",
            timeLimit = 60f,
            bossMaxHp = 100,
            bossSize = 250f,
            bossImage = R.drawable.boss3,
            background = R.drawable.cback3
        )
        else -> throw IllegalArgumentException("Нет конфигурации для уровня $level")
    }

    fun createBattle(level: Int): BossBattle = when (level) {
        1 -> ShieldBossBattle(config(1))
        2 -> SpeedBossBattle(config(2))
        3 -> TripleBossBattle(config(3))
        else -> throw IllegalArgumentException("Уровень $level ещё не реализован")
    }
}
