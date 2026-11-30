package online.dhiva404.dayora.features.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.features.home.EntryCard
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(container: AppContainer, navController: NavController) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val entryDates by container.diaryRepository.observeEntryDates()
        .collectAsState(initial = emptyList())
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val selectedEntries by container.diaryRepository.observeEntriesByDate(selectedDate.toString())
        .collectAsState(initial = emptyList())

    val days = remember(month) {
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value % 7
        List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                }
                Text(month.month.name + " " + month.year, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                }
            }
            LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.heightIn(max = 360.dp)) {
                items(days) { date ->
                    if (date == null) {
                        Box(Modifier.aspectRatio(1f))
                    } else {
                        val hasEntry = entryDates.contains(date.toString())
                        val selected = date == selectedDate
                        Card(
                            onClick = { selectedDate = date },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.padding(2.dp).aspectRatio(1f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
                                Text(date.dayOfMonth.toString())
                                if (hasEntry) Text("•", color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(selectedDate.toString(), style = MaterialTheme.typography.titleLarge)
            selectedEntries.forEach { entry ->
                EntryCard(entry) { navController.navigate("editor?entryId=${entry.id}") }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}