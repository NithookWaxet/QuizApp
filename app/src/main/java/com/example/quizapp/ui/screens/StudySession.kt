package com.example.quizapp.ui.screens

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.collect
import com.example.quizapp.data.model.*
import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject.ids(name: String): List<String> {
    val array = optJSONArray(name) ?: return emptyList()
    return List(array.length()) { array.getString(it) }
}

internal fun JSONObject.putCards(name: String, cards: List<Flashcard>) =
    put(name, JSONArray(cards.map { it.id }))

internal enum class Direction(val label: String) {
    TERM_FIRST("Термин → определение"),
    DEFINITION_FIRST("Определение → термин"),
    MIXED("В обе стороны")
}

internal fun Flashcard.flipped() = copy(
    term = definition, definition = term, imageOnBack = !imageOnBack
)

internal class StudySession(
    private val prefs: SharedPreferences,
    private val key: String,
    val base: List<Flashcard>,
    val enabled: Boolean,
    private val defaultDirection: Direction = Direction.TERM_FIRST
) {
    private val byId = base.associateBy { it.id }
    private val source = base.map { it.id }
    var saved = if (enabled) prefs.getString(key, null)?.let { raw ->
        runCatching { JSONObject(raw) }.getOrNull()?.takeIf { it.ids("source") == source }
    } else null
        private set
    var shuffled = enabled && prefs.getBoolean("$key.shuffle", false)
        private set
    var direction = Direction.entries.find { it.name == prefs.getString("$key.direction", null) } ?: defaultDirection
        private set
    private var seed = saved?.optInt("seed") ?: kotlin.random.Random.nextInt()

    fun reverse(card: Flashcard): Boolean {
        if (!enabled) return false
        val termFirst = when (direction) {
            Direction.TERM_FIRST -> true
            Direction.DEFINITION_FIRST -> false
            Direction.MIXED -> kotlin.random.Random(seed xor card.id.hashCode()).nextBoolean()
        }
        return termFirst != (defaultDirection == Direction.TERM_FIRST)
    }

    fun present(card: Flashcard) = if (reverse(card)) card.flipped() else card

    var generation by mutableIntStateOf(0)
        private set
    var ask by mutableStateOf(saved != null)
    fun cards(name: String) = saved?.ids(name).orEmpty().mapNotNull(byId::get)
    fun order() = cards("order").ifEmpty { if (shuffled) base.shuffled() else base }

    fun restart(random: Boolean = shuffled, side: Direction = direction) {
        direction = side
        seed = kotlin.random.Random.nextInt()
        prefs.edit().remove(key).putBoolean("$key.shuffle", random).putString("$key.direction", side.name).apply()
        saved = null
        shuffled = random
        ask = false
        generation++
    }

    fun save(state: JSONObject?) {
        if (!enabled) return
        val raw = state?.put("seed", seed)?.put("source", JSONArray(source))?.toString()
        if (prefs.getString(key, null) != raw) prefs.edit().putString(key, raw).apply()
    }
}

@Composable
internal fun rememberSession(mode: String, module: StudyModule, subset: List<Flashcard>?, enabled: Boolean = true): StudySession {
    val context = LocalContext.current
    return remember(mode, module.id, subset, enabled) {
        val prefs = context.getSharedPreferences("study_sessions", 0)
        val scope = if (subset.isNullOrEmpty()) "all" else "subset"
        val side = if (mode in setOf("Learn", "write", "dictation")) Direction.DEFINITION_FIRST else Direction.TERM_FIRST
        StudySession(prefs, "$mode:$scope:${module.id}", subset?.takeIf { it.isNotEmpty() } ?: module.cards, enabled, side)
    }
}

@Composable
internal fun StudySession.Resume(onBack: () -> Unit) {
    val position = saved?.optString("position").orEmpty()
    AlertDialog(
        onDismissRequest = onBack,
        title = { Text("Продолжить с места остановки?") },
        text = { Text(position) },
        confirmButton = { TextButton(onClick = { ask = false }) { Text("Продолжить") } },
        dismissButton = { TextButton(onClick = { restart() }) { Text("Начать заново") } }
    )
}

@Composable
internal fun StudySession.Menu() {
    if (!enabled) return
    var open by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(direction) }
    var pending by remember { mutableStateOf<Boolean?>(null) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, "Порядок карточек и перезапуск")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(false to "По порядку", true to "Вперемешку").forEach { (random, label) ->
                DropdownMenuItem(
                    text = { Text(if (shuffled == random) "✓ $label" else label) },
                    onClick = {
                        open = false
                        if (random != shuffled) pending = random
                    }
                )
            }
            HorizontalDivider()
            Direction.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(if (option == direction) "✓ ${option.label}" else option.label) },
                    onClick = {
                        open = false
                        if (option != direction) {
                            side = option
                            pending = shuffled
                        }
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Начать заново") }, onClick = { open = false; pending = shuffled })
        }
    }
    pending?.let { random ->
        AlertDialog(
            onDismissRequest = { pending = null; side = direction },
            title = { Text(if (random) "Начать заново вперемешку?" else "Начать заново по порядку?") },
            text = { Text("${side.label}\nТекущая позиция сбросится. Статусы карточек сохранятся.") },
            confirmButton = { TextButton(onClick = { pending = null; restart(random, side) }) { Text("Начать заново") } },
            dismissButton = { TextButton(onClick = { pending = null; side = direction }) { Text("Отмена") } }
        )
    }
}

@Composable
internal fun ResetMasteryDialog(module: StudyModule, reset: (Set<CardMasteryStatus>) -> Unit, close: () -> Unit) {
    var selected by remember { mutableStateOf(emptySet<CardMasteryStatus>()) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Сбросить прогресс?") },
        text = {
            Column {
                Text("Выбранные карточки перейдут в «Не изучено». Их расписание повторений будет сброшено.")
                listOf(CardMasteryStatus.LEARNING to "Изучено", CardMasteryStatus.MASTERED to "Усвоено").forEach { (status, label) ->
                    val count = module.cards.count { it.status == status }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(status in selected, enabled = count > 0, onCheckedChange = {
                            selected = if (it) selected + status else selected - status
                        })
                        Text("$label ($count)")
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = selected.isNotEmpty(), onClick = { reset(selected); close() }) { Text("Сбросить") } },
        dismissButton = { TextButton(onClick = close) { Text("Отмена") } }
    )
}

@Composable
internal fun StudySession.Persist(snapshot: () -> JSONObject?) {
    if (enabled) LaunchedEffect(this, generation) {
        snapshotFlow(snapshot).collect { save(it) }
    }
}

internal fun Flashcard.baselineJson() = JSONObject()
    .put("id", id).put("score", masteryScore).put("mastered", isMastered)
    .put("reviews", reviewCount).put("needs", needsReview).put("last", lastStudiedTimestamp)
    .put("ease", easeFactor.toDouble()).put("interval", intervalDays)
    .put("repetitions", repetitions).put("lapses", lapses).put("next", nextReviewTimestamp)

internal fun StudySession.baseline(): Flashcard? {
    val data = saved?.optJSONObject("baseline") ?: return null
    return base.find { it.id == data.optString("id") }?.copy(
        masteryScore = data.getInt("score"), isMastered = data.getBoolean("mastered"),
        reviewCount = data.getInt("reviews"), needsReview = data.getBoolean("needs"),
        lastStudiedTimestamp = data.getLong("last"), easeFactor = data.getDouble("ease").toFloat(),
        intervalDays = data.getInt("interval"), repetitions = data.getInt("repetitions"),
        lapses = data.getInt("lapses"), nextReviewTimestamp = data.getLong("next")
    )
}
