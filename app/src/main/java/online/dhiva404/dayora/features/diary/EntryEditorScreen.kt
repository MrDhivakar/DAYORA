package online.dhiva404.dayora.features.diary

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.database.MediaAttachment
import java.io.File
import java.time.LocalDate
import java.util.UUID

class EntryEditorViewModel(
    private val container: AppContainer,
    private val entryId: String?
) : ViewModel() {

    var title by mutableStateOf("")
    var content by mutableStateOf("")
    var entryDate by mutableStateOf(LocalDate.now().toString())
    var moodId by mutableStateOf<String?>(null)
    var isFavourite by mutableStateOf(false)
    var tagsInput by mutableStateOf("")
    var isSaving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var saved by mutableStateOf(false)
    var isRecording by mutableStateOf(false)

    private var loadedEntry: DiaryEntry? = null
    private var recordingFile: File? = null

    val moods = container.moodRepository.observeMoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val media = if (entryId != null) {
        container.diaryRepository.observeMedia(entryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        kotlinx.coroutines.flow.flowOf(emptyList<MediaAttachment>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    init {
        viewModelScope.launch {
            container.moodRepository.seedIfNeeded()
            if (entryId != null) {
                container.diaryRepository.getEntry(entryId)?.let { entry ->
                    loadedEntry = entry
                    title = entry.title
                    content = entry.content
                    entryDate = entry.entryDate
                    moodId = entry.moodId
                    isFavourite = entry.isFavourite
                    val tagNames = container.diaryRepository.tagsForEntry(entry.id).map { it.name }
                    tagsInput = tagNames.joinToString(", ")
                }
            }
        }
    }

    fun currentEntryId(): String = loadedEntry?.id ?: UUID.randomUUID().toString()

    fun save(onDone: () -> Unit) {
        if (isSaving) return
        isSaving = true
        error = null
        viewModelScope.launch {
            runCatching {
                val entry = DiaryEntry(
                    id = loadedEntry?.id ?: UUID.randomUUID().toString(),
                    title = title.trim(),
                    content = content.trim(),
                    entryDate = entryDate,
                    createdAt = loadedEntry?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    moodId = moodId,
                    isFavourite = isFavourite,
                    isDraft = false
                )
                val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
                container.diaryRepository.saveEntry(entry, tags)
            }.onSuccess {
                isSaving = false
                saved = true
                onDone()
            }.onFailure {
                isSaving = false
                error = it.message ?: "Could not save entry"
            }
        }
    }

    fun toggleFavourite() { isFavourite = !isFavourite }

    fun delete(onDone: () -> Unit) {
        val entry = loadedEntry ?: return
        viewModelScope.launch {
            container.diaryRepository.deleteEntry(entry)
            onDone()
        }
    }

    fun addImage(uri: android.net.Uri) {
        viewModelScope.launch {
            runCatching {
                container.mediaRepository.importImage(uri, currentEntryId())
            }.onFailure { error = it.message }
        }
    }

    fun addVideo(uri: android.net.Uri) {
        viewModelScope.launch {
            runCatching {
                container.mediaRepository.importVideo(uri, currentEntryId())
            }.onFailure { error = it.message }
        }
    }

    fun removeMedia(attachment: MediaAttachment) {
        viewModelScope.launch { container.mediaRepository.delete(attachment) }
    }

    fun startRecording() {
        runCatching {
            recordingFile = container.mediaManager.startRecording()
            isRecording = true
        }.onFailure { error = it.message }
    }

    fun stopRecording() {
        val file = container.mediaManager.stopRecording()
        isRecording = false
        if (file != null) {
            viewModelScope.launch {
                container.mediaRepository.addAudio(file.absolutePath, currentEntryId(), 0L)
            }
        }
    }

    fun getMediaManager() = container.mediaManager
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditorScreen(
    container: AppContainer,
    navController: NavController,
    entryId: String?
) {
    val vm: EntryEditorViewModel = viewModel { EntryEditorViewModel(container, entryId) }
    val context = LocalContext.current
    val moods by vm.moods.collectAsState()
    val mediaItems by vm.media.collectAsState()
    var showDeleteDialog by mutableStateOf(false)
    var showMoodMenu by mutableStateOf(false)

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { vm.addImage(it) } }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { vm.addVideo(it) } }

    val audioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.startRecording()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (entryId == null) "New entry" else "Edit entry") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.toggleFavourite() }) {
                        Icon(
                            if (vm.isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favourite"
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }, enabled = entryId != null) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                    IconButton(onClick = { vm.save { navController.popBackStack() } }) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = vm.title,
                onValueChange = { vm.title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = vm.entryDate,
                onValueChange = { vm.entryDate = it },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = vm.tagsInput,
                onValueChange = { vm.tagsInput = it },
                label = { Text("Tags (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            ExposedDropdownMenuBox(expanded = showMoodMenu, onExpandedChange = { showMoodMenu = it }) {
                OutlinedTextField(
                    value = moods.find { it.id == vm.moodId }?.let { "${it.emoji} ${it.name}" } ?: "Mood (optional)",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Mood") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showMoodMenu) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = showMoodMenu, onDismissRequest = { showMoodMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = { vm.moodId = null; showMoodMenu = false }
                    )
                    moods.forEach { mood ->
                        DropdownMenuItem(
                            text = { Text("${mood.emoji} ${mood.name}") },
                            onClick = { vm.moodId = mood.id; showMoodMenu = false }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.content,
                onValueChange = { vm.content = it },
                label = { Text("Write your story...") },
                modifier = Modifier.fillMaxWidth().weight(1f),
                minLines = 8
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Photo")
                }
                OutlinedButton(onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Video")
                }
                OutlinedButton(onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        if (vm.isRecording) vm.stopRecording() else vm.startRecording()
                    } else {
                        audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }) {
                    Icon(if (vm.isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (vm.isRecording) "Stop" else "Voice")
                }
            }
            if (mediaItems.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(mediaItems) { item ->
                        AssistChip(
                            onClick = { vm.removeMedia(item) },
                            label = { Text("${item.type} ✕") }
                        )
                    }
                }
            }
            vm.error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this entry?") },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.delete { navController.popBackStack() }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
