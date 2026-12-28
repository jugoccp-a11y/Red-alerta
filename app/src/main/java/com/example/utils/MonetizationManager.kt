package com.example.utils

import android.content.Context
import com.example.data.AppMonetizationConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Mantiene el contrato de configuración remota/monetización sin disparar
 * SDKs de publicidad ni banners de prueba en la interfaz.
 */
object MonetizationManager {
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

    private val _activeStartIoAppId = MutableStateFlow("")
    val activeStartIoAppId: StateFlow<String> = _activeStartIoAppId.asStateFlow()

    private val _sdkReadyAppId = MutableStateFlow("")
    val sdkReadyAppId: StateFlow<String> = _sdkReadyAppId.asStateFlow()

    private val _lastBannerStatus = MutableStateFlow("Desactivado (sin bloques de publicidad)")
    val lastBannerStatus: StateFlow<String> = _lastBannerStatus.asStateFlow()

    private val _testAdsEnabled = MutableStateFlow(false)
    val testAdsEnabled: StateFlow<Boolean> = _testAdsEnabled.asStateFlow()

    fun configuredStartIoAppId(): String = _activeStartIoAppId.value

    fun isStartIoConfigured(): Boolean = false

    fun reportBannerStatus(status: String) {
        _lastBannerStatus.value = status
    }

    fun setTestAdsEnabled(context: Context, enabled: Boolean) {
        _testAdsEnabled.value = false
        _lastBannerStatus.value = "Desactivado (sin bloques de publicidad)"
    }

    fun updateRemoteConfig(context: Context, config: AppMonetizationConfig?) {
        _activeStartIoAppId.value = sanitizeAppId(config?.startIoAppId.orEmpty())
        _sdkReadyAppId.value = ""
        _testAdsEnabled.value = false
        _lastBannerStatus.value = "Desactivado (sin bloques de publicidad)"
    }

    fun initIfConfigured(context: Context) {
        _sdkReadyAppId.value = ""
        _testAdsEnabled.value = false
        _lastBannerStatus.value = "Desactivado (sin bloques de publicidad)"
    }

    fun initWithAppId(context: Context, rawAppId: String) {
        _activeStartIoAppId.value = sanitizeAppId(rawAppId)
        _sdkReadyAppId.value = ""
        _testAdsEnabled.value = false
        _lastBannerStatus.value = "Desactivado (sin bloques de publicidad)"
    }
}
