package online.dhiva404.dayora.features.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import online.dhiva404.dayora.backup.BackupManager
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.export.ExportManager

@Composable
fun ExportScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    var entries by remember { mutableStateOf(emptyList<online.dhiva404.dayora.database.DiaryEntry>()) }
    var zipPassword by mutableStateOf("")
    var showPasswordDialog by mutableStateOf(false)

    LaunchedEffect(Unit) {
        entries = container.diaryRepository.getAllOnce()
    }

    val txt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let { scope.launch {
            runCatching { ExportManager.exportTxt(context, it, entries) }
                .onSuccess { progress = "TXT exported" }.onFailure { error = it.message }
        } }
    }
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { scope.launch {
            runCatching { ExportManager.exportJson(context, it, entries) }
                .onSuccess { progress = "JSON exported" }.onFailure { error = it.message }
        } }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { scope.launch {
            runCatching { ExportManager.exportCsv(context, it, entries) }
                .onSuccess { progress = "CSV exported" }.onFailure { error = it.message }
        } }
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { scope.launch {
            progress = "Building PDF…"
            runCatching { ExportManager.exportPdf(context, it, entries) }
                .onSuccess { progress = "PDF exported" }.onFailure { error = it.message }
        } }
    }
    val docx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { uri ->
        uri?.let { scope.launch {
            progress = "Building DOCX…"
            runCatching { ExportManager.exportDocx(context, it, entries) }
                .onSuccess { progress = "DOCX exported" }.onFailure { error = it.message }
        } }
    }
    val zip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Building ZIP…"
                runCatching {
                    val allMedia = container.diaryRepository.getMediaOnce()
                    val allTags = container.diaryRepository.allTagsOnce()
                    val tagMap = entries.associate { e ->
                        e.id to container.diaryRepository.tagsForEntry(e.id).map { it.name }
                    }
                    BackupManager.createBackup(
                        context, target, entries, allMedia, allTags, tagMap,
                        zipPassword.ifBlank { null }
                    )
                }.onSuccess { progress = "ZIP backup exported" }
                 .onFailure { error = it.message }
            }
        }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Export", style = MaterialTheme.typography.headlineLarge)
            Text("${entries.size} entries. Your originals are never deleted.")
            Button({ txt.launch("dayora-${System.currentTimeMillis()}.txt") }, Modifier.fillMaxWidth()) { Text("Export TXT") }
            Button({ json.launch("dayora-${System.currentTimeMillis()}.json") }, Modifier.fillMaxWidth()) { Text("Export JSON") }
            Button({ csv.launch("dayora-${System.currentTimeMillis()}.csv") }, Modifier.fillMaxWidth()) { Text("Export CSV") }
            Button({ pdf.launch("dayora-${System.currentTimeMillis()}.pdf") }, Modifier.fillMaxWidth()) { Text("Export PDF") }
            Button({ docx.launch("dayora-${System.currentTimeMillis()}.docx") }, Modifier.fillMaxWidth()) { Text("Export DOCX") }
            Button({ showPasswordDialog = true }, Modifier.fillMaxWidth()) { Text("Export complete ZIP backup") }
            progress?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Protect backup?") },
            text = {
                Column {
                    Text("Leave blank for no encryption. Enter a password to encrypt with AES-256.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = zipPassword,
                        onValueChange = { zipPassword = it },
                        label = { Text("Backup password") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPasswordDialog = false
                    zip.launch("dayora-backup-${System.currentTimeMillis()}.zip")
                }) { Text("Export") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }
}
