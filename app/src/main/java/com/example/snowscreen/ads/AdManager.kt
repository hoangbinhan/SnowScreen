package com.hoangbinhan.snowscreen.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.hoangbinhan.snowscreen.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central place for every ad decision. Rules:
 *  - Pro users: NOTHING is ever loaded or shown ([isPro] is checked before every load/show).
 *  - Consent (UMP) is gathered first; ads are only requested when [ConsentInformation.canRequestAds].
 *  - Interstitial is shown only at natural breaks (user pressed STOP), never on start / launch / overlay.
 *  - Frequency caps: warm-up after launch, min gap between interstitials, max per session.
 */
class AdManager(
    private val appContext: Context,
    private val isPro: () -> Boolean,
    /** Receives whether analytics collection may run; true when consent is not required or was given. */
    private val onAnalyticsAllowed: (Boolean) -> Unit = {}
) {
    companion object {
        private const val WARMUP_MS = 60_000L          // no interstitial in first minute of the session
        private const val MIN_GAP_MS = 3 * 60_000L     // at least 3 min between interstitials
        private const val MAX_PER_SESSION = 3
    }

    private val mobileAdsStarted = AtomicBoolean(false)
    private val sessionStart = SystemClock.elapsedRealtime()
    private var lastInterstitialAt = 0L
    private var interstitialShown = 0

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private val _rewardedReady = MutableStateFlow(false)
    /** Observable so the UI can react when the rewarded ad finishes loading (no stale snapshot). */
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()
    private var rewarded: RewardedAd? = null
        set(value) {
            field = value
            _rewardedReady.value = value != null
        }
    private var rewardedLoading = false

    private val _adsReady = MutableStateFlow(false)
    /** True once consent is resolved and the SDK started; banner waits for this. */
    val adsReady: StateFlow<Boolean> = _adsReady.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** True when UMP says the user must be able to reopen the consent form (EEA/UK/CH). Drives the "Privacy settings" button. */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /** Call from Activity.onCreate. */
    fun initialize(activity: Activity) {
        if (isPro()) return
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().apply {
            // Debug builds on a test device/emulator pretend to be in the EEA so the consent form and the
            // "Privacy settings" button can be tested. Release builds use the real location.
            if (BuildConfig.DEBUG) {
                setConsentDebugSettings(
                    ConsentDebugSettings.Builder(activity)
                        .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                        .build()
                )
            }
        }.build()
        consent.requestConsentInfoUpdate(
            activity, params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    // Errors are non-fatal: canRequestAds() still reflects last known consent.
                    refreshPrivacyOptions(consent)
                    if (consent.canRequestAds()) startAds()
                }
            },
            { /* consent info update failed: fall back to previously stored consent */
                refreshPrivacyOptions(consent)
                if (consent.canRequestAds()) startAds()
            }
        )
        // Returning users with stored consent can start immediately.
        refreshPrivacyOptions(consent)
        if (consent.canRequestAds()) startAds()
    }

    /** Reopens the consent form so the user can change or withdraw their choice. */
    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            // Errors are non-fatal; re-read the stored state either way.
            val consent = UserMessagingPlatform.getConsentInformation(activity)
            refreshPrivacyOptions(consent)
            if (!isPro() && consent.canRequestAds()) startAds()
        }
    }

    private fun refreshPrivacyOptions(consent: ConsentInformation) {
        _privacyOptionsRequired.value = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        // Every consent path ends here, so analytics follows the same decision as ads.
        onAnalyticsAllowed(consent.canRequestAds())
    }

    private fun startAds() {
        if (mobileAdsStarted.compareAndSet(false, true)) {
            MobileAds.initialize(appContext) {
                preloadInterstitial()
                preloadRewarded()
            }
        }
        _adsReady.value = true
    }

    val canRequestAds: Boolean
        get() = !isPro() && mobileAdsStarted.get()

    // ---------- Interstitial ----------

    private fun preloadInterstitial() {
        if (!canRequestAds || interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(
            appContext, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    interstitialLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    interstitialLoading = false
                }
            }
        )
    }

    /** Call when the user stops the snow effect (a natural pause point). */
    fun maybeShowInterstitial(activity: Activity) {
        if (!canRequestAds) return
        val now = SystemClock.elapsedRealtime()
        val eligible = interstitialShown < MAX_PER_SESSION &&
            now - sessionStart >= WARMUP_MS &&
            (lastInterstitialAt == 0L || now - lastInterstitialAt >= MIN_GAP_MS)
        val ad = interstitial
        if (!eligible || ad == null) {
            preloadInterstitial()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                preloadInterstitial()
            }
        }
        lastInterstitialAt = now
        interstitialShown++
        ad.show(activity)
    }

    // ---------- Rewarded ----------

    private fun preloadRewarded() {
        if (!canRequestAds || rewarded != null || rewardedLoading) return
        rewardedLoading = true
        RewardedAd.load(
            appContext, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    rewardedLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null
                    rewardedLoading = false
                }
            }
        )
    }

    /** User opted in to watch an ad. [onReward] fires only if the ad was watched to completion. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewarded
        if (!canRequestAds || ad == null) {
            preloadRewarded()
            onUnavailable()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                preloadRewarded()
                onUnavailable()
            }
        }
        ad.show(activity) { onReward() }
    }
}
