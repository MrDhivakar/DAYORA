package online.dhiva404.dayora

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import online.dhiva404.dayora.ui.navigation.DayoraNavHost
import online.dhiva404.dayora.ui.theme.DayoraTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()

        val container = (application as DayoraApp).container

        var darkTheme by mutableStateOf(false)
        lifecycleScope.launch {
            container.securityPreferences.theme.collect { theme ->
                darkTheme = when (theme) {
                    "dark" -> true
                    "light" -> false
                    else -> resources.configuration.uiMode and
                        android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                        android.content.res.Configuration.UI_MODE_NIGHT_YES
                }
            }
        }

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                container.lockManager.onAppBackgrounded()
            }

            override fun onStart(owner: LifecycleOwner) {
                lifecycleScope.launch {
                    if (container.securityPreferences.onboardingComplete.first()) {
                        if (container.lockManager.shouldLockOnForeground()) {
                            container.lockManager.lock()
                        }
                    }
                }
            }
        })

        setContent {
            DayoraTheme(darkTheme = darkTheme) {
                DayoraNavHost(container)
            }
        }
    }
}