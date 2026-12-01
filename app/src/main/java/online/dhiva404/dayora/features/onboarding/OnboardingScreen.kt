package online.dhiva404.dayora.features.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.security.BiometricHelper
import online.dhiva404.dayora.security.PatternUtils
import online.dhiva404.dayora.ui.components.DayoraLogo
import online.dhiva404.dayora.ui.components.PatternLock

private const val LAST_STEP = 5

class OnboardingViewModel(private val container: AppContainer) : ViewModel() {
    var step by mutableIntStateOf(0)
    var name by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var pin by mutableStateOf("")
    var confirmPin by mutableStateOf("")
    var pattern by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var biometricAvailable by mutableStateOf(false)
    var onDone: () -> Unit = {}

    fun back() {
        error = null
        if (step > 0) step--
    }

    fun saveNameAndContinue() {
        error = null
        viewModelScope.launch {
            container.securityPreferences.setDisplayName(name.trim())
            step = 2
        }
    }

    fun savePasswordAndContinue() {
        error = null
        if (password.length < 8) { error = "Password must be at least 8 characters."; return }
        if (password != confirmPassword) { error = "Passwords do not match."; return }
        viewModelScope.launch {
            container.lockManager.savePassword(password)
            step = 3
        }
    }

    fun savePinAndContinue() {
        error = null
        if (pin.length != 4 && pin.length != 6) { error = "PIN must be 4 or 6 digits."; return }
        if (pin != confirmPin) { error = "PINs do not match."; return }
        viewModelScope.launch {
            container.lockManager.savePin(pin)
            step = 4
        }
    }

    fun onPatternDrawn(nodes: List<Int>) {
        if (nodes.size < 4) {
            pattern = ""
            error = "Connect at least 4 dots."
        } else {
            pattern = PatternUtils.encode(nodes)
            error = null
        }
    }

    fun savePatternAndContinue() {
        if (pattern.isEmpty()) { error = "Draw a pattern first, or skip this step."; return }
        viewModelScope.launch {
            container.lockManager.savePattern(pattern)
            step = 5
        }
    }

    fun skipPattern() {
        error = null
        pattern = ""
        step = 5
    }

    fun finish(enableBiometric: Boolean) {
        viewModelScope.launch {
            container.securityPreferences.setBiometricEnabled(enableBiometric)
            container.securityPreferences.setAutoLockMillis(0L)
            container.securityPreferences.completeOnboarding()
            onDone()
        }
    }
}

@Composable
fun OnboardingScreen(container: AppContainer, onDone: () -> Unit) {
    val vm: OnboardingViewModel = viewModel { OnboardingViewModel(container) }
    vm.onDone = onDone
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        vm.biometricAvailable = BiometricHelper.canAuthenticate(context)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (vm.step > 0) {
                StepDots(current = vm.step, total = LAST_STEP)
            } else {
                Spacer(Modifier.height(28.dp))
            }

            Crossfade(
                targetState = vm.step,
                label = "onboarding-step",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (step) {
                        0 -> WelcomeStep(onBegin = { vm.step = 1 })
                        1 -> StepFrame(
                            icon = null,
                            title = "What should we call you?",
                            subtitle = "Optional. Your name is only used for greetings on this device."
                        ) {
                            OutlinedTextField(
                                value = vm.name,
                                onValueChange = { vm.name = it },
                                label = { Text("Your name") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(20.dp))
                            PrimaryAction("Continue") { vm.saveNameAndContinue() }
                        }
                        2 -> StepFrame(
                            icon = Icons.Filled.Lock,
                            title = "Create master password",
                            subtitle = "This protects your diary. There is no recovery, so choose something you will remember."
                        ) {
                            OutlinedTextField(
                                value = vm.password,
                                onValueChange = { vm.password = it },
                                label = { Text("Master password") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = vm.confirmPassword,
                                onValueChange = { vm.confirmPassword = it },
                                label = { Text("Confirm password") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            ErrorText(vm.error)
                            Spacer(Modifier.height(20.dp))
                            PrimaryAction("Continue") { vm.savePasswordAndContinue() }
                        }
                        3 -> StepFrame(
                            icon = Icons.Filled.Shield,
                            title = "Create a quick PIN",
                            subtitle = "A 4 or 6 digit PIN for faster unlocking."
                        ) {
                            OutlinedTextField(
                                value = vm.pin,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) vm.pin = it },
                                label = { Text("4 or 6 digit PIN") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = vm.confirmPin,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) vm.confirmPin = it },
                                label = { Text("Confirm PIN") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            ErrorText(vm.error)
                            Spacer(Modifier.height(20.dp))
                            PrimaryAction("Continue") { vm.savePinAndContinue() }
                        }
                        4 -> StepFrame(
                            icon = null,
                            title = "Pattern lock",
                            subtitle = "Optional. Connect at least 4 dots, or skip this step."
                        ) {
                            PatternLock(
                                onPatternComplete = { vm.onPatternDrawn(it) },
                                modifier = Modifier.widthIn(max = 280.dp)
                            )
                            ErrorText(vm.error)
                            Spacer(Modifier.height(16.dp))
                            PrimaryAction("Save pattern") { vm.savePatternAndContinue() }
                            TextButton(onClick = { vm.skipPattern() }) { Text("Skip pattern") }
                        }
                        else -> StepFrame(
                            icon = Icons.Filled.Fingerprint,
                            title = "Biometric unlock",
                            subtitle = if (vm.biometricAvailable) {
                                "Use your fingerprint or face to unlock DAYORA. Your biometric data never leaves your device."
                            } else {
                                "Biometric unlock is not available on this device. You can still use your password and PIN."
                            }
                        ) {
                            if (vm.biometricAvailable) {
                                PrimaryAction("Enable biometric unlock") { vm.finish(true) }
                                TextButton(onClick = { vm.finish(false) }) { Text("Not now") }
                            } else {
                                PrimaryAction("Finish setup") { vm.finish(false) }
                            }
                        }
                    }
                }
            }

            if (vm.step in 1 until LAST_STEP + 1 && vm.step > 1) {
                TextButton(
                    onClick = { vm.back() },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                ) { Text("Back") }
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun WelcomeStep(onBegin: () -> Unit) {
    DayoraLogo(size = 96.dp)
    Spacer(Modifier.height(22.dp))
    Text("DAYORA", style = MaterialTheme.typography.displayLarge)
    Spacer(Modifier.height(4.dp))
    Text(
        "Your Life, Your Story.",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.secondary
    )
    Spacer(Modifier.height(22.dp))
    Text(
        "A private diary that lives only on this device. No account. No server. No tracking. " +
            "Your entries, photos, videos and voice notes are encrypted and belong to you.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(32.dp))
    PrimaryAction("Begin", onBegin)
}

@Composable
private fun StepFrame(
    icon: ImageVector?,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    if (icon != null) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
    }
    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(24.dp))
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun PrimaryAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) { Text(label) }
}

@Composable
private fun ErrorText(message: String?) {
    if (message != null) {
        Spacer(Modifier.height(10.dp))
        Text(
            message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StepDots(current: Int, total: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        for (i in 1..total) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(if (i == current) 10.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (i <= current) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}
