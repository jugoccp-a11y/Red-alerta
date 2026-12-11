package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.utils.AlertMonitorPrefs

class ServiceRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_RESTART_MONITOR) {
            val appCtx = context.applicationContext
            val target = AlertMonitorPrefs.getTarget(appCtx)
            if (target.enabled && target.userId.isNotBlank() && target.barrioId.isNotBlank()) {
                RedActivaAlertMonitorService.startOrUpdate(appCtx)
            }
        }
    }

    companion object {
        const val ACTION_RESTART_MONITOR = "com.example.service.ACTION_RESTART_MONITOR"
    }
}
