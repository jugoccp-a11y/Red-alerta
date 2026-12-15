package com.example.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.example.data.AppMonetizationConfig
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonetizationManager {
    private const val TAG = "MonetizationManager"
    private const val PREFS_NAME = "red_activa_monetization_prefs"
    private const val KEY_TEST_ADS = "owner_test_ads_enabled"

    @Volatile
    private var initializedAppId: String? = null

    fun sanitizeAppId(raw: String): String {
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

    private val _sdkReadyAppId = MutableStateFlow("")
    val sdkReadyAppId: StateFlow<String> = _sdkReadyAppId.asStateFlow()

    private val _lastBannerStatus = MutableStateFlow("Esperando inicialización...")
    val lastBannerStatus: StateFlow<String> = _lastBannerStatus.asStateFlow()

    private val _testAdsEnabled = MutableStateFlow(false)
    val testAdsEnabled: StateFlow<Boolean> = _testAdsEnabled.asStateFlow()

    fun configuredStartIoAppId(): String = _activeStartIoAppId.value

    fun isStartIoConfigured(): Boolean = _activeStartIoAppId.value.isNotEmpty()

    fun reportBannerStatus(status: String) {
        _lastBannerStatus.value = status
    }

    fun setTestAdsEnabled(context: Context, enabled: Boolean) {
        _testAdsEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TEST_ADS, enabled)
            .apply()
        runCatching {
            StartAppSDK.setTestAdsEnabled(enabled)
        }
        reportBannerStatus(if (enabled) "Modo prueba activado (recargando...)" else "Modo real activado (recargando...)")
    }

    fun updateRemoteConfig(context: Context, config: AppMonetizationConfig?) {
        val remoteId = sanitizeAppId(config?.startIoAppId.orEmpty())
        val effectiveId = remoteId.ifEmpty { readBuildConfigAppId() }
        if (_activeStartIoAppId.value != effectiveId) {
            _activeStartIoAppId.value = effectiveId
        }
        if (effectiveId.isNotEmpty()) {
            initWithAppId(context, effectiveId)
        } else {
            _lastBannerStatus.value = "Sin Start.io App ID configurado"
        }
    }

    fun initIfConfigured(context: Context) {
        val appCtx = context.applicationContext
        val savedTest = appCtx
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TEST_ADS, false)
        _testAdsEnabled.value = savedTest
        val appId = _activeStartIoAppId.value.ifEmpty { readBuildConfigAppId() }
        if (appId.isNotEmpty()) {
            initWithAppId(appCtx, appId)
        } else {
            _lastBannerStatus.value = "Sin Start.io App ID configurado"
        }
    }

    fun initWithAppId(context: Context, rawAppId: String) {
        val appId = sanitizeAppId(rawAppId)
        if (appId.isEmpty()) {
            _lastBannerStatus.value = "Sin Start.io App ID configurado"
            return
        }
        if (initializedAppId == appId) {
            if (_sdkReadyAppId.value != appId) {
                _sdkReadyAppId.value = appId
            }
            return
        }
        synchronized(this) {
            if (initializedAppId == appId) return
            runCatching {
                val appCtx = context.applicationContext
                val savedTest = appCtx
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_TEST_ADS, false)
                _testAdsEnabled.value = savedTest
                StartAppSDK.setTestAdsEnabled(savedTest)
                StartAppSDK.initParams(appCtx, appId)
                    .setReturnAdsEnabled(false)
                    .setCallback {
                        _sdkReadyAppId.value = appId
                        Log.i(TAG, "Start.io SDK callback ready for $appId")
                    }
                    .init()
                StartAppAd.disableSplash()
                StartAppSDK.enableReturnAds(false)
                initializedAppId = appId
                _lastBannerStatus.value = "SDK inicializando ($appId)..."
                Handler(Looper.getMainLooper()).postDelayed({
                    if (_sdkReadyAppId.value != appId) {
                        _sdkReadyAppId.value = appId
                    }
                }, 400L)
                Log.i(TAG, "Start.io SDK init dispatched for $appId")
            }.onFailure { err ->
                _lastBannerStatus.value = "Error init SDK: ${err.message ?: "desconocido"}"
                Log.w(TAG, "Start.io SDK init failed: ${err.message}")
            }
        }
    }
}

