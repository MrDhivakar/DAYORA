package online.dhiva404.dayora.features.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    val allEntries = container.diaryRepository.observeAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val displayName = container.securityPreferences.displayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val todayEntries = container.diaryRepository.observeEntriesByDate(LocalDate.now().toString())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun streak(entries: List<DiaryEntry>): Int {
        val dates = entries.map { LocalDate.parse(it.entryDate) }.distinct().sortedDescending()
        if (dates.isEmpty()) return 0
        var current = LocalDate.now()
        var count = 0
        for (date in dates) {
            if (date == current || date == current.minusDays(1)) {
                if (date == current.minusDays(1)) current = current.minusDays(1)
                count++
            } else break
        }
        return count
    }
}

@Composable
fun HomeScreen(container: AppContainer, navController: NavController) {
    val vm: HomeViewModel = viewModel { HomeViewModel(container) }
    val entries by vm.allEntries.collectAsState()
    val todayEntries by vm.todayEntries.collectAsState()
    val displayName by vm.displayName.collectAsState()
    val today = LocalDate.now()
    val greeting = when (today.dayOfWeek.value) {
        in 1..5 -> "Good day"
        else -> "Happy weekend"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DAYORA") },
                actions = {
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("editor") }) {
                Icon(Icons.Default.Add, contentDescription = "New entry")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (displayName.isBlank()) "$greeting." else "$greeting, $displayName.",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Writing streak", style = MaterialTheme.typography.labelLarge)
                        Text("${vm.streak(entries)} days", style = MaterialTheme.typography.headlineMedium)
                        Text("Keep showing up for your story.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { navController.navigate("calendar") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Calendar")
                    }
                    OutlinedButton(
                        onClick = { navController.navigate("timeline") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Timeline")
                    }
                }
            }

            item {
                Text("Today's entries", style = MaterialTheme.typography.titleLarge)
            }

            if (todayEntries.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Text("Nothing written yet today.", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(8.dp))
                            Text("Capture one small moment.", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { navController.navigate("editor") }) { Text("Write now") }
                        }
                    }
                }
            } else {
                items(todayEntries) { entry ->
                    EntryCard(entry) { navController.navigate("editor?entryId=${entry.id}") }
                }
            }

            item {
                Text("Recent memories", style = MaterialTheme.typography.titleLarge)
            }

            items(entries.take(5)) { entry ->
                EntryCard(entry) { navController.navigate("editor?entryId=${entry.id}") }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun EntryCard(entry: DiaryEntry, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (entry.isFavourite) Text("★")
            }
            Text(entry.entryDate, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(entry.content.take(140), style = MaterialTheme.typography.bodyMedium, maxLines = 3)
        }
    }
}