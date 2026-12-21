package com.example.quizapp.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.quizapp.data.model.StudyModule
import com.example.quizapp.ui.components.FlashcardView
import com.example.quizapp.ui.components.SmartTtsHelper
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(module: StudyModule, onBack: () -> Unit) {
    val session = rememberSession("browse", module, null)
    if (session.ask) {
        session.Resume(onBack)
        return
    }
    val context = LocalContext.current
    val voice = remember { TextToSpeech(context) {} }
    DisposableEffect(voice) { onDispose { voice.shutdown() } }
    key(session.generation) {
        val deck = remember { session.order() }
        var index by remember { mutableIntStateOf(session.saved?.optInt("index") ?: 0) }
        var seen by remember { mutableIntStateOf(session.saved?.optInt("seen") ?: 1) }
        var finished by remember { mutableStateOf(false) }
        fun move(delta: Int) {
            voice.stop()
            if (index + delta >= deck.size) finished = true
            else {
                index = (index + delta).coerceAtLeast(0)
                seen = maxOf(seen, index + 1)
            }
        }
        if (deck.isNotEmpty()) {
            LaunchedEffect(index) {
                session.save(JSONObject().putCards("order", deck).put("index", index).put("seen", seen)
                    .put("position", "Просмотрено $seen из ${deck.size} • Карточка ${index + 1}"))
            }
        }
        Scaffold(topBar = {
            TopAppBar(
                title = { Text("Просмотр") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                actions = { session.Menu() }
            )
        }) { padding ->
            Column(Modifier.padding(padding).padding(16.dp).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (deck.isEmpty()) {
                    Text("В модуле пока нет карточек")
                    return@Column
                }
                Text("${index + 1} / ${deck.size}", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { seen.toFloat() / deck.size }, modifier = Modifier.fillMaxWidth())
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    key(index, finished) {
                        var flipped by remember { mutableStateOf(false) }
                        FlashcardView(
                            card = session.present(deck[index]), isFlipped = flipped, onFlip = { flipped = !flipped },
                            onSwipeLeft = { move(1) }, onSwipeRight = { move(-1) },
                            onSpeak = { SmartTtsHelper.speakSmart(voice, it) }, browsing = true
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { move(-1) }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("Назад") }
                    Button(onClick = { move(1) }, modifier = Modifier.weight(1f)) {
                        Text(if (index == deck.lastIndex) "Завершить" else "Далее")
                    }
                }
            }
        }
        if (finished) {
            AlertDialog(
                onDismissRequest = { finished = false },
                title = { Text("Все карточки просмотрены") },
                confirmButton = { TextButton(onClick = { session.save(null); onBack() }) { Text("Готово") } },
                dismissButton = { TextButton(onClick = { session.restart() }) { Text("Начать заново") } }
            )
        }
    }
}
