package com.example.quizapp.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.quizapp.data.model.Flashcard
import com.example.quizapp.data.model.StudyModule
import com.example.quizapp.ui.components.CardImage
import com.example.quizapp.ui.components.SmartTtsHelper
import org.json.JSONObject

internal fun StudySession.practiceCard(card: Flashcard): Flashcard {
    val oriented = present(card)
    return if (oriented.term.isBlank()) oriented.flipped() else oriented
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(module: StudyModule, dictation: Boolean, onBack: () -> Unit) {
    val session = rememberSession(if (dictation) "dictation" else "write", module, null)
    if (session.ask) {
        session.Resume(onBack)
        return
    }
    key(session.generation) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (dictation) "Диктант" else "Письмо") },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                    },
                    actions = { session.Menu() }
                )
            }
        ) { padding ->
            Column(
                Modifier.padding(padding).imePadding().fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (session.base.isEmpty()) Text("В модуле пока нет карточек")
                else PracticeRound(session, dictation, onBack)
            }
        }
    }
}

@Composable
private fun PracticeRound(session: StudySession, dictation: Boolean, onBack: () -> Unit) {
    val saved = session.saved
    var deck by remember { mutableStateOf(session.order()) }
    var index by remember { mutableIntStateOf(saved?.optInt("index") ?: 0) }
    var input by remember { mutableStateOf(saved?.optString("draft").orEmpty()) }
    var submitted by remember { mutableStateOf(saved?.optBoolean("submitted") == true) }
    var retry by remember { mutableStateOf(saved?.optBoolean("retry") == true) }
    val missed = remember { mutableStateListOf<Flashcard>().apply { addAll(session.cards("missed")) } }
    val keyboard = LocalSoftwareKeyboardController.current
    session.Persist {
        JSONObject().putCards("order", deck).putCards("missed", missed)
            .put("index", index).put("draft", input).put("submitted", submitted).put("retry", retry)
            .put("position", if (index == deck.size) "Осталось повторить ${missed.size}"
                else "Карточка ${index + 1} из ${deck.size} • Ошибок ${missed.size}")
    }
    if (index == deck.size) {
        Text("Верно ${deck.size - missed.size} из ${deck.size}", style = MaterialTheme.typography.headlineSmall)
        if (missed.isNotEmpty()) {
            Button(onClick = {
                deck = missed.toList()
                missed.clear()
                index = 0
                retry = true
            }) { Text("Повторить ошибки (${missed.size})") }
        }
        OutlinedButton(onClick = { session.restart() }) { Text("Начать заново") }
        TextButton(onClick = { session.save(null); onBack() }) { Text("Завершить") }
        return
    }

    val original = deck[index]
    val card = session.practiceCard(original)
    val correct = input.trim().equals(card.term.trim(), ignoreCase = true)
    fun checkAnswer() {
        if (submitted) return
        keyboard?.hide()
        submitted = true
        if (!correct) missed.add(original)
    }
    Text(if (retry) "Повтор ошибок" else session.direction.label, style = MaterialTheme.typography.labelLarge)
    LinearProgressIndicator(
        progress = { (index + if (submitted) 1 else 0).toFloat() / deck.size },
        modifier = Modifier.fillMaxWidth()
    )
    Text("${index + 1} / ${deck.size}")
    key(original.id) {
        var hint by remember { mutableStateOf(false) }
        if (dictation && !submitted) {
            DictationAudio(card.term)
            TextButton(onClick = { hint = !hint }) { Text(if (hint) "Скрыть подсказку" else "Подсказка") }
        }
        if (!dictation || hint || submitted) {
            if (card.hasImage && card.imageOnBack) {
                CardImage(card.imagePath, Modifier.fillMaxWidth().height(160.dp), allowFullscreen = true)
            }
            if (card.definition.isNotBlank()) Text(card.definition, style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            readOnly = submitted,
            label = { Text(if (dictation) "Напишите услышанное" else "Ваш ответ") },
            modifier = Modifier.fillMaxWidth().testTag("practice_input"),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) checkAnswer() }),
            isError = submitted && !correct
        )
        if (submitted) {
            Text(if (correct) "Верно" else "Правильный ответ — ${card.term}",
                color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            Button(onClick = {
                input = ""
                submitted = false
                index++
            }) { Text(if (index == deck.lastIndex) "Результаты" else "Далее") }
        } else {
            Button(onClick = { checkAnswer() }, enabled = input.isNotBlank()) { Text("Проверить") }
            TextButton(onClick = { input = ""; checkAnswer() }) { Text("Не знаю") }
        }
    }
}

@Composable
private fun DictationAudio(answer: String) {
    val context = LocalContext.current
    var status by remember { mutableStateOf<Int?>(null) }
    val voice = remember { TextToSpeech(context) { status = it } }
    DisposableEffect(voice) { onDispose { voice.stop(); voice.shutdown() } }
    fun play(rate: Float) {
        voice.setSpeechRate(rate)
        SmartTtsHelper.speakSmart(voice, answer)
    }
    LaunchedEffect(status, answer) {
        if (status == TextToSpeech.SUCCESS) play(1f)
    }
    when (status) {
        null -> Text("Подготовка озвучивания…")
        TextToSpeech.SUCCESS -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { play(1f) }) { Text("Ещё раз") }
            OutlinedButton(onClick = { play(0.65f) }) { Text("Медленно") }
        }
        else -> Text("Озвучивание недоступно. Проверьте настройки синтеза речи Android.")
    }
}
