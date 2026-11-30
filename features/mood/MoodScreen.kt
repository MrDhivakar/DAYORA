package online.dhiva404.dayora.features.mood

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.Mood
import java.time.LocalDate
import java.time.YearMonth

class MoodViewModel(private val container: AppContainer) : ViewModel() {
    val moods = container.moodRepository.observeMoods()
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())
    val counts = container.moodRepository.monthlyMoodCounts(YearMonth.now().toString())
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyMap())

    fun selectMood(mood: Mood) {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val existing = container.diaryRepository.observeEntriesByDate(today)
            // Create or update a lightweight mood entry for today
            container.diaryRepository.saveEntry(
                online.dhiva404.dayora.database.DiaryEntry(
                    title = "Mood: ${mood.name}",
                    content = "",
                    entryDate = today,
                    moodId = mood.id
                ),
                emptyList()
            )
        }
    }
}

@Composable
fun MoodScreen(container: AppContainer) {
    val vm: MoodViewModel = viewModel { MoodViewModel(container) }
    val moods by vm.moods.collectAsState()
    val counts by vm.counts.collectAsState()

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("How are you feeling?", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                items(moods) { mood ->
                    Card(onClick = { vm.selectMood(mood) }) {
                        Column(Modifier.padding(20.dp)) {
                            Text(mood.emoji, style = MaterialTheme.typography.displayLarge)
                            Text(mood.name, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("This month", style = MaterialTheme.typography.titleLarge)
            counts.forEach { (moodId, count) ->
                val mood = moods.find { it.id == moodId }
                Text("${mood?.emoji ?: ""} ${mood?.name ?: moodId}: $count")
            }
        }
    }
}