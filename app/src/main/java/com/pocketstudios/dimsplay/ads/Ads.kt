package com.pocketstudios.dimsplay.ads

import android.app.Activity
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.pocketstudios.dimsplay.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Ad consent and the Google Mobile Ads SDK. On every launch the consent status is refreshed with
 * Google's User Messaging Platform, which shows the GDPR (EEA, UK, Switzerland) or U.S. state
 * privacy message when the user's region requires one. The ads SDK starts, and the banner loads,
 * only once UMP says ads may be requested.
 */
object Ads {
    private const val TAG = "Ads"

    private val _ready = MutableStateFlow(false)

    /** True once the ads SDK is initialized with consent settled; the banner loads after this. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)

    /** True when the user's region requires a way to change their ad consent from inside the app. */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private val initStarted = AtomicBoolean(false)

    /** Refreshes consent, shows the consent form if needed, then starts the ads SDK. Call from onCreate. */
    fun gatherConsent(activity: Activity) {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            consentParameters(activity),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form error ${error.errorCode}: ${error.message}")
                    updatePrivacyOptions(consent)
                    if (consent.canRequestAds()) initialize(activity)
                }
            },
            { error ->
                // Offline or misconfigured: fall back to the consent saved from an earlier launch.
                Log.w(TAG, "Consent update failed ${error.errorCode}: ${error.message}")
                if (consent.canRequestAds()) initialize(activity)
            },
        )
        // Consent given on an earlier launch lets ads start while the refresh runs.
        if (consent.canRequestAds()) initialize(activity)
    }

    private fun consentParameters(activity: Activity): ConsentRequestParameters {
        val builder = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false)
        val testDevices = activity.resources.getStringArray(R.array.ump_test_devices)
        if (testDevices.isNotEmpty()) {
            builder.setConsentDebugSettings(
                ConsentDebugSettings.Builder(activity)
                    .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                    .apply { testDevices.forEach(::addTestDeviceHashedId) }
                    .build(),
            )
        }
        return builder.build()
    }

    /** Shows Google's privacy options form, where the user can change or withdraw ad consent. */
    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options error ${error.errorCode}: ${error.message}")
            updatePrivacyOptions(UserMessagingPlatform.getConsentInformation(activity))
        }
    }

    private fun updatePrivacyOptions(consent: ConsentInformation) {
        _privacyOptionsRequired.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun initialize(activity: Activity) {
        if (!initStarted.compareAndSet(false, true)) return
        val app = activity.applicationContext
        val config = InitializationConfig.Builder(app.getString(R.string.admob_app_id)).build()
        // The SDK must be initialized off the main thread to avoid an ANR.
        thread(name = "ads-init") {
            MobileAds.initialize(app, config) { _ready.value = true }
        }
    }
}
