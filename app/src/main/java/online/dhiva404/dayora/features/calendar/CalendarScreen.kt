package online.dhiva404.dayora.features.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.ui.components.DayoraCard
import online.dhiva404.dayora.ui.components.EntryCard
import online.dhiva404.dayora.ui.components.ScreenHeader
import online.dhiva404.dayora.ui.components.moodColor
import online.dhiva404.dayora.ui.components.rememberMoodMap
import online.dhiva404.dayora.ui.navigation.openEditor
import online.dhiva404.dayora.ui.navigation.openEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

private val weekdayOrder = listOf(
    DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
)

@Composable
fun CalendarScreen(container: AppContainer, navController: NavController) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val moods = rememberMoodMap(container)

    val monthEntries by remember(month) {
        container.diaryRepository.observeByMonth(month.toString())
    }.collectAsState(initial = emptyList())

    val selectedEntries by remember(selectedDate) {
        container.diaryRepository.observeEntriesByDate(selectedDate.toString())
    }.collectAsState(initial = emptyList())

    // date -> accent colour (mood colour of the first entry that has a mood)
    val dayAccent: Map<String, Color?> = remember(monthEntries, moods) {
        monthEntries.groupBy { it.entryDate }.mapValues { (_, list) ->
            list.firstNotNullOfOrNull { e -> e.moodId?.let { moods[it] } }?.let { moodColor(it.colorHex) }
        }
    }

    val cells: List<LocalDate?> = remember(month) {
        val offset = month.atDay(1).dayOfWeek.value % 7 // Sunday-first grid
        List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    }
    val rows = remember(cells) { cells.chunked(7) }
    val today = LocalDate.now()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScreenHeader(title = "Calendar", subtitle = "Every day you wrote is marked")

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DayoraCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        // Month switcher
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { month = month.minusMonths(1) }) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                            }
                            Text(
                                text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { month = month.plusMonths(1) }) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                            }
                        }

                        // Weekday labels
                        Row(Modifier.fillMaxWidth()) {
                            weekdayOrder.forEach { day ->
                                Text(
                                    text = day.getDisplayName(DateTextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))

                        // Day grid
                        rows.forEach { week ->
                            Row(Modifier.fillMaxWidth()) {
                                for (i in 0 until 7) {
                                    val date = week.getOrNull(i)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (date != null) {
                                            DayCell(
                                                date = date,
                                                isSelected = date == selectedDate,
                                                isToday = date == today,
                                                hasEntry = dayAccent.containsKey(date.toString()),
                                                accent = dayAccent[date.toString()],
                                                onClick = { selectedDate = date }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = selectedDate.format(
                            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedDate != today) {
                        AssistChip(
                            onClick = {
                                selectedDate = today
                                month = YearMonth.now()
                            },
                            label = { Text("Today") },
                            leadingIcon = { Icon(Icons.Filled.Today, contentDescription = null) }
                        )
                    }
                }
            }

            if (selectedEntries.isEmpty()) {
                item {
                    DayoraCard(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "No entries for this day.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { navController.openEditor(date = selectedDate.toString()) },
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Write for this day")
                            }
                        }
                    }
                }
            } else {
                items(selectedEntries, key = { it.id }) { entry: DiaryEntry ->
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

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    hasEntry: Boolean,
    accent: Color?,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dotColor = accent ?: scheme.secondary
    val background = when {
        isSelected -> scheme.primary
        hasEntry -> dotColor.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    val textColor = if (isSelected) scheme.onPrimary else scheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(background)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(BorderStroke(1.5.dp, scheme.secondary), CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = textColor
        )
    }
}
