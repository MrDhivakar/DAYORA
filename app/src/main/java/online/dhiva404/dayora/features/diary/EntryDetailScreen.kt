package online.dhiva404.dayora.features.diary

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.database.MediaAttachment
import online.dhiva404.dayora.ui.components.DayoraTopBar
import online.dhiva404.dayora.ui.components.LoadingState
import online.dhiva404.dayora.ui.components.MoodPill
import online.dhiva404.dayora.ui.components.rememberMoodMap
import online.dhiva404.dayora.ui.navigation.openEditor
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class EntryDetailViewModel(private val container: AppContainer, private val entryId: String) : ViewModel() {
    val entry: StateFlow<DiaryEntry?> = container.diaryRepository.observeEntry(entryId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val media: StateFlow<List<MediaAttachment>> = container.diaryRepository.observeMedia(entryId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tags: StateFlow<List<String>> = container.diaryRepository.observeEntry(entryId)
        .map { container.diaryRepository.tagsForEntry(entryId).map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleFavourite() {
        entry.value?.let { e -> viewModelScope.launch { container.diaryRepository.toggleFavourite(e) } }
    }

    fun delete() {
        viewModelScope.launch {
            media.value.forEach { container.mediaManager.deleteFile(it.filePath) }
            container.diaryRepository.getEntry(entryId)?.let { container.diaryRepository.deleteEntry(it) }
        }
    }
}

private fun formatDuration(ms: Long?): String {
    val total = ((ms ?: 0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
fun EntryDetailScreen(container: AppContainer, navController: NavController, entryId: String) {
    val vm: EntryDetailViewModel = viewModel(key = "detail-$entryId") { EntryDetailViewModel(container, entryId) }
    val entry by vm.entry.collectAsState()
    val media by vm.media.collectAsState()
    val tags by vm.tags.collectAsState()
    val moods = rememberMoodMap(container)

    var seenEntry by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<MediaAttachment?>(null) }

    // Leave this screen once the entry is gone (deleted here or from the editor).
    LaunchedEffect(entry) {
        if (entry != null) seenEntry = true
        else if (seenEntry) navController.popBackStack()
    }

    val current = entry
    if (current == null) {
        LoadingState()
        return
    }

    val dateLabel = remember(current.entryDate) {
        runCatching {
            LocalDate.parse(current.entryDate)
                .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
        }.getOrDefault(current.entryDate)
    }
    val images = media.filter { it.type == "IMAGE" || it.type == "VIDEO" }
    val audios = media.filter { it.type == "AUDIO" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DayoraTopBar(
                title = "Entry",
                onBack = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = { vm.toggleFavourite() }) {
                        Icon(
                            if (current.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (current.isFavourite) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { navController.openEditor(entryId = current.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                dateLabel.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                current.title.ifBlank { "Untitled" },
                style = MaterialTheme.typography.headlineLarge
            )
            current.moodId?.let { moods[it] }?.let { mood ->
                Spacer(Modifier.height(10.dp))
                MoodPill(mood)
            }
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tags) { tag -> AssistChip(onClick = {}, label = { Text("#$tag") }) }
                }
            }
            if (current.content.isNotBlank()) {
                Spacer(Modifier.height(18.dp))
                Text(current.content, style = MaterialTheme.typography.bodyLarge)
            }

            if (images.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("Photos & videos", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                images.forEach { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { viewing = item }
                    ) {
                        AsyncImage(
                            model = File(item.filePath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (item.type == "VIDEO") {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = "Play video",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(56.dp)
                                    .clip(CircleShapeCompat)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .padding(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            if (audios.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("Voice notes", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                AudioPlayerList(audios)
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    viewing?.let { item ->
        MediaViewer(item = item, onDismiss = { viewing = null })
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete this entry?") },
            text = { Text("The entry and its attachments will be removed from this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.delete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
}

private val CircleShapeCompat = androidx.compose.foundation.shape.CircleShape

@Composable
private fun AudioPlayerList(audios: List<MediaAttachment>) {
    var playingId by remember { mutableStateOf<String?>(null) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }

    DisposableEffect(Unit) {
        onDispose {
            player[0]?.release()
            player[0] = null
        }
    }

    fun stop() {
        player[0]?.release()
        player[0] = null
        playingId = null
    }

    fun toggle(item: MediaAttachment) {
        if (playingId == item.id) {
            stop()
            return
        }
        stop()
        runCatching {
            val mp = MediaPlayer()
            mp.setDataSource(item.filePath)
            mp.prepare()
            mp.setOnCompletionListener { stop() }
            mp.start()
            player[0] = mp
            playingId = item.id
        }.onFailure { stop() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        audios.forEachIndexed { index, item ->
            val playing = playingId == item.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { toggle(item) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShapeCompat)
                        .background(MaterialTheme.colorScheme.secondary)
                        .padding(8.dp)
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Voice note ${index + 1}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        formatDuration(item.durationMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun MediaViewer(item: MediaAttachment, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (item.type == "VIDEO") {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).also { view ->
                            view.setVideoURI(Uri.fromFile(File(item.filePath)))
                            val controller = MediaController(ctx)
                            controller.setAnchorView(view)
                            view.setMediaController(controller)
                            view.setOnPreparedListener { it.start() }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                )
            } else {
                AsyncImage(
                    model = File(item.filePath),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}
