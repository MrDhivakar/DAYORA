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
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.export.ExportManager

@Composable
fun ExportScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    val entries = remember { mutableStateOf(emptyList<online.dhiva404.dayora.database.DiaryEntry>()) }

    LaunchedEffect(Unit) { entries.value = container.diaryRepository.getAllOnce() }

    fun launchExport(mime: String, fileName: String, action: suspend (android.net.Uri) -> Unit) {
        // This helper would normally use ActivityResultLauncher; simplified contract below.
    }

    val txtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let {
            scope.launch {
                runCatching { ExportManager.exportTxt(context, it, entries.value) }
                    .onSuccess { progress = "TXT exported" }
                    .onFailure { error = it.message }
            }
        }
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let {
            scope.launch {
                runCatching { ExportManager.exportJson(context, it, entries.value) }
                    .onSuccess { progress = "JSON exported" }
                    .onFailure { error = it.message }
            }
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let {
            scope.launch {
                runCatching { ExportManager.exportCsv(context, it, entries.value) }
                    .onSuccess { progress = "CSV exported" }
                    .onFailure { error = it.message }
            }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let {
            scope.launch {
                progress = "Building PDF…"
                runCatching { ExportManager.exportPdf(context, it, entries.value) }
                    .onSuccess { progress = "PDF exported"; }
                    .onFailure { error = it.message }
            }
        }
    }
    val docxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { uri ->
        uri?.let {
            scope.launch {
                progress = "Building DOCX…"
                runCatching { ExportManager.exportDocx(context, it, entries.value) }
                    .onSuccess { progress = "DOCX exported"; }
                    .onFailure { error = it.message }
            }
        }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Export", style = MaterialTheme.typography.headlineLarge)
            Text("All entries are exported. Your originals are never deleted.")
            Button(onClick = { txtLauncher.launch("dayora-${System.currentTimeMillis()}.txt") }, modifier = Modifier.fillMaxWidth()) { Text("Export TXT") }
            Button(onClick = { jsonLauncher.launch("dayora-${System.currentTimeMillis()}.json") }, modifier = Modifier.fillMaxWidth()) { Text("Export JSON") }
            Button(onClick = { csvLauncher.launch("dayora-${System.currentTimeMillis()}.csv") }, modifier = Modifier.fillMaxWidth()) { Text("Export CSV") }
            Button(onClick = { pdfLauncher.launch("dayora-${System.currentTimeMillis()}.pdf") }, modifier = Modifier.fillMaxWidth()) { Text("Export PDF") }
            Button(onClick = { docxLauncher.launch("dayora-${System.currentTimeMillis()}.docx") }, modifier = Modifier.fillMaxWidth()) { Text("Export DOCX") }
            Button(
                onClick = { /* ZIP export with password dialog */ },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export complete ZIP backup") }
            progress?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}