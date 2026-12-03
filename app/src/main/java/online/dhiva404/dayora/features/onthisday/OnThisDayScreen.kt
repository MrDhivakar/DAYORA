package online.dhiva404.dayora.features.onthisday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.ui.components.DayoraEmptyState
import online.dhiva404.dayora.ui.components.DayoraTopBar
import online.dhiva404.dayora.ui.components.EntryCard
import online.dhiva404.dayora.ui.components.rememberMoodMap
import online.dhiva404.dayora.ui.navigation.openEditor
import online.dhiva404.dayora.ui.navigation.openEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun OnThisDayScreen(container: AppContainer, navController: NavController) {
    val today = LocalDate.now()
    val monthDay = today.format(DateTimeFormatter.ofPattern("MM-dd"))
    val entries by remember(monthDay) { container.diaryRepository.observeOnThisDay(monthDay) }
        .collectAsState(initial = emptyList())
    val moods = rememberMoodMap(container)

    // Only memories from previous years; today's own entries belong to the diary.
    val memories = remember(entries) { entries.filter { it.entryDate.take(4) != today.year.toString() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DayoraTopBar(title = "On this day", onBack = { navController.popBackStack() }) }
    ) { padding ->
        if (memories.isEmpty()) {
            DayoraEmptyState(
                icon = Icons.Filled.History,
                title = "No memories yet",
                message = "Entries you write on ${today.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))} " +
                    "will come back to you here every year.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(memories, key = { it.id }) { entry ->
                    val years = today.year - (entry.entryDate.take(4).toIntOrNull() ?: today.year)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (years == 1) "1 year ago" else "$years years ago",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        EntryCard(
                            entry = entry,
                            mood = entry.moodId?.let { moods[it] },
                            onClick = { navController.openEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}
