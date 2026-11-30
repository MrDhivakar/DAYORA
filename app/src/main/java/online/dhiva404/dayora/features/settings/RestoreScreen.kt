package online.dhiva404.dayora.features.backup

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
import online.dhiva404.dayora.backup.RestorePreview
import online.dhiva404.dayora.core.AppContainer

@Composable
fun RestoreScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by mutableStateOf<RestorePreview?>(null)
    var selectedUri by mutableStateOf<android.net.Uri?>(null)
    var password by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var status by mutableStateOf<String?>(null)

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            selectedUri = it
            scope.launch {
                runCatching { BackupManager.inspectBackup(context, it, password.ifBlank { null }) }
                    .onSuccess { preview = it }
                    .onFailure { error = it.message }
            }
        }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Restore backup", style = MaterialTheme.typography.headlineLarge)
            Text("Choose a DAYORA ZIP. If it is password protected, enter the password.")
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Backup password (if protected)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { openLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Choose DAYORA ZIP") }
            preview?.let { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Valid DAYORA backup", style = MaterialTheme.typography.titleLarge)
                        Text("Entries: ${p.manifest.entryCount}")
                        Text("Media: ${p.manifest.mediaCount}")
                        Text("Encrypted: ${p.manifest.encrypted}")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            val uri = selectedUri ?: return@Button
                            scope.launch {
                                status = "Restoring…"
                                runCatching {
                                    val existingIds = mutableSetOf<String>()
                                    container.diaryRepository.getAllOnce().forEach { existingIds.add(it.id) }
                                    BackupManager.restore(
                                        context = context,
                                        uri = uri,
                                        password = password.ifBlank { null },
                                        onExistingEntry = { existingIds.contains(it.id) },
                                        saveEntry = { entry, tags ->
                                            container.diaryRepository.saveEntry(entry, tags)
                                        },
                                        saveMedia = { attachment ->
                                            container.mediaRepository.let { _ ->
                                                container.diaryRepository.attachMedia(attachment)
                                            }
                                        }
                                    )
                                }.onSuccess { status = "Restore complete"; preview = null }
                                 .onFailure { error = it.message; status = null }
                            }
                        }) { Text("Confirm restore") }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            status?.let { Text(it) }
        }
    }
}
