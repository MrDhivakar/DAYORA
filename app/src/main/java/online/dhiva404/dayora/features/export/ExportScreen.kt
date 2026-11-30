package online.dhiva404.dayora.features.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import online.dhiva404.dayora.backup.BackupManager
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.export.ExportManager

@Composable
fun ExportScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    var entries by remember { mutableStateOf<List<DiaryEntry>>(emptyList()) }
    var zipPassword by mutableStateOf("")
    var showPasswordDialog by mutableStateOf(false)

    LaunchedEffect(Unit) {
        entries = container.diaryRepository.getAllOnce()
    }

    val txtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Exporting TXT…"
                error = null
                runCatching { ExportManager.exportTxt(context, target, entries) }
                    .onSuccess { progress = "TXT exported successfully" }
                    .onFailure { error = it.message; progress = null }
            }
        }
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Exporting JSON…"
                error = null
                runCatching { ExportManager.exportJson(context, target, entries) }
                    .onSuccess { progress = "JSON exported successfully" }
                    .onFailure { error = it.message; progress = null }
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Exporting CSV…"
                error = null
                runCatching { ExportManager.exportCsv(context, target, entries) }
                    .onSuccess { progress = "CSV exported successfully" }
                    .onFailure { error = it.message; progress = null }
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Building PDF…"
                error = null
                runCatching { ExportManager.exportPdf(context, target, entries) }
                    .onSuccess { progress = "PDF exported successfully" }
                    .onFailure { error = it.message; progress = null }
            }
        }
    }

    val docxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Building DOCX…"
                error = null
                runCatching { ExportManager.exportDocx(context, target, entries) }
                    .onSuccess { progress = "DOCX exported successfully" }
                    .onFailure { error = it.message; progress = null }
            }
        }
    }

    val zipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                progress = "Building ZIP backup…"
                error = null
                runCatching {
                    val allMedia = container.diaryRepository.getMediaOnce()
                    val allTags = container.diaryRepository.allTagsOnce()
                    val tagMap = entries.associate { e ->
                        e.id to container.diaryRepository.tagsForEntry(e.id).map { it.name }
                    }
                    BackupManager.createBackup(
                        context = context,
                        uri = target,
                        entries = entries,
                        media = allMedia,
                        tags = allTags,
                        entryTagNames = tagMap,
                        password = zipPassword.ifBlank { null }
                    )
                }.onSuccess {
                    progress = "ZIP backup exported successfully"
                    zipPassword = ""
                }.onFailure {
                    error = it.message
                    progress = null
                }
            }
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Export", style = MaterialTheme.typography.headlineLarge)
            Text(
                "${entries.size} entries available. Your original data is never deleted.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { txtLauncher.launch("dayora-${System.currentTimeMillis()}.txt") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export TXT") }

            Button(
                onClick = { jsonLauncher.launch("dayora-${System.currentTimeMillis()}.json") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export JSON") }

            Button(
                onClick = { csvLauncher.launch("dayora-${System.currentTimeMillis()}.csv") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export CSV") }

            Button(
                onClick = { pdfLauncher.launch("dayora-${System.currentTimeMillis()}.pdf") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export PDF") }

            Button(
                onClick = { docxLauncher.launch("dayora-${System.currentTimeMillis()}.docx") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export DOCX") }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { showPasswordDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export complete ZIP backup") }

            progress?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.primary)
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Protect backup?") },
            text = {
                Column {
                    Text("Leave blank for an unencrypted backup. Enter a password to encrypt the ZIP with AES-256.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = zipPassword,
                        onValueChange = { zipPassword = it },
                        label = { Text("Backup password (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPasswordDialog = false
                    zipLauncher.launch("dayora-backup-${System.currentTimeMillis()}.zip")
                }) { Text("Export") }
            },
            dismissButton = {
                TextButton(onClick = {
                    zipPassword = ""
                    showPasswordDialog = false
                }) { Text("Cancel") }
            }
        )
    }
}
