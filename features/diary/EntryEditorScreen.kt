package online.dhiva404.dayora.features.diary

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import online.dhiva404.dayora.database.MediaAttachment
import online.dhiva404.dayora.features.home.EntryCard
import java.time.LocalDate

class DiaryListViewModel(container: AppContainer) : ViewModel() {
    var query by mutableStateOf("")
        private set
    var favouritesOnly by mutableStateOf(false)
        private set

    private val all = container.diaryRepository.observeAllEntries()
    val entries = kotlinx.coroutines.flow.combine(all, snapshotFlowOf(query), snapshotFlowOf(favouritesOnly)) { list, q, fav ->
        list.filter { entry ->
            (!fav || entry.isFavourite) &&
                (q.isBlank() || entry.title.contains(q, true) || entry.content.contains(q, true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(value: String) { query = value }
    fun toggleFavourites() { favouritesOnly = !favouritesOnly }
}

private fun <T> snapshotFlowOf(value: T) = kotlinx.coroutines.flow.flowOf(value)

@Composable
fun DiaryListScreen(container: AppContainer, navController: NavController) {
    val vm: DiaryListViewModel = viewModel { DiaryListViewModel(container) }
    val entries by vm.entries.collectAsState()

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = vm.query,
                onValueChange = vm::setQuery,
                label = { Text("Search entries") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FilterChip(
                selected = vm.favouritesOnly,
                onClick = vm::toggleFavourites,
                label = { Text("Favourites") }
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(entries) { entry ->
                    EntryCard(entry) { navController.navigate("editor?entryId=${entry.id}") }
                }
            }
        }
    }
}