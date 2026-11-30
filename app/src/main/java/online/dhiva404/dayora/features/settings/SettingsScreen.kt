package online.dhiva404.dayora.features.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.dhiva404.dayora.BuildConfig
import online.dhiva404.dayora.core.AppContainer

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val displayName = container.securityPreferences.displayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val theme = container.securityPreferences.theme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")
    val autoLock = container.securityPreferences.autoLockMillis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val biometric = container.securityPreferences.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setDisplayName(name: String) = viewModelScope.launch {
        container.securityPreferences.setDisplayName(name)
    }
    fun setTheme(value: String) = viewModelScope.launch {
        container.securityPreferences.setTheme(value)
    }
    fun setAutoLock(millis: Long) = viewModelScope.launch {
        container.securityPreferences.setAutoLockMillis(millis)
    }
    fun setBiometric(enabled: Boolean) = viewModelScope.launch {
        container.securityPreferences.setBiometricEnabled(enabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(container: AppContainer, navController: NavController) {
    val vm: SettingsViewModel = viewModel { SettingsViewModel(container) }
    val name by vm.displayName.collectAsState()
    val theme by vm.theme.collectAsState()
    val autoLock by vm.autoLock.collectAsState()
    val biometric by vm.biometric.collectAsState()
    var nameDraft by remember(name) { mutableStateOf(name) }
    var showAbout by mutableStateOf(false)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Text("Profile", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it; vm.setDisplayName(it) },
                    label = { Text("Display name (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text("Appearance", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (value, label) ->
                        FilterChip(
                            selected = theme == value,
                            onClick = { vm.setTheme(value) },
                            label = { Text(label) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }
            item {
                Text("Auto-lock", style = MaterialTheme.typography.titleLarge)
                listOf(0L to "Immediately", 30_000L to "30 seconds", 60_000L to "1 minute", 300_000L to "5 minutes")
                    .forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.setAutoLock(value) }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = autoLock == value, onClick = { vm.setAutoLock(value) })
                            Text(label)
                        }
                    }
            }
            item {
                Text("Security", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Biometric unlock", modifier = Modifier.weight(1f))
                    Switch(checked = biometric, onCheckedChange = { vm.setBiometric(it) })
                }
            }
            item {
                Text("Data", style = MaterialTheme.typography.titleLarge)
                ListItem(
                    headlineContent = { Text("Export diary") },
                    supportingContent = { Text("PDF, DOCX, TXT, JSON, CSV, ZIP") },
                    modifier = Modifier.clickable { navController.navigate("export") }
                )
                ListItem(
                    headlineContent = { Text("Restore backup") },
                    supportingContent = { Text("Restore from DAYORA ZIP") },
                    modifier = Modifier.clickable { navController.navigate("restore") }
                )
            }
            item {
                Text("Privacy", style = MaterialTheme.typography.titleLarge)
                Text("DAYORA keeps your diary on this device. Nothing is uploaded. Recovery is device-only — losing your credentials means losing access.", style = MaterialTheme.typography.bodyMedium)
            }
            item {
                Text("About", style = MaterialTheme.typography.titleLarge)
                ListItem(
                    headlineContent = { Text("DAYORA") },
                    supportingContent = { Text("Your Life, Your Story. v${BuildConfig.VERSION_NAME}") },
                    modifier = Modifier.clickable { showAbout = true }
                )
                Text("Developer: Dhiva 404", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("About DAYORA") },
            text = { Text("Version ${BuildConfig.VERSION_NAME}\n\nA private, offline diary.\nDeveloper: Dhiva 404\n\nYour data never leaves this device.") },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } }
        )
    }
}
