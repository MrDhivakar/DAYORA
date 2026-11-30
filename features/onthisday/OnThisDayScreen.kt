package online.dhiva404.dayora.features.onthisday

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.features.home.EntryCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun OnThisDayScreen(container: AppContainer) {
    val today = LocalDate.now()
    val monthDay = today.format(DateTimeFormatter.ofPattern("MM-dd"))
    val entries by container.diaryRepository.observeOnThisDay(monthDay)
        .collectAsState(initial = emptyList())

    Scaffold { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("On This Day", style = MaterialTheme.typography.headlineLarge)
                Text(today.format(DateTimeFormatter.ofPattern("d MMMM")), style = MaterialTheme.typography.bodyLarge)
            }
            if (entries.isEmpty()) {
                item { Text("No memories from previous years yet.") }
            } else {
                items(entries) { entry -> EntryCard(entry) {} }
            }
        }
    }
}