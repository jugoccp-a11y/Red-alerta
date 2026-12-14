package com.example.utils

import android.content.Context
import com.example.BuildConfig
import com.example.data.AppMonetizationConfig
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonetizationManager {
    @Volatile
    private var initializedAppId: String? = null

    private fun sanitizeAppId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("YOUR_", ignoreCase = true) ||
            trimmed.startsWith("MY_", ignoreCase = true) ||
            trimmed.equals("null", ignoreCase = true)
        ) {
            return ""
        }
        return trimmed
    }

    private fun readBuildConfigAppId(): String = sanitizeAppId(BuildConfig.START_IO_APP_ID)

    private val _activeStartIoAppId = MutableStateFlow(readBuildConfigAppId())
    val activeStartIoAppId: StateFlow<String> = _activeStartIoAppId.asStateFlow()

    fun configuredStartIoAppId(): String = _activeStartIoAppId.value

    fun isStartIoConfigured(): Boolean = _activeStartIoAppId.value.isNotEmpty()

    fun updateRemoteConfig(context: Context, config: AppMonetizationConfig?) {
        val remoteId = sanitizeAppId(config?.startIoAppId.orEmpty())
        val effectiveId = remoteId.ifEmpty { readBuildConfigAppId() }
        if (_activeStartIoAppId.value != effectiveId) {
            _activeStartIoAppId.value = effectiveId
        }
        if (effectiveId.isNotEmpty()) {
            initWithAppId(context, effectiveId)
        }
    }

    fun initIfConfigured(context: Context) {
        val appId = _activeStartIoAppId.value.ifEmpty { readBuildConfigAppId() }
        if (appId.isNotEmpty()) {
            initWithAppId(context, appId)
        }
    }

    fun initWithAppId(context: Context, rawAppId: String) {
        val appId = sanitizeAppId(rawAppId)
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
