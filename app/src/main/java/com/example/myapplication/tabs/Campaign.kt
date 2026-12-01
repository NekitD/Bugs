package com.example.myapplication.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.PlayerEntity

private val DoneColor = Color(0xFF2E7D32)
private val LockedColor = Color(0xFF9E9E9E)

@Composable
fun Campaign(
    player: PlayerEntity?,
    onStartLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Кампания",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        if (player == null) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Сначала выберите игрока\nво вкладке «Вход»",
                color = Color.Red,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start
            )
        } else {
            Text(text = "Игрок: ${player.name}", fontSize = 16.sp)
            Spacer(Modifier.height(24.dp))

            for (level in 1..3) {
                LevelNode(
                    level = level,
                    done = player.isLevelDone(level),
                    unlocked = player.isLevelUnlocked(level),
                    onClick = { onStartLevel(level) }
                )
                if (level < 3) {
                    // Соединитель между звеньями: цветной, если текущий уровень пройден
                    Box(
                        modifier = Modifier
                            .padding(start = 33.dp)
                            .width(6.dp)
                            .height(32.dp)
                            .background(if (player.isLevelDone(level)) DoneColor else LockedColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelNode(
    level: Int,
    done: Boolean,
    unlocked: Boolean,
    onClick: () -> Unit
) {
    val circleColor = when {
        done -> DoneColor
        unlocked -> MaterialTheme.colorScheme.primary
        else -> LockedColor
    }
    val symbol = when {
        done -> "✓"
        unlocked -> level.toString()
        else -> "🔒"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(circleColor)
                .clickable(enabled = unlocked, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Column {
            Text(
                text = "Уровень $level",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    done -> "Пройден · нажмите, чтобы пройти снова"
                    unlocked -> "Доступен · нажмите, чтобы начать"
                    else -> "Закрыт · сначала пройдите уровень ${level - 1}"
                },
                fontSize = 14.sp
            )
        }
    }
}