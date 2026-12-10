package online.dhiva404.dayora.ui.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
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

/** Standard 320x50 banner. Disappears if the ad cannot load (offline, no fill). */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    var failed by remember { mutableStateOf(false) }
    if (failed) return

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdConfig.BANNER_UNIT_ID
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        failed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() }
    )
}
