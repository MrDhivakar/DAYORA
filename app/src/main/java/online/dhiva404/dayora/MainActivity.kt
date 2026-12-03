package online.dhiva404.dayora

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import online.dhiva404.dayora.ui.navigation.DayoraNavHost
import online.dhiva404.dayora.ui.theme.DayoraTheme

/**
 * Extends FragmentActivity (not just ComponentActivity) because BiometricPrompt needs it.
 */
class MainActivity : FragmentActivity() {

    private val processObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            (application as DayoraApp).container.lockManager.onAppBackgrounded()
        }

        override fun onStart(owner: LifecycleOwner) {
            val container = (application as DayoraApp).container
            lifecycleScope.launch {
                if (container.securityPreferences.onboardingComplete.first() &&
                    container.lockManager.shouldLockOnForeground()
                ) {
                    container.lockManager.lock()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Hide the diary from screenshots and the recent-apps thumbnail.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        val container = (application as DayoraApp).container

        lifecycleScope.launch { container.moodRepository.seedIfNeeded() }
        lifecycleScope.launch(Dispatchers.IO) { MobileAds.initialize(this@MainActivity) }
        ProcessLifecycleOwner.get().lifecycle.addObserver(processObserver)

        setContent {
            val themePref by container.securityPreferences.theme.collectAsState(initial = "system")
            val darkTheme = when (themePref) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            // Keep status/navigation bar icon colours in sync with the in-app theme choice.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { _ -> darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
                        Color.argb(0x80, 0x1b, 0x1b, 0x1b)
                    ) { _ -> darkTheme }
                )
                onDispose { }
            }

            DayoraTheme(darkTheme = darkTheme) {
                DayoraNavHost(container)
            }
        }
    }

    override fun onDestroy() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processObserver)
        super.onDestroy()
    }
}
