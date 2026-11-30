package online.dhiva404.dayora.features.timeline

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.features.home.EntryCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TimelineScreen(container: AppContainer, onEntryClick: (String) -> Unit) {
    val entries by container.diaryRepository.observeAllEntries().collectAsState(initial = emptyList())
    val grouped = entries.groupBy {
        LocalDate.parse(it.entryDate).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    Scaffold { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            grouped.forEach { (month, monthEntries) ->
                item {
                    Text(month, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 12.dp))
                }
                items(monthEntries.size) { index ->
                    val entry = monthEntries[index]
                    EntryCard(entry) { onEntryClick(entry.id) }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}