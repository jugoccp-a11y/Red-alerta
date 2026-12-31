package com.example.utils

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.AppMonetizationConfig
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gestiona la inicialización ética y tolerante a fallos del SDK de Start.io
 * únicamente para banners compactos en pantallas tranquilas de lectura/consulta.
 * Prohibidos anuncios intersticiales, splash ads, return ads o pop-ups.
 */
object MonetizationManager {
    private const val TAG = "StartIoBanner"
    const val DEFAULT_START_IO_APP_ID = "211434634"

    private val DISABLE_TOKENS = setOf("OFF", "DISABLED", "NONE", "FALSE", "0")

    fun sanitizeAppId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.uppercase() in DISABLE_TOKENS) return ""
        if (trimmed.startsWith("YOUR_", ignoreCase = true) ||
            trimmed.startsWith("MY_", ignoreCase = true) ||
            trimmed.equals("null", ignoreCase = true)
        ) {
            return ""
        }
        return trimmed
    }

    private fun resolveEffectiveAppId(config: AppMonetizationConfig?): String {
        val rawRemote = config?.startIoAppId?.trim().orEmpty()
        if (rawRemote.uppercase() in DISABLE_TOKENS) {
            return ""
        }
        return sanitizeAppId(rawRemote).ifBlank { DEFAULT_START_IO_APP_ID }
    }

    private val _activeStartIoAppId = MutableStateFlow(DEFAULT_START_IO_APP_ID)
    val activeStartIoAppId: StateFlow<String> = _activeStartIoAppId.asStateFlow()

    private val _sdkReadyAppId = MutableStateFlow("")
    val sdkReadyAppId: StateFlow<String> = _sdkReadyAppId.asStateFlow()

    private val _lastBannerStatus = MutableStateFlow("Listo para inicializar (solo banner compacto)")
    val lastBannerStatus: StateFlow<String> = _lastBannerStatus.asStateFlow()

    private val _testAdsEnabled = MutableStateFlow(BuildConfig.DEBUG)
    val testAdsEnabled: StateFlow<Boolean> = _testAdsEnabled.asStateFlow()

    fun configuredStartIoAppId(): String = _activeStartIoAppId.value

    fun isStartIoConfigured(): Boolean = sanitizeAppId(_activeStartIoAppId.value).isNotEmpty()

    fun isSdkReady(): Boolean {
        val current = _activeStartIoAppId.value
        return current.isNotEmpty() && _sdkReadyAppId.value == current
    }

    fun reportBannerStatus(status: String) {
        _lastBannerStatus.value = status
    }

    fun setTestAdsEnabled(context: Context, enabled: Boolean) {
        val safeEnabled = if (BuildConfig.DEBUG) enabled else false
        _testAdsEnabled.value = safeEnabled
        runCatching {
            StartAppSDK.setTestAdsEnabled(safeEnabled)
        }.onFailure { err ->
            Log.w(TAG, "No se pudo actualizar modo de prueba Start.io: ${err.message}")
        }
    }

    fun updateRemoteConfig(context: Context, config: AppMonetizationConfig?) {
        val rawRemote = config?.startIoAppId?.trim().orEmpty()
        val resolvedId = resolveEffectiveAppId(config)
        Log.i(
            TAG,
            "updateRemoteConfig: configExists=${config != null}, rawRemote='$rawRemote', resolvedAppId='$resolvedId', isDebug=${BuildConfig.DEBUG}"
        )
        _activeStartIoAppId.value = resolvedId
        if (resolvedId.isEmpty()) {
            _sdkReadyAppId.value = ""
            _lastBannerStatus.value = "Desactivado por configuración remota (app_config/monetization)"
            Log.i(TAG, "Start.io desactivado por configuración remota (rawRemote='$rawRemote')")
            return
        }
        initWithAppId(context, resolvedId)
    }

    fun initIfConfigured(context: Context) {
        val appId = sanitizeAppId(_activeStartIoAppId.value)
        if (appId.isEmpty()) {
            _sdkReadyAppId.value = ""
            _lastBannerStatus.value = "Desactivado (sin App ID activo)"
            return
        }
        initWithAppId(context, appId)
    }

    @Synchronized
    fun initWithAppId(context: Context, rawAppId: String) {
        val appId = sanitizeAppId(rawAppId)
        _activeStartIoAppId.value = appId
        if (appId.isEmpty()) {
            _sdkReadyAppId.value = ""
            _lastBannerStatus.value = "Desactivado (sin App ID válido)"
            return
        }
        if (_sdkReadyAppId.value == appId) {
            return
        }
        runCatching {
            val appContext = context.applicationContext
            StartAppSDK.initParams(appContext, appId)
                .setReturnAdsEnabled(false)
                .init()
            StartAppAd.disableSplash()
            StartAppAd.disableAutoInterstitial()
            val debugTestMode = BuildConfig.DEBUG && _testAdsEnabled.value
            StartAppSDK.setTestAdsEnabled(debugTestMode)
            _testAdsEnabled.value = debugTestMode
            _sdkReadyAppId.value = appId
            _lastBannerStatus.value = if (debugTestMode) {
                "SDK activo (modo prueba debug)"
            } else {
                "SDK activo (solo banner compacto)"
            }
            Log.i(TAG, "Start.io inicializado correctamente (debugTest=$debugTestMode, splash/return/interstitial OFF)")
        }.onFailure { err ->
            _sdkReadyAppId.value = ""
            _lastBannerStatus.value = "No disponible en este dispositivo"
            Log.e(TAG, "Start.io falló al inicializar (appId='$appId', isDebug=${BuildConfig.DEBUG}): ${err.message}", err)
        }
    }
}
