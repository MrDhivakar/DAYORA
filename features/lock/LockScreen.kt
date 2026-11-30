package online.dhiva404.dayora.features.lock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer

class LockViewModel(private val container: AppContainer) : ViewModel() {
    var password by mutableStateOf("")
    var pin by mutableStateOf("")
    var pattern by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var lockoutSeconds by mutableStateOf(0L)
    var biometricEnabled by mutableStateOf(false)
    var mode by mutableStateOf("password")

    init {
        viewModelScope.launch {
            biometricEnabled = container.lockManager.isBiometricEnabled()
            when {
                container.lockManager.isPinConfigured() -> mode = "pin"
                container.lockManager.isPatternConfigured() -> mode = "pattern"
                else -> mode = "password"
            }
        }
        viewModelScope.launch {
            while (true) {
                lockoutSeconds = container.lockManager.remainingLockoutMillis() / 1000
                delay(1000)
            }
        }
    }

    fun attempt(onSuccess: () -> Unit) {
        if (lockoutSeconds > 0) return
        viewModelScope.launch {
            val ok = when (mode) {
                "password" -> container.lockManager.verifyPassword(password)
                "pin" -> container.lockManager.verifyPin(pin)
                "pattern" -> container.lockManager.verifyPattern(pattern)
                else -> false
            }
            if (ok) {
                container.lockManager.unlock()
                onSuccess()
            } else {
                container.lockManager.recordFailedAttempt()
                error = "Incorrect. Try again."
            }
        }
    }
}

@Composable
fun LockScreen(container: AppContainer, onUnlocked: () -> Unit) {
    val vm: LockViewModel = viewModel { LockViewModel(container) }
    val context = LocalContext.current
    val activity = context as? androidx.fragment.app.FragmentActivity

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("DAYORA", style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(8.dp))
            Text("Your Life, Your Story.", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(32.dp))

            if (vm.lockoutSeconds > 0) {
                Text("Too many attempts. Try again in ${vm.lockoutSeconds}s.", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(16.dp))
            }

            when (vm.mode) {
                "password" -> {
                    OutlinedTextField(
                        value = vm.password,
                        onValueChange = { vm.password = it },
                        label = { Text("Master password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                "pin" -> {
                    OutlinedTextField(
                        value = vm.pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) vm.pin = it },
                        label = { Text("PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                "pattern" -> {
                    online.dhiva404.dayora.ui.components.PatternLock { nodes ->
                        vm.pattern = online.dhiva404.dayora.security.PatternUtils.encode(nodes)
                    }
                }
            }

            vm.error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.attempt(onUnlocked) },
                enabled = vm.lockoutSeconds == 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Unlock") }

            if (vm.biometricEnabled && activity != null) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        online.dhiva404.dayora.security.BiometricHelper.authenticate(
                            activity,
                            onSuccess = {
                                container.lockManager.unlock()
                                onUnlocked()
                            },
                            onError = { vm.error = it }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Use biometrics") }
            }
        }
    }
}