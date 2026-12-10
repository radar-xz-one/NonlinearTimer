package com.nonlinear.timer

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

object AdsConsent {
    var canShowAds by mutableStateOf(false)
    var privacyRequired by mutableStateOf(false)
}

fun requestConsent(activity: ComponentActivity) {
    val info = UserMessagingPlatform.getConsentInformation(activity)
    val params = ConsentRequestParameters.Builder().apply {
        if (BuildConfig.DEBUG) setConsentDebugSettings(
            ConsentDebugSettings.Builder(activity)
                .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                .addTestDeviceHashedId("BCB1D0C7B4DE8532FEE26216513D0A84")
                .build()
        )
    }.build()
    fun finish() {
        AdsConsent.canShowAds = info.canRequestAds()
        AdsConsent.privacyRequired =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (AdsConsent.canShowAds) Thread { MobileAds.initialize(activity) {} }.start()
    }
    info.requestConsentInfoUpdate(activity, params,
        { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { finish() } },
        { finish() }
    )
}

@Composable
fun rememberBannerSize(): AdSize {
    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(widthDp) { AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, widthDp) }
}

@Composable
fun BannerAd(adSize: AdSize, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val adView = remember(adSize) {
        AdView(context).apply {
            adUnitId = BuildConfig.BANNER_AD_UNIT_ID
            setAdSize(adSize)
            loadAd(AdRequest.Builder().build())
        }
    }
    DisposableEffect(adView) { onDispose { adView.destroy() } }
    AndroidView({ adView }, modifier)
}
