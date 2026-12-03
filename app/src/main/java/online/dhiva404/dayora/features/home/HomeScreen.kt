package online.dhiva404.dayora.features.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.ui.components.DayoraCard
import online.dhiva404.dayora.ui.components.EntryCard
import online.dhiva404.dayora.ui.components.HeroStat
import online.dhiva404.dayora.ui.components.QuickTile
import online.dhiva404.dayora.ui.components.SectionTitle
import online.dhiva404.dayora.ui.components.rememberMoodMap
import online.dhiva404.dayora.ui.navigation.Routes
import online.dhiva404.dayora.ui.navigation.navigateTab
import online.dhiva404.dayora.ui.navigation.openEditor
import online.dhiva404.dayora.ui.navigation.openEntry
import online.dhiva404.dayora.ui.theme.Gold
import online.dhiva404.dayora.ui.theme.HeroBrush
import online.dhiva404.dayora.ui.theme.InkNavy
import online.dhiva404.dayora.ui.theme.QuoteStyle
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeViewModel(container: AppContainer) : ViewModel() {
    val allEntries = container.diaryRepository.observeAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val displayName = container.securityPreferences.displayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val todayEntries = container.diaryRepository.observeEntriesByDate(LocalDate.now().toString())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

private val prompts = listOf(
    "What made today worth remembering?",
    "Who made you smile today?",
    "Write down one thing you are grateful for.",
    "What did you learn today that you don't want to forget?",
    "Describe this moment as if you will read it in ten years.",
    "What would you tell yesterday's you?",
    "What is one small win from today?"
)

/** Consecutive days with at least one entry, ending today (or yesterday if today is still empty). */
private fun computeStreak(entries: List<DiaryEntry>): Int {
    val dates = entries.mapNotNull { runCatching { LocalDate.parse(it.entryDate) }.getOrNull() }.toSet()
    if (dates.isEmpty()) return 0
    var day = LocalDate.now()
    if (day !in dates) day = day.minusDays(1)
    var count = 0
    while (day in dates) {
        count++
        day = day.minusDays(1)
    }
    return count
}

@Composable
fun HomeScreen(container: AppContainer, navController: NavController) {
    val vm: HomeViewModel = viewModel { HomeViewModel(container) }
    val entries by vm.allEntries.collectAsState()
    val todayEntries by vm.todayEntries.collectAsState()
    val name by vm.displayName.collectAsState()
    val moods = rememberMoodMap(container)

    val today = LocalDate.now()
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 5 -> "Good night"
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        hour < 21 -> "Good evening"
        else -> "Good night"
    }
    val streak = remember(entries) { computeStreak(entries) }
    val monthCount = remember(entries) {
        val prefix = YearMonth.now().toString()
        entries.count { it.entryDate.startsWith(prefix) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Greeting
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (name.isBlank()) greeting else "$greeting, $name",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            }

            // Hero
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(HeroBrush)
                        .padding(22.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = Gold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (streak > 0) "$streak-day writing streak" else "Start your streak today",
                                style = MaterialTheme.typography.labelLarge,
                                color = Gold
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = prompts[today.dayOfYear % prompts.size],
                            style = QuoteStyle,
                            color = Color.White
                        )
                        Spacer(Modifier.height(18.dp))
                        Row {
                            HeroStat(entries.size.toString(), "Entries", Modifier.weight(1f))
                            HeroStat(monthCount.toString(), "This month", Modifier.weight(1f))
                            HeroStat(streak.toString(), "Day streak", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = { navController.openEditor() },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold,
                                contentColor = InkNavy
                            )
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Write today's page")
                        }
                    }
                }
            }

            // Shortcuts
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Filled.EmojiEmotions,
                        label = "Mood",
                        onClick = { navController.navigateTab(Routes.MOOD) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Filled.Timeline,
                        label = "Timeline",
                        onClick = { navController.navigate(Routes.TIMELINE) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Filled.History,
                        label = "On this day",
                        onClick = { navController.navigate(Routes.ONTHISDAY) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Filled.FileUpload,
                        label = "Export",
                        onClick = { navController.navigate(Routes.EXPORT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Today
            item { SectionTitle("Today") }
            if (todayEntries.isEmpty()) {
                item {
                    DayoraCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Text("Nothing written yet", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Capture one small moment. It only takes a minute.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(todayEntries, key = { it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        mood = entry.moodId?.let { moods[it] },
                        onClick = { navController.openEntry(entry.id) }
                    )
                }
            }

            // Recent
            if (entries.isNotEmpty()) {
                item {
                    SectionTitle(
                        text = "Recent memories",
                        actionLabel = "See all",
                        onAction = { navController.navigateTab(Routes.DIARY) }
                    )
                }
                items(entries.take(5), key = { "recent-" + it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        mood = entry.moodId?.let { moods[it] },
                        onClick = { navController.openEntry(entry.id) }
                    )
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
