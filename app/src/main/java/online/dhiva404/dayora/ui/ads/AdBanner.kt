package online.dhiva404.dayora.ui.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay
import online.dhiva404.dayora.BuildConfig

/**
 * AdMob configuration.
 *
 * The banner unit id comes from BuildConfig: debug builds use Google's official TEST id,
 * release builds use the production id. Both are set in app/build.gradle.kts.
 */
object AdConfig {
    val BANNER_UNIT_ID: String = BuildConfig.ADMOB_BANNER_ID
}

private const val MAX_AD_WIDTH_DP = 640      // matches the centred content column on tablets
private const val RETRY_DELAY_MS = 60_000L   // try again a minute after "no fill" / offline

/**
 * Adaptive anchored banner.
 *  - Loads one ad request when shown; hides itself if it fails and retries after a minute.
 *  - Pauses and resumes with the screen so it never refreshes in the background.
 *  - Keeps a gap below the ad so it is not touching the navigation bar (accidental-click policy).
 */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(failed) {
        if (failed) {
            delay(RETRY_DELAY_MS)
            failed = false
        }
    }
    if (failed) return

    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp.coerceAtMost(MAX_AD_WIDTH_DP)

    val adView = remember(widthDp) {
        AdView(context).apply {
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
            adUnitId = AdConfig.BANNER_UNIT_ID
            adListener = object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    failed = true
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }

    val lifecycleOwner = LocalView.current.findViewTreeLifecycleOwner()
    DisposableEffect(adView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                Lifecycle.Event.ON_RESUME -> adView.resume()
                else -> Unit
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            adView.destroy()
        }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        factory = { adView }
    )
}
