package online.dhiva404.dayora.features.mood

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.Mood
import online.dhiva404.dayora.ui.components.DayoraCard
import online.dhiva404.dayora.ui.components.DayoraEmptyState
import online.dhiva404.dayora.ui.components.ScreenHeader
import online.dhiva404.dayora.ui.components.moodColor
import java.time.LocalDate
import java.time.YearMonth

class MoodViewModel(private val container: AppContainer) : ViewModel() {
    private val today = LocalDate.now().toString()

    init {
        viewModelScope.launch { container.moodRepository.seedIfNeeded() }
    }

    val moods: StateFlow<List<Mood>> = container.moodRepository.observeMoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val counts: StateFlow<Map<String, Int>> =
        container.moodRepository.monthlyMoodCounts(YearMonth.now().toString())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val todayMoodId: StateFlow<String?> = container.diaryRepository.observeEntriesByDate(today)
        .map { list -> list.firstNotNullOfOrNull { it.moodId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun select(mood: Mood) {
        viewModelScope.launch { container.diaryRepository.setMoodForDate(today, mood) }
    }
}

@Composable
fun MoodScreen(container: AppContainer) {
    val vm: MoodViewModel = viewModel { MoodViewModel(container) }
    val moods by vm.moods.collectAsState()
    val counts by vm.counts.collectAsState()
    val todayMoodId by vm.todayMoodId.collectAsState()

    val total = counts.values.sum()
    val moodById = moods.associateBy { it.id }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScreenHeader(title = "Mood", subtitle = "How are you feeling today?")

        if (moods.isEmpty()) {
            DayoraEmptyState(
                icon = Icons.Filled.EmojiEmotions,
                title = "Loading moods",
                message = "One moment…"
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mood picker: 4 per row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    moods.chunked(4).forEach { rowMoods ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowMoods.forEach { mood ->
                                MoodTile(
                                    mood = mood,
                                    selected = mood.id == todayMoodId,
                                    onClick = { vm.select(mood) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // keep tiles the same width on a short last row
                            repeat(4 - rowMoods.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            // Monthly summary
            item {
                DayoraCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("This month", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (total == 0) "No moods logged yet." else "$total moods logged",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        counts.entries.sortedByDescending { it.value }.forEach { (moodId, count) ->
                            val mood = moodById[moodId]
                            val tint = mood?.let { moodColor(it.colorHex) } ?: MaterialTheme.colorScheme.secondary
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(mood?.emoji ?: "•", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(mood?.name ?: moodId, style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { if (total == 0) 0f else count.toFloat() / total },
                                        color = tint,
                                        trackColor = tint.copy(alpha = 0.15f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(MaterialTheme.shapes.extraSmall)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(count.toString(), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodTile(
    mood: Mood,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = moodColor(mood.colorHex)
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(if (selected) tint.copy(alpha = 0.28f) else scheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) tint else scheme.outlineVariant,
                shape = MaterialTheme.shapes.large
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(mood.emoji, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = mood.name,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
