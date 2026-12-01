package online.dhiva404.dayora.features.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.security.BiometricHelper
import online.dhiva404.dayora.security.PatternUtils
import online.dhiva404.dayora.ui.components.DayoraLogo
import online.dhiva404.dayora.ui.components.PatternLock

class LockViewModel(private val container: AppContainer) : ViewModel() {
    var password by mutableStateOf("")
    var pin by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var lockoutSeconds by mutableStateOf(0L)
    var biometricEnabled by mutableStateOf(false)
    var mode by mutableStateOf("password")
    var pinConfigured by mutableStateOf(false)
    var patternConfigured by mutableStateOf(false)
    var failedCount by mutableIntStateOf(0)

    init {
        viewModelScope.launch {
            biometricEnabled = container.lockManager.isBiometricEnabled()
            pinConfigured = container.lockManager.isPinConfigured()
            patternConfigured = container.lockManager.isPatternConfigured()
            mode = when {
                pinConfigured -> "pin"
                patternConfigured -> "pattern"
                else -> "password"
            }
        }
        viewModelScope.launch {
            while (true) {
                lockoutSeconds = container.lockManager.remainingLockoutMillis() / 1000
                delay(1000)
            }
        }
    }

    fun switchMode(newMode: String) {
        mode = newMode
        error = null
        password = ""
        pin = ""
    }

    fun typeDigit(digit: Char) {
        if (pin.length < 6) {
            pin += digit
            error = null
        }
    }

    fun backspace() {
        if (pin.isNotEmpty()) pin = pin.dropLast(1)
    }

    private fun fail() {
        viewModelScope.launch {
            container.lockManager.recordFailedAttempt()
            failedCount++
            error = "Incorrect. Please try again."
            password = ""
            pin = ""
        }
    }

    private fun succeed(onSuccess: () -> Unit) {
        container.lockManager.unlock()
        onSuccess()
    }

    fun attempt(onSuccess: () -> Unit) {
        if (lockoutSeconds > 0) return
        viewModelScope.launch {
            val ok = when (mode) {
                "password" -> container.lockManager.verifyPassword(password)
                "pin" -> container.lockManager.verifyPin(pin)
                else -> false
            }
            if (ok) succeed(onSuccess) else fail()
        }
    }

    fun attemptPattern(nodes: List<Int>, onSuccess: () -> Unit) {
        if (lockoutSeconds > 0) return
        viewModelScope.launch {
            val ok = nodes.size >= 4 &&
                container.lockManager.verifyPattern(PatternUtils.encode(nodes))
            if (ok) succeed(onSuccess) else fail()
        }
    }

    fun biometricSuccess(onSuccess: () -> Unit) = succeed(onSuccess)
}

@Composable
fun LockScreen(container: AppContainer, onUnlocked: () -> Unit) {
    val vm: LockViewModel = viewModel { LockViewModel(container) }
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    fun promptBiometric() {
        if (activity == null) return
        BiometricHelper.authenticate(
            activity = activity,
            onSuccess = { vm.biometricSuccess(onUnlocked) },
            onError = { vm.error = it }
        )
    }

    // Offer biometrics straight away when the user enabled them.
    var autoPrompted by remember { mutableStateOf(false) }
    LaunchedEffect(vm.biometricEnabled) {
        if (vm.biometricEnabled && !autoPrompted) {
            autoPrompted = true
            promptBiometric()
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DayoraLogo(size = 76.dp)
            Spacer(Modifier.height(18.dp))
            Text("DAYORA", style = MaterialTheme.typography.displayLarge)
            Text(
                "Your Life, Your Story.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(28.dp))

            if (vm.lockoutSeconds > 0) {
                Text(
                    "Too many attempts. Try again in ${vm.lockoutSeconds}s.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
            }

            when (vm.mode) {
                "password" -> PasswordEntry(vm, onUnlocked)
                "pin" -> PinEntry(vm, onUnlocked)
                "pattern" -> {
                    Text(
                        "Draw your pattern",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    PatternLock(
                        onPatternComplete = { nodes -> vm.attemptPattern(nodes, onUnlocked) },
                        isError = vm.error != null,
                        resetKey = vm.failedCount,
                        modifier = Modifier.widthIn(max = 300.dp)
                    )
                }
            }

            vm.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(20.dp))

            if (vm.biometricEnabled && activity != null) {
                OutlinedButton(
                    onClick = { promptBiometric() },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Use biometrics")
                }
            }

            // Alternative unlock methods
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                if (vm.mode != "password") {
                    TextButton(onClick = { vm.switchMode("password") }) { Text("Use password") }
                }
                if (vm.mode != "pin" && vm.pinConfigured) {
                    TextButton(onClick = { vm.switchMode("pin") }) { Text("Use PIN") }
                }
                if (vm.mode != "pattern" && vm.patternConfigured) {
                    TextButton(onClick = { vm.switchMode("pattern") }) { Text("Use pattern") }
                }
            }
        }
    }
}

@Composable
private fun PasswordEntry(vm: LockViewModel, onUnlocked: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = vm.password,
        onValueChange = { vm.password = it; vm.error = null },
        label = { Text("Master password") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password"
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = { vm.attempt(onUnlocked) },
        enabled = vm.lockoutSeconds == 0L && vm.password.isNotEmpty(),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) { Text("Unlock") }
}

@Composable
private fun PinEntry(vm: LockViewModel, onUnlocked: () -> Unit) {
    // dots
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.height(24.dp)) {
        val shown = maxOf(4, vm.pin.length)
        for (i in 0 until shown) {
            val filled = i < vm.pin.length
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (filled) MaterialTheme.colorScheme.secondary else Color.Transparent)
                    .border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape)
            )
        }
    }
    Spacer(Modifier.height(20.dp))

    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("back", "0", "ok")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { key ->
                    when (key) {
                        "back" -> PadKey(onClick = { vm.backspace() }) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
                        }
                        "ok" -> PadKey(
                            onClick = { if (vm.pin.length >= 4) vm.attempt(onUnlocked) },
                            filled = vm.pin.length >= 4 && vm.lockoutSeconds == 0L
                        ) {
                            Text("OK", style = MaterialTheme.typography.titleSmall)
                        }
                        else -> PadKey(onClick = { vm.typeDigit(key[0]) }) {
                            Text(key, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PadKey(
    onClick: () -> Unit,
    filled: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(if (filled) scheme.secondary else scheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides
                (if (filled) scheme.onSecondary else scheme.onSurface)
        ) { content() }
    }
}
