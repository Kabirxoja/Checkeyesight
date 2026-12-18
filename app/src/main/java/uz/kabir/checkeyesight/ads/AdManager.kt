package uz.kabir.checkeyesight.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/** Keeps one interstitial ready for destinations that require an ad view. */
object AdManager {
    private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2308961496919002/3476656010"

    private var interstitial: InterstitialAd? = null
    private var isLoading = false

    fun preload(context: Context) {
        if (interstitial != null || isLoading) return

        isLoading = true
        InterstitialAd.load(
            context.applicationContext,
            INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    interstitial = null
                }
            }
        )
    }

    /**
     * Opens the destination only after the preloaded interstitial is dismissed.
     * An unavailable or failed ad never permits navigation.
     */
    fun showIfReady(
        activity: Activity,
        onUnavailable: () -> Unit,
        onContinue: () -> Unit,
    ) {
        val ad = interstitial
        if (ad == null) {
            preload(activity)
            onUnavailable()
            return
        }

        interstitial = null
        var continued = false
        fun continueOnce() {
            if (continued) return
            continued = true
            preload(activity)
            onContinue()
        }

        fun unavailableOnce() {
            if (continued) return
            continued = true
            preload(activity)
            onUnavailable()
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = continueOnce()

            override fun onAdFailedToShowFullScreenContent(adError: AdError) = unavailableOnce()
        }
        ad.show(activity)
    }
}
