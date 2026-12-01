package online.dhiva404.dayora.features.diary

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.database.MediaAttachment
import online.dhiva404.dayora.database.Mood
import online.dhiva404.dayora.ui.components.DayoraTopBar
import online.dhiva404.dayora.ui.components.moodColor
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class EntryEditorViewModel(
    private val container: AppContainer,
    entryId: String?,
    initialDate: String?
) : ViewModel() {

    /** Stable id for this entry; attachments are linked to it before the entry is saved. */
    val entryUuid: String = entryId ?: UUID.randomUUID().toString()

    var title by mutableStateOf("")
    var content by mutableStateOf("")
    var entryDate by mutableStateOf(initialDate ?: LocalDate.now().toString())
    var moodId by mutableStateOf<String?>(null)
    var isFavourite by mutableStateOf(false)
    var tagsInput by mutableStateOf("")
    var isSaving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var isRecording by mutableStateOf(false)

    private var loaded: DiaryEntry? = null
    private var loadedTags: String = ""
    private var draftCreated = false
    private var recordingStartedAt = 0L

    val isExisting: Boolean = entryId != null

    val moods: StateFlow<List<Mood>> = container.moodRepository.observeMoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val media: StateFlow<List<MediaAttachment>> = container.diaryRepository.observeMedia(entryUuid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            container.moodRepository.seedIfNeeded()
            if (entryId != null) {
                container.diaryRepository.getEntry(entryId)?.let { entry ->
                    loaded = entry
                    title = entry.title
                    content = entry.content
                    entryDate = entry.entryDate
                    moodId = entry.moodId
                    isFavourite = entry.isFavourite
                    loadedTags = container.diaryRepository.tagsForEntry(entry.id)
                        .joinToString(", ") { it.name }
                    tagsInput = loadedTags
                }
            }
        }
    }

    fun hasChanges(): Boolean {
        val original = loaded
        return if (original == null) {
            title.isNotBlank() || content.isNotBlank() || tagsInput.isNotBlank() ||
                moodId != null || media.value.isNotEmpty()
        } else {
            title.trim() != original.title || content.trim() != original.content ||
                entryDate != original.entryDate || moodId != original.moodId ||
                isFavourite != original.isFavourite || tagsInput.trim() != loadedTags
        }
    }

    fun save(onDone: () -> Unit) {
        if (isSaving) return
        if (title.isBlank() && content.isBlank() && media.value.isEmpty()) {
            error = "Write something before saving."
            return
        }
        isSaving = true
        error = null
        viewModelScope.launch {
            runCatching {
                val entry = DiaryEntry(
                    id = entryUuid,
                    title = title.trim(),
                    content = content.trim(),
                    entryDate = entryDate,
                    createdAt = loaded?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    moodId = moodId,
                    isFavourite = isFavourite,
                    isDraft = false
                )
                val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                container.diaryRepository.saveEntry(entry, tags)
                loaded = entry
                loadedTags = tagsInput.trim()
            }.onSuccess {
                isSaving = false
                onDone()
            }.onFailure {
                isSaving = false
                error = it.message ?: "Could not save entry"
            }
        }
    }

    fun toggleFavourite() { isFavourite = !isFavourite }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            media.value.forEach { container.mediaManager.deleteFile(it.filePath) }
            container.diaryRepository.getEntry(entryUuid)?.let { container.diaryRepository.deleteEntry(it) }
            onDone()
        }
    }

    /** Leaves without saving. A brand-new entry that only exists as a draft (because media was attached) is removed. */
    fun discard(onDone: () -> Unit) {
        viewModelScope.launch {
            if (loaded == null && draftCreated) {
                media.value.forEach { container.mediaManager.deleteFile(it.filePath) }
                container.diaryRepository.getEntry(entryUuid)?.let { container.diaryRepository.deleteEntry(it) }
            }
            if (isRecording) {
                container.mediaManager.stopRecording()?.let { container.mediaManager.deleteFile(it.absolutePath) }
                isRecording = false
            }
            onDone()
        }
    }

    // Media rows have a foreign key to the entry, so a draft row must exist before attaching.
    private suspend fun ensureEntryRow() {
        if (loaded != null || draftCreated) return
        container.diaryRepository.saveDraft(
            DiaryEntry(
                id = entryUuid,
                title = title.trim(),
                content = content.trim(),
                entryDate = entryDate,
                moodId = moodId,
                isFavourite = isFavourite
            )
        )
        draftCreated = true
    }

    fun addImage(uri: android.net.Uri) {
        viewModelScope.launch {
            runCatching {
                ensureEntryRow()
                container.mediaRepository.importImage(uri, entryUuid)
            }.onFailure { error = it.message ?: "Could not attach photo" }
        }
    }

    fun addVideo(uri: android.net.Uri) {
        viewModelScope.launch {
            runCatching {
                ensureEntryRow()
                container.mediaRepository.importVideo(uri, entryUuid)
            }.onFailure { error = it.message ?: "Could not attach video" }
        }
    }

    fun removeMedia(attachment: MediaAttachment) {
        viewModelScope.launch { container.mediaRepository.delete(attachment) }
    }

    fun startRecording() {
        runCatching {
            container.mediaManager.startRecording()
            recordingStartedAt = System.currentTimeMillis()
            isRecording = true
        }.onFailure { error = it.message ?: "Could not start recording" }
    }

    fun stopRecording() {
        val file = container.mediaManager.stopRecording()
        isRecording = false
        if (file != null) {
            val duration = System.currentTimeMillis() - recordingStartedAt
            viewModelScope.launch {
                runCatching {
                    ensureEntryRow()
                    container.mediaRepository.addAudio(file.absolutePath, entryUuid, duration)
                }.onFailure { error = it.message ?: "Could not save voice note" }
            }
        }
    }

    override fun onCleared() {
        // Never leave the microphone open if the screen disappears while recording.
        if (isRecording) container.mediaManager.stopRecording()
        super.onCleared()
    }
}

private fun formatDuration(ms: Long?): String {
    val total = ((ms ?: 0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditorScreen(
    container: AppContainer,
    navController: NavController,
    entryId: String?,
    initialDate: String? = null
) {
    val vm: EntryEditorViewModel = viewModel { EntryEditorViewModel(container, entryId, initialDate) }
    val context = LocalContext.current
    val moods by vm.moods.collectAsState()
    val mediaItems by vm.media.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    fun requestExit() {
        if (vm.hasChanges()) showDiscardDialog = true
        else vm.discard { navController.popBackStack() }
    }
    BackHandler { requestExit() }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.addImage(it) }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.addVideo(it) }
    }
    val audioPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startRecording()
    }

    val dateLabel = remember(vm.entryDate) {
        runCatching {
            LocalDate.parse(vm.entryDate)
                .format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))
        }.getOrDefault(vm.entryDate)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DayoraTopBar(
                title = if (vm.isExisting) "Edit entry" else "New entry",
                onBack = { requestExit() },
                actions = {
                    IconButton(onClick = { vm.toggleFavourite() }) {
                        Icon(
                            if (vm.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (vm.isFavourite) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (vm.isExisting) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                    Button(
                        onClick = { vm.save { navController.popBackStack() } },
                        enabled = !vm.isSaving,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        modifier = Modifier
                            .padding(start = 4.dp, end = 12.dp)
                            .height(38.dp)
                    ) { Text("Save") }
                }
            )
        },
        bottomBar = {
            // Attachment toolbar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            container.lockManager.skipNextLock()
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Photo")
                    }
                    OutlinedButton(
                        onClick = {
                            container.lockManager.skipNextLock()
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Video")
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            when {
                                vm.isRecording -> vm.stopRecording()
                                granted -> vm.startRecording()
                                else -> audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (vm.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = null,
                            tint = if (vm.isRecording) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (vm.isRecording) "Stop" else "Voice")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Date + favourite row
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(
                    onClick = { showDatePicker = true },
                    label = { Text(dateLabel) },
                    leadingIcon = {
                        Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                )
            }

            // Mood chips
            if (moods.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(moods, key = { it.id }) { mood ->
                        FilterChip(
                            selected = vm.moodId == mood.id,
                            onClick = { vm.moodId = if (vm.moodId == mood.id) null else mood.id },
                            label = { Text("${mood.emoji} ${mood.name}") }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val bareFieldColors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )

            androidx.compose.material3.TextField(
                value = vm.title,
                onValueChange = { vm.title = it },
                placeholder = {
                    Text("Title", style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.outline)
                },
                textStyle = MaterialTheme.typography.headlineMedium,
                colors = bareFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.TextField(
                value = vm.content,
                onValueChange = { vm.content = it },
                placeholder = {
                    Text("Write your story…", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline)
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = bareFieldColors,
                minLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = vm.tagsInput,
                onValueChange = { vm.tagsInput = it },
                label = { Text("Tags (comma separated)") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            // Attachments
            if (mediaItems.isNotEmpty() || vm.isRecording) {
                Spacer(Modifier.height(16.dp))
                Text("Attachments", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (vm.isRecording) {
                    Text(
                        "Recording… tap Stop when you are done.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(mediaItems, key = { it.id }) { item ->
                        AttachmentThumb(item = item, onRemove = { vm.removeMedia(item) })
                    }
                }
            }

            vm.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = runCatching {
                LocalDate.parse(vm.entryDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        vm.entryDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this entry?") },
            text = { Text("The entry and its attachments will be removed from this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.delete { navController.popBackStack() }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes that will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    vm.discard { navController.popBackStack() }
                }) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false }) { Text("Keep editing") } }
        )
    }
}

@Composable
private fun AttachmentThumb(item: MediaAttachment, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .size(92.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        when (item.type) {
            "IMAGE", "VIDEO" -> {
                AsyncImage(
                    model = File(item.filePath),
                    contentDescription = if (item.type == "IMAGE") "Photo" else "Video",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.type == "VIDEO") {
                    Icon(
                        Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(4.dp))
                    Text("Voice", style = MaterialTheme.typography.labelMedium)
                    Text(formatDuration(item.durationMs), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}
