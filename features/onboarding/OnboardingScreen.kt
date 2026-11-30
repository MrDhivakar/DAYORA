package online.dhiva404.dayora.features.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer

class OnboardingViewModel(private val container: AppContainer) : ViewModel() {
    var step by mutableStateOf(0)
    var password by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var pin by mutableStateOf("")
    var confirmPin by mutableStateOf("")
    var pattern by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var biometricAvailable by mutableStateOf(false)

    fun next() {
        error = null
        when (step) {
            0 -> step = 1
            1 -> {
                if (password.length < 8) { error = "Password must be at least 8 characters"; return }
                if (password != confirmPassword) { error = "Passwords do not match"; return }
                viewModelScope.launch {
                    container.lockManager.savePassword(password)
                    step = 2
                }
            }
            2 -> {
                if (pin.length !in listOf(4, 6)) { error = "PIN must be 4 or 6 digits"; return }
                if (pin != confirmPin) { error = "PINs do not match"; return }
                viewModelScope.launch {
                    container.lockManager.savePin(pin)
                    step = 3
                }
            }
            3 -> step = 4
            4 -> {
                if (biometricAvailable) {
                    viewModelScope.launch {
                        container.securityPreferences.setBiometricEnabled(true)
                        container.securityPreferences.completeOnboarding()
                        container.securityPreferences.setAutoLockMillis(0L)
                        onDone()
                    }
                } else {
                    viewModelScope.launch {
                        container.securityPreferences.completeOnboarding()
                        container.securityPreferences.setAutoLockMillis(0L)
                        onDone()
                    }
                }
            }
        }
    }

    var onDone: () -> Unit = {}

    fun finishWithoutBiometric() {
        viewModelScope.launch {
            container.securityPreferences.completeOnboarding()
            container.securityPreferences.setAutoLockMillis(0L)
            onDone()
        }
    }
}

@Composable
fun OnboardingScreen(container: AppContainer, onDone: () -> Unit) {
    val vm: OnboardingViewModel = viewModel { OnboardingViewModel(container) }
    vm.onDone = onDone
    LaunchedEffect(Unit) {
        vm.biometricAvailable = online.dhiva404.dayora.security.BiometricHelper.canAuthenticate(
            androidx.compose.ui.platform.LocalContext.current
        )
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (vm.step) {
                0 -> {
                    Text("DAYORA", style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("Your Life, Your Story.", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "DAYORA is offline by design. Your diary, photos, videos and voice notes stay on this device. No account. No server. No tracking.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(32.dp))
                    Button(onClick = { vm.next() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Begin")
                    }
                }
                1 -> {
                    Text("Create master password", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = vm.password,
                        onValueChange = { vm.password = it },
                        label = { Text("Master password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = vm.confirmPassword,
                        onValueChange = { vm.confirmPassword = it },
                        label = { Text("Confirm password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { vm.next() }, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
                }
                2 -> {
                    Text("Create PIN", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = vm.pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) vm.pin = it },
                        label = { Text("4 or 6 digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = vm.confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) vm.confirmPin = it },
                        label = { Text("Confirm PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { vm.next() }, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
                }
                3 -> {
                    Text("Optional pattern lock", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Draw a pattern with at least 4 dots. You can skip this step.", textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    online.dhiva404.dayora.ui.components.PatternLock { nodes ->
                        vm.pattern = online.dhiva404.dayora.security.PatternUtils.encode(nodes)
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            if (vm.pattern.isNotEmpty()) {
                                kotlinx.coroutines.MainScope().launch {
                                    container.lockManager.savePattern(vm.pattern)
                                    vm.next()
                                }
                            } else vm.next()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Continue") }
                    TextButton(onClick = { vm.next() }) { Text("Skip pattern") }
                }
                4 -> {
                    Text("Biometric unlock", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(12.dp))
                    if (vm.biometricAvailable) {
                        Text(
                            "Use your fingerprint or face to unlock DAYORA quickly. Your biometric data never leaves your device.",
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { vm.next() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Enable biometric unlock")
                        }
                        TextButton(onClick = { vm.finishWithoutBiometric() }) { Text("Not now") }
                    } else {
                        Text("Biometric authentication is not available on this device.", textAlign = TextAlign.Center)
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { vm.finishWithoutBiometric() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Finish setup")
                        }
                    }
                }
            }
        }
    }
}