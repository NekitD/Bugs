package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.myapplication.game.GameScreen
import com.example.myapplication.tabs.Authors
import com.example.myapplication.tabs.RegistrationForm
import com.example.myapplication.tabs.Rules
import com.example.myapplication.tabs.Settings
import com.example.myapplication.tabs.SettingsData
import com.example.myapplication.ui.theme.MyApplicationTheme
import androidx.compose.runtime.mutableIntStateOf
import com.example.myapplication.tabs.PlayerSelect
import com.example.myapplication.data.PlayerEntity
import com.example.myapplication.database.AppDatabase
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import com.example.myapplication.database.GameSessionEntity
import kotlinx.coroutines.Dispatchers
import com.example.myapplication.database.RecordRow
import com.example.myapplication.tabs.Records
import androidx.compose.foundation.background
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.Build
import android.widget.RemoteViews
import com.example.myapplication.gold.GoldWidgetProvider
import com.example.myapplication.tabs.CampaignTab
import android.widget.Toast
import com.example.myapplication.campaign.Campaign
import com.example.myapplication.campaign.CampaignBattleScreen
import androidx.compose.runtime.saveable.rememberSaveable


class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 35) {
            val appWidgetManager = AppWidgetManager.getInstance(this)
            val componentName = ComponentName(this, GoldWidgetProvider::class.java)
            val preview = RemoteViews(packageName, R.layout.widget_gold)
            appWidgetManager.setWidgetPreview(
                componentName,
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                preview
            )
        }
        setContent {
            MyApplicationTheme {
                MainScreen()
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val tabs = listOf(
        "Регистрация", "Вход", "Жуки", "Кампания", "Правила",
        "Рекорды", "Авторы", "Настройки"
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getInstance(context) }

    val pagerState = rememberPagerState(pageCount = { tabs.size })

    var settings by remember { mutableStateOf(SettingsData()) }
    var currentPlayerId by rememberSaveable { mutableStateOf<Long?>(null) }


    var players by remember { mutableStateOf<List<PlayerEntity>>(emptyList()) }
    var records by remember { mutableStateOf<List<RecordRow>>(emptyList()) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var activeLevel by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(refreshKey) {
        withContext(Dispatchers.IO) {
            players = db.playerDao().getAllOnce()
            records = db.gameSessionDao().getRecordsOnce()
        }
    }

    val currentPlayer = players.firstOrNull { it.id == currentPlayerId }
    fun completeLevel(level: Int) {
        val p = currentPlayer ?: return
        scope.launch {
            withContext(Dispatchers.IO) {
                db.playerDao().update(p.withLevelDone(level))
            }
            refreshKey++
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        text = { Text(title) }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> RegistrationForm(
                        onRegistered = { id ->
                            currentPlayerId = id
                            refreshKey++
                            scope.launch { pagerState.animateScrollToPage(1) }
                        }
                    )
                    1 -> PlayerSelect(
                        players = players,
                        currentPlayerId = currentPlayerId,
                        onSelect = { id ->
                            currentPlayerId = id
                            scope.launch { pagerState.animateScrollToPage(2) }
                        },
                        onGoToRegistration = {
                            scope.launch { pagerState.animateScrollToPage(0) }
                        }
                    )
                    2 -> GameScreen(
                        settings = settings,
                        playerName = currentPlayer?.name,
                        onGameOver = { score ->
                            if (currentPlayerId != null) {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        db.gameSessionDao().insert(
                                            GameSessionEntity(
                                                playerId = currentPlayerId!!,
                                                score = score,
                                                difficulty = currentPlayer?.difficulty ?: 1,
                                                finishedAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                    refreshKey++
                                }
                            }
                        }
                    )
                    3 -> {
                        val level = activeLevel
                        if (level == null) {
                            CampaignTab(
                                player = currentPlayer,
                                onStartLevel = { l ->
                                    if (l in Campaign.implementedLevels) {
                                        activeLevel = l
                                    } else {
                                        Toast.makeText(context, "Уровень пока в разработке", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        } else {
                            CampaignBattleScreen(
                                level = level,
                                onFinished = { won -> if (won) completeLevel(level) },
                                onExit = { activeLevel = null }
                            )
                        }
                    }
                    4 -> Rules()
                    5 -> Records(records = records)
                    6 -> Authors()
                    7 -> Settings(
                        currentSet = settings,
                        onSettingsChange = { settings = it }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MyApplicationTheme {
        MainScreen()
    }
}


@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello World! From $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MyApplicationTheme {
        Greeting("Android")
    }
}

