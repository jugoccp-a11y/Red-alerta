package com.example.utils

import android.content.Context
import com.example.BuildConfig
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK

object MonetizationManager {
    @Volatile
    private var initializedAppId: String? = null

    fun configuredStartIoAppId(): String {
        val raw = BuildConfig.START_IO_APP_ID.trim()
        if (raw.isEmpty()) return ""
        if (raw.startsWith("YOUR_", ignoreCase = true) || raw.startsWith("MY_", ignoreCase = true)) {
            return ""
        }
        return raw
    }

    fun isStartIoConfigured(): Boolean = configuredStartIoAppId().isNotEmpty()

    fun initIfConfigured(context: Context) {
        val appId = configuredStartIoAppId()
        if (appId.isEmpty() || initializedAppId == appId) return
        synchronized(this) {
            if (initializedAppId == appId) return
            runCatching {
                StartAppSDK.initParams(context.applicationContext, appId)
                    .setReturnAdsEnabled(false)
                    .init()
                StartAppAd.disableSplash()
                StartAppSDK.enableReturnAds(false)
                initializedAppId = appId
            }
        }
    }
}
