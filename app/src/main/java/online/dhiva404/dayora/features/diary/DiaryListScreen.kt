package online.dhiva404.dayora.features.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.ui.components.DayoraEmptyState
import online.dhiva404.dayora.ui.components.EntryCard
import online.dhiva404.dayora.ui.components.ScreenHeader
import online.dhiva404.dayora.ui.components.rememberMoodMap
import online.dhiva404.dayora.ui.navigation.openEditor
import online.dhiva404.dayora.ui.navigation.openEntry
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryListViewModel(container: AppContainer) : ViewModel() {
    private val query = MutableStateFlow("")
    private val favouritesOnly = MutableStateFlow(false)

    fun setQuery(value: String) { query.value = value }
    fun setFavouritesOnly(value: Boolean) { favouritesOnly.value = value }

    val entries: StateFlow<List<DiaryEntry>> = combine(query, favouritesOnly) { q, fav -> q.trim() to fav }
        .flatMapLatest { (q, fav) ->
            val source = if (q.isEmpty()) {
                container.diaryRepository.observeAllEntries()
            } else {
                container.diaryRepository.search(q)
            }
            source.map { list -> if (fav) list.filter { it.isFavourite } else list }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

private fun monthLabel(key: String): String =
    runCatching {
        YearMonth.parse(key).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }.getOrDefault(key)

@Composable
fun DiaryListScreen(container: AppContainer, navController: NavController) {
    val vm: DiaryListViewModel = viewModel { DiaryListViewModel(container) }
    val entries by vm.entries.collectAsState()
    val moods = rememberMoodMap(container)

    var query by remember { mutableStateOf("") }
    var favouritesOnly by remember { mutableStateOf(false) }

    val grouped = remember(entries) { entries.groupBy { it.entryDate.take(7) } }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "Diary",
                subtitle = if (entries.size == 1) "1 entry" else "${entries.size} entries"
            )

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    vm.setQuery(it)
                },
                placeholder = { Text("Search your memories") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            vm.setQuery("")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !favouritesOnly,
                    onClick = {
                        favouritesOnly = false
                        vm.setFavouritesOnly(false)
                    },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = favouritesOnly,
                    onClick = {
                        favouritesOnly = true
                        vm.setFavouritesOnly(true)
                    },
                    label = { Text("Favourites") },
                    leadingIcon = {
                        Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.padding(0.dp))
                    }
                )
            }

            if (entries.isEmpty()) {
                val searching = query.isNotBlank() || favouritesOnly
                DayoraEmptyState(
                    icon = if (searching) Icons.Filled.Search else Icons.Filled.AutoStories,
                    title = if (searching) "No matching entries" else "Your diary is empty",
                    message = if (searching) {
                        "Try a different word or clear the filters."
                    } else {
                        "Every story starts with a single line. Write your first entry."
                    },
                    actionLabel = if (searching) null else "Write first entry",
                    onAction = if (searching) null else ({ navController.openEditor() })
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    grouped.forEach { (month, monthEntries) ->
                        item(key = "header-$month") {
                            Text(
                                text = monthLabel(month),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(monthEntries, key = { it.id }) { entry ->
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

        ExtendedFloatingActionButton(
            onClick = { navController.openEditor() },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Write") },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }
}
