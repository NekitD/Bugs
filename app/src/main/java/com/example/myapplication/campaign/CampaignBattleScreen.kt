package com.example.myapplication.campaign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.game.Bug
import org.koin.androidx.compose.koinViewModel
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun CampaignBattleScreen(
    level: Int,
    onFinished: (won: Boolean) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CampaignViewModel = koinViewModel()
) {
    val config = remember(level) { Campaign.config(level) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var fieldSize by remember { mutableStateOf(Size.Zero) }

    val inBattle = uiState.started && uiState.level == level
    val running = inBattle && uiState.status == BattleStatus.RUNNING

    // Игровой цикл
    LaunchedEffect(running, fieldSize) {
        if (!running || fieldSize == Size.Zero) return@LaunchedEffect
        var lastFrame = 0L
        while (viewModel.uiState.value.status == BattleStatus.RUNNING) {
            withFrameNanos { now ->
                if (lastFrame == 0L) lastFrame = now
                val deltaSec = ((now - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
                lastFrame = now
                viewModel.update(deltaSec, fieldSize)
            }
        }
    }

    // Бой закончился
    LaunchedEffect(uiState.status, inBattle) {
        if (inBattle && uiState.status != BattleStatus.RUNNING) {
            onFinished(uiState.status == BattleStatus.WON)
        }
    }

    val bossBitmap = ImageBitmap.imageResource(config.bossImage)
    val bug1 = ImageBitmap.imageResource(R.drawable.bug1)
    val bug2 = ImageBitmap.imageResource(R.drawable.bug2)
    val bug3 = ImageBitmap.imageResource(R.drawable.bug3)
    val bug4 = ImageBitmap.imageResource(R.drawable.bug4)
    val bitmaps: Map<Int, ImageBitmap> = remember(config) {
        mapOf(
            config.bossImage to bossBitmap,
            R.drawable.bug1 to bug1,
            R.drawable.bug2 to bug2,
            R.drawable.bug3 to bug3,
            R.drawable.bug4 to bug4
        )
    }

    val hp = if (inBattle) uiState.bossHp else config.bossMaxHp
    val maxHp = if (inBattle) uiState.bossMaxHp else config.bossMaxHp
    val time = if (inBattle) uiState.timeLeft else config.timeLimit

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // полоска HP
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${config.title}: $hp / $maxHp",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Время: ${ceil(time).toInt()} с",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (time < 10f) Color.Red else Color.Unspecified
                    )
                }
                LinearProgressIndicator(
                    progress = { (hp.toFloat() / maxHp).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    color = Color(0xFFD32F2F),
                    trackColor = Color(0xFFBDBDBD)
                )
                if (inBattle && uiState.shieldMax > 0) {
                    if (uiState.shield > 0) {
                        Text(
                            text = "Щит: ${uiState.shield} / ${uiState.shieldMax} — бейте по боссу!",
                            color = Color(0xFF1976D2),
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "Щит пробит! Бейте жучков!",
                            color = Color(0xFFE65100),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Поле
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(running) {
                        detectTapGestures { offset ->
                            if (running) viewModel.onTap(offset)
                        }
                    }
            ) {
                Image(
                    painter = painterResource(config.background),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { fieldSize = it.toSize() }
                ) {
                    uiState.orbs.forEach { o ->
                        val alpha = o.ttl.coerceIn(0.3f, 1f)
                        drawCircle(Color(0xFF43A047).copy(alpha = alpha), o.radius, o.center)
                        drawCircle(
                            Color(0xFFA5D6A7).copy(alpha = alpha), o.radius, o.center,
                            style = Stroke(width = 5f)
                        )
                    }
                    val boss = uiState.boss
                    if (boss != null) {
                        drawBug(boss, bitmaps[boss.imageRes] ?: bossBitmap)

                        if (uiState.shield > 0 && uiState.shieldMax > 0) {
                            val center = Offset(
                                boss.position.x + boss.size / 2f,
                                boss.position.y + boss.size / 2f
                            )
                            val ratio = uiState.shield.toFloat() / uiState.shieldMax
                            val radius = boss.size * 0.72f
                            drawCircle(
                                Color(0xFF42A5F5).copy(alpha = 0.2f + 0.3f * ratio),
                                radius,
                                center
                            )
                            drawCircle(Color(0xFF90CAF9), radius, center, style = Stroke(width = 6f))
                        }
                    }
                    uiState.bosses.forEach { b ->
                        drawBug(b, bitmaps[b.imageRes] ?: bossBitmap)
                        if (b.id in uiState.shieldedIds) {
                            val center = Offset(
                                b.position.x + b.size / 2f,
                                b.position.y + b.size / 2f
                            )
                            val radius = b.size * 0.72f
                            drawCircle(Color(0xFF42A5F5).copy(alpha = 0.35f), radius, center)
                            drawCircle(Color(0xFF90CAF9), radius, center, style = Stroke(width = 6f))
                        }
                    }
                    uiState.minions.forEach { m ->
                        drawBug(m, bitmaps[m.imageRes] ?: bossBitmap)
                    }
                }

                // Сообщения
                if (!running) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                when {
                                    inBattle && uiState.status == BattleStatus.WON -> {
                                        Text(
                                            text = "Победа!",
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2E7D32)
                                        )
                                        Text("Уровень $level пройден")
                                        Button(onClick = { viewModel.startLevel(level, fieldSize) }) {
                                            Text("Пройти ещё раз")
                                        }
                                    }
                                    inBattle && uiState.status == BattleStatus.LOST -> {
                                        Text(
                                            text = "Время вышло",
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Red
                                        )
                                        Text("У босса осталось ${uiState.bossHp} HP")
                                        Button(onClick = { viewModel.startLevel(level, fieldSize) }) {
                                            Text("Попробовать снова")
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = "Уровень $level: ${config.title}",
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = config.hint,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { viewModel.startLevel(level, fieldSize) },
                                            enabled = fieldSize != Size.Zero
                                        ) {
                                            Text("Начать бой")
                                        }
                                    }
                                }
                                OutlinedButton(onClick = {
                                    viewModel.reset()
                                    onExit()
                                }) {
                                    Text("К карте")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBug(bug: Bug, bitmap: ImageBitmap) {
    drawImage(
        image = bitmap,
        dstOffset = IntOffset(bug.position.x.roundToInt(), bug.position.y.roundToInt()),
        dstSize = IntSize(bug.size.roundToInt(), bug.size.roundToInt())
    )
}
