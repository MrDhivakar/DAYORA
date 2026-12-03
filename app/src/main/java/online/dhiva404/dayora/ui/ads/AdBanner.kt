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

/**
 * AdMob configuration.
 *
 * These are Google's official TEST ids, so you can run the app safely (never tap your own live ads).
 * To earn money: create an app + a Banner ad unit in the AdMob console, then put your
 * App ID in res/values/strings.xml (admob_app_id) and your Banner unit id below.
 */
object AdConfig {
    const val BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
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
