package online.dhiva404.dayora.features.export

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import online.dhiva404.dayora.backup.BackupManager
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.export.ExportManager
import online.dhiva404.dayora.ui.components.DayoraCard
import online.dhiva404.dayora.ui.components.DayoraTopBar

@Composable
fun ExportScreen(container: AppContainer, navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var entries by remember { mutableStateOf<List<DiaryEntry>>(emptyList()) }
    var zipPassword by remember { mutableStateOf("") }
    var showPasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { entries = container.diaryRepository.getAllOnce() }

    fun exporter(label: String, block: suspend (Uri) -> Unit): (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                error = null
                status = "Exporting $label…"
                runCatching { block(uri) }
                    .onSuccess { status = "$label exported successfully" }
                    .onFailure { error = it.message ?: "Export failed"; status = null }
                busy = false
            }
        }
    }

    val txt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain"),
        exporter("TXT") { ExportManager.exportTxt(context, it, entries) })
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json"),
        exporter("JSON") { ExportManager.exportJson(context, it, entries) })
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"),
        exporter("CSV") { ExportManager.exportCsv(context, it, entries) })
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf"),
        exporter("PDF") { ExportManager.exportPdf(context, it, entries) })
    val docx = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
        exporter("DOCX") { ExportManager.exportDocx(context, it, entries) })
    val zip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip"),
        exporter("ZIP backup") { target ->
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
            zipPassword = ""
        })

    fun stamp() = System.currentTimeMillis()
    fun launchPicker(start: () -> Unit) {
        container.lockManager.skipNextLock()
        start()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DayoraTopBar(title = "Export", onBack = { navController.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "${entries.size} entries ready. Exporting never deletes your original data.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FormatTile(Icons.Filled.Archive, "Full backup (ZIP)",
                "Entries, photos, videos and voice notes. Optional AES-256 password.",
                enabled = !busy, highlighted = true) { showPasswordDialog = true }
            FormatTile(Icons.Filled.PictureAsPdf, "PDF", "A readable, printable copy of your diary.",
                enabled = !busy) { launchPicker { pdf.launch("dayora-${stamp()}.pdf") } }
            FormatTile(Icons.Filled.Description, "Word document (DOCX)", "Edit and format in Word or Docs.",
                enabled = !busy) { launchPicker { docx.launch("dayora-${stamp()}.docx") } }
            FormatTile(Icons.Filled.Description, "Plain text (TXT)", "Simple text, opens anywhere.",
                enabled = !busy) { launchPicker { txt.launch("dayora-${stamp()}.txt") } }
            FormatTile(Icons.Filled.Code, "JSON", "Structured data for developers.",
                enabled = !busy) { launchPicker { json.launch("dayora-${stamp()}.json") } }
            FormatTile(Icons.Filled.TableChart, "CSV", "Open in Excel or Google Sheets.",
                enabled = !busy) { launchPicker { csv.launch("dayora-${stamp()}.csv") } }

            status?.let {
                Text(it, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodyMedium)
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Protect backup?") },
            text = {
                Column {
                    Text("Leave blank for an unencrypted backup, or enter a password to encrypt the ZIP with AES-256. Keep this password safe: it cannot be recovered.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = zipPassword,
                        onValueChange = { zipPassword = it },
                        label = { Text("Backup password (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPasswordDialog = false
                    launchPicker { zip.launch("dayora-backup-${stamp()}.zip") }
                }) { Text("Continue") }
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

@Composable
private fun FormatTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    DayoraCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { if (enabled) onClick() },
        containerColor = if (highlighted) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surface
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
