package online.dhiva404.dayora.features.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.ui.components.DayoraEmptyState
import online.dhiva404.dayora.ui.components.DayoraTopBar
import online.dhiva404.dayora.ui.components.EntryCard
import online.dhiva404.dayora.ui.components.rememberMoodMap
import online.dhiva404.dayora.ui.navigation.openEditor
import online.dhiva404.dayora.ui.navigation.openEntry
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TimelineScreen(container: AppContainer, navController: NavController) {
    val entries by remember { container.diaryRepository.observeAllEntries() }
        .collectAsState(initial = emptyList())
    val moods = rememberMoodMap(container)
    val grouped = remember(entries) { entries.groupBy { it.entryDate.take(7) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DayoraTopBar(title = "Memory timeline", onBack = { navController.popBackStack() }) }
    ) { padding ->
        if (entries.isEmpty()) {
            DayoraEmptyState(
                icon = Icons.Filled.Timeline,
                title = "Your timeline is waiting",
                message = "Entries will appear here as a story of your months and years.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp)
            ) {
                grouped.forEach { (monthKey, monthEntries) ->
                    item(key = "month-$monthKey") {
                        Text(
                            text = runCatching {
                                YearMonth.parse(monthKey)
                                    .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                            }.getOrDefault(monthKey),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                        )
                    }
                    items(monthEntries, key = { it.id }) { entry ->
                        TimelineRow(
                            entry = entry,
                            moodName = entry.moodId?.let { moods[it] },
                            onClick = { navController.openEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(
    entry: DiaryEntry,
    moodName: online.dhiva404.dayora.database.Mood?,
    onClick: () -> Unit
) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        // rail
        Column(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
            Box(
                Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.Top
        ) {
            EntryCard(entry = entry, mood = moodName, onClick = onClick)
        }
    }
}
