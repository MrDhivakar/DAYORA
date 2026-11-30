package online.dhiva404.dayora.features.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import online.dhiva404.dayora.backup.RestorePreview
import online.dhiva404.dayora.core.AppContainer

@Composable
fun RestoreScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var preview by remember { mutableStateOf<RestorePreview?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var inspecting by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf(false) }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            selectedUri = it
            preview = null
            status = null
            error = null
            inspecting = true
            scope.launch {
                runCatching {
                    BackupManager.inspectBackup(context, it, password.ifBlank { null })
                }.onSuccess { result ->
                    preview = result
                    inspecting = false
                }.onFailure {
                    error = it.message
                    inspecting = false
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
            Text("Restore backup", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Choose a DAYORA ZIP file. If it was password protected, enter the password below first.",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Backup password (if protected)") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    openLauncher.launch(
                        arrayOf("application/zip", "application/octet-stream", "*/*")
                    )
                },
                enabled = !inspecting && !restoring,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (inspecting) "Checking backup…" else "Choose DAYORA ZIP")
            }

            preview?.let { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Valid DAYORA backup", style = MaterialTheme.typography.titleLarge)
                        Text("Entries: ${p.manifest.entryCount}")
                        Text("Media files: ${p.manifest.mediaCount}")
                        Text("Encrypted: ${if (p.manifest.encrypted) "Yes (AES-256)" else "No"}")
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val uri = selectedUri ?: return@Button
                                restoring = true
                                status = "Restoring…"
                                error = null
                                scope.launch {
                                    runCatching {
                                        val existingIds = mutableSetOf<String>()
                                        container.diaryRepository.getAllOnce().forEach { existingIds.add(it.id) }
                                        BackupManager.restore(
                                            context = context,
                                            uri = uri,
                                            password = password.ifBlank { null },
                                            onExistingEntry = { entry -> existingIds.contains(entry.id) },
                                            saveEntry = { entry, tags ->
                                                container.diaryRepository.saveEntry(entry, tags)
                                            },
                                            saveMedia = { attachment ->
                                                container.diaryRepository.attachMedia(attachment)
                                            }
                                        )
                                    }.onSuccess {
                                        restoring = false
                                        status = "Restore complete. Entries and media merged."
                                        preview = null
                                        selectedUri = null
                                    }.onFailure {
                                        restoring = false
                                        error = it.message
                                        status = null
                                    }
                                }
                            },
                            enabled = !restoring,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (restoring) "Restoring…" else "Confirm restore")
                        }
                    }
                }
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            status?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
