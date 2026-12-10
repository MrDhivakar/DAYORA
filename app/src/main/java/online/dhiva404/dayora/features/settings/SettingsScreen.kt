package online.dhiva404.dayora.features.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import online.dhiva404.dayora.security.BiometricHelper
import online.dhiva404.dayora.ui.components.DayoraCard
import online.dhiva404.dayora.ui.components.DayoraLogo
import online.dhiva404.dayora.ui.components.DayoraTopBar
import online.dhiva404.dayora.ui.navigation.Routes

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val displayName = container.securityPreferences.displayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val theme = container.securityPreferences.theme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")
    val autoLock = container.securityPreferences.autoLockMillis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val biometric = container.securityPreferences.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setName(name: String) { viewModelScope.launch { container.securityPreferences.setDisplayName(name) } }
    fun setTheme(value: String) { viewModelScope.launch { container.securityPreferences.setTheme(value) } }
    fun setAutoLock(millis: Long) { viewModelScope.launch { container.securityPreferences.setAutoLockMillis(millis) } }
    fun setBiometric(on: Boolean) { viewModelScope.launch { container.securityPreferences.setBiometricEnabled(on) } }
}

@Composable
fun SettingsScreen(container: AppContainer, navController: NavController) {
    val vm: SettingsViewModel = viewModel { SettingsViewModel(container) }
    val context = LocalContext.current
    val name by vm.displayName.collectAsState()
    val theme by vm.theme.collectAsState()
    val autoLock by vm.autoLock.collectAsState()
    val biometric by vm.biometric.collectAsState()
    val canBiometric = remember { BiometricHelper.canAuthenticate(context) }

    var nameDraft by remember { mutableStateOf("") }
    var nameTouched by remember { mutableStateOf(false) }
    LaunchedEffect(name) { if (!nameTouched) nameDraft = name }

    var showAbout by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DayoraTopBar(title = "Settings", onBack = { navController.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Section("Profile") {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameTouched = true
                        nameDraft = it
                        vm.setName(it)
                    },
                    label = { Text("Display name (optional)") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }

            Section("Appearance") {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (value, label) ->
                        FilterChip(
                            selected = theme == value,
                            onClick = { vm.setTheme(value) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Section("Security") {
                Text(
                    "Auto-lock",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp)
                )
                listOf(0L to "Immediately", 30_000L to "After 30 seconds", 60_000L to "After 1 minute", 300_000L to "After 5 minutes")
                    .forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.setAutoLock(value) }
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = autoLock == value, onClick = { vm.setAutoLock(value) })
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                ListItem(
                    headlineContent = { Text("Biometric unlock") },
                    supportingContent = {
                        Text(if (canBiometric) "Fingerprint or face" else "Not available on this device")
                    },
                    trailingContent = {
                        Switch(checked = biometric, onCheckedChange = { vm.setBiometric(it) }, enabled = canBiometric)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            Section("Your data") {
                ListItem(
                    headlineContent = { Text("Export diary") },
                    supportingContent = { Text("PDF, DOCX, TXT, JSON, CSV or ZIP backup") },
                    leadingContent = { Icon(Icons.Filled.FileUpload, contentDescription = null) },
                    trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { navController.navigate(Routes.EXPORT) }
                )
                ListItem(
                    headlineContent = { Text("Restore backup") },
                    supportingContent = { Text("Merge entries from a DAYORA ZIP") },
                    leadingContent = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                    trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { navController.navigate(Routes.RESTORE) }
                )
            }

            Section("Privacy") {
                Text(
                    "Your diary stays on this device only. Entries, photos, videos and voice notes are never uploaded. " +
                        "The app shows banner ads through Google AdMob, which can use your device's advertising ID. " +
                        "Recovery is device-only: if you lose your credentials, your data cannot be recovered.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }

            if (DonationConfig.enabled) {
                Section("Support") {
                    SupportContent(onBeforeLaunch = { container.lockManager.skipNextLock() })
                }
            }

            Section("Developer") {
                ListItem(
                    headlineContent = { Text("Dhiva 404") },
                    supportingContent = { Text("Designed & developed by MrDhivakar") },
                    leadingContent = { DayoraLogo(size = 40.dp) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                ListItem(
                    headlineContent = { Text("mrdhivakar.s@gmail.com") },
                    supportingContent = { Text("Send feedback or report a problem") },
                    leadingContent = { Icon(Icons.Filled.Email, contentDescription = null) },
                    trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        container.lockManager.skipNextLock()
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:mrdhivakar.s@gmail.com"))
                            .putExtra(Intent.EXTRA_SUBJECT, "DAYORA feedback (v${BuildConfig.VERSION_NAME})")
                        runCatching { context.startActivity(intent) }
                    }
                )
                ListItem(
                    headlineContent = { Text("github.com/MrDhivakar") },
                    supportingContent = { Text("More projects") },
                    leadingContent = { Icon(Icons.Filled.Code, contentDescription = null) },
                    trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        container.lockManager.skipNextLock()
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/MrDhivakar"))
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            DayoraCard(Modifier.fillMaxWidth(), onClick = { showAbout = true }) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DayoraLogo(size = 44.dp)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text("DAYORA", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Your Life, Your Story. v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("About DAYORA") },
            text = {
                Text("Version ${BuildConfig.VERSION_NAME}\n\nA private, offline diary.\nDeveloper: Dhiva 404 (MrDhivakar)\nmrdhivakar.s@gmail.com\n\nYour diary never leaves this device.")
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        DayoraCard(Modifier.fillMaxWidth(), content = content)
    }
}
