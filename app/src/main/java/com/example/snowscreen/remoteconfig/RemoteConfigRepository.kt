package com.hoangbinhan.snowscreen.remoteconfig

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.hoangbinhan.snowscreen.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Remote paywall copy. A field is non-null only when the value was overridden on the server;
 * otherwise the UI shows the localized string from res/values-*, so each language stays translated.
 */
data class RemoteValues(
    val paywallHeadline: String?,
    val paywallSubheadline: String?,
    val paywallCtaLabel: String?,
    /** Holiday sale badge on the paywall, e.g. "Holiday sale -50%". Hidden when not set on the server. */
    val paywallSaleBadge: String? = null,
    /**
     * The regular price shown struck through next to the Play price during a sale, e.g. "$1.99".
     * Set it only while the Play Console price really is lowered from this amount.
     */
    val paywallOriginalPrice: String? = null
)

/**
 * Fetches Remote Config and exposes it as a [StateFlow].
 * Defaults are registered from res/xml/remote_config_defaults.xml; they are only used for the console
 * and never shown as text, so offline launches show the localized app strings.
 */
class RemoteConfigRepository(
    private val config: FirebaseRemoteConfig = FirebaseRemoteConfig.getInstance()
) {
    companion object {
        private const val MIN_FETCH_INTERVAL_SECONDS = 3600L
    }

    private val _values = MutableStateFlow(read())
    val values: StateFlow<RemoteValues> = _values.asStateFlow()

    init {
        config.setConfigSettingsAsync(
            FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(MIN_FETCH_INTERVAL_SECONDS)
                .build()
        )
        config.setDefaultsAsync(R.xml.remote_config_defaults)
            .addOnCompleteListener { _values.value = read() }
    }

    /** Fetches and activates new values in the background. Safe to call on every launch. */
    fun refresh() {
        config.fetchAndActivate().addOnCompleteListener {
            // On failure the previously activated values stay in place.
            _values.value = read()
        }
    }

    private fun read() = RemoteValues(
        paywallHeadline = remoteText("paywall_headline"),
        paywallSubheadline = remoteText("paywall_subheadline"),
        paywallCtaLabel = remoteText("paywall_cta_label"),
        paywallSaleBadge = remoteText("paywall_sale_badge"),
        paywallOriginalPrice = remoteText("paywall_original_price")
    )

    /** Returns the server value only when it was set remotely (not the in-app default). */
    private fun remoteText(key: String): String? {
        val value = config.getValue(key)
        if (value.source != FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) return null
        return value.asString().takeIf { it.isNotBlank() }
    }
}
