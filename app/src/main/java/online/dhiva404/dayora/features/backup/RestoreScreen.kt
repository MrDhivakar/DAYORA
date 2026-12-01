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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import online.dhiva404.dayora.backup.BackupManager
import online.dhiva404.dayora.backup.RestorePreview
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.ui.components.DayoraCard
import online.dhiva404.dayora.ui.components.DayoraTopBar

@Composable
fun RestoreScreen(container: AppContainer, navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var preview by remember { mutableStateOf<RestorePreview?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var inspecting by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf(false) }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            preview = null
            status = null
            error = null
            inspecting = true
            scope.launch {
                runCatching { BackupManager.inspectBackup(context, uri, password.ifBlank { null }) }
                    .onSuccess { preview = it }
                    .onFailure { error = it.message ?: "Could not read this backup" }
                inspecting = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DayoraTopBar(title = "Restore backup", onBack = { navController.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Choose a DAYORA ZIP backup. Entries that already exist on this device are kept as they are. " +
                    "If the backup is password protected, enter the password first.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Backup password (if protected)") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    container.lockManager.skipNextLock()
                    openLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                },
                enabled = !inspecting && !restoring,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) { Text(if (inspecting) "Checking backup…" else "Choose DAYORA ZIP") }

            preview?.let { p ->
                DayoraCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Valid DAYORA backup", style = MaterialTheme.typography.titleLarge)
                        Text("Entries: ${p.manifest.entryCount}", style = MaterialTheme.typography.bodyMedium)
                        Text("Media files: ${p.manifest.mediaCount}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Encrypted: ${if (p.manifest.encrypted) "Yes (AES-256)" else "No"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val uri = selectedUri ?: return@Button
                                restoring = true
                                status = "Restoring…"
                                error = null
                                scope.launch {
                                    runCatching {
                                        val existingIds = container.diaryRepository.getAllOnce().map { it.id }.toSet()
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
                                        status = "Restore complete. Entries and media merged."
                                        preview = null
                                        selectedUri = null
                                    }.onFailure {
                                        error = it.message ?: "Restore failed"
                                        status = null
                                    }
                                    restoring = false
                                }
                            },
                            enabled = !restoring,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) { Text(if (restoring) "Restoring…" else "Confirm restore") }
                    }
                }
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            status?.let { Text(it, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
