package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.utils.AlertMonitorPrefs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val appCtx = context.applicationContext
            val target = AlertMonitorPrefs.getTarget(appCtx)
            val signedInUid = Firebase.auth.currentUser?.uid ?: target.userId
            if (target.enabled && signedInUid.isNotBlank() && target.barrioId.isNotBlank()) {
                RedActivaAlertMonitorService.startOrUpdate(appCtx)
            }
            DailyCheckInScheduler.scheduleIfEnabled(appCtx)
        }
    }
}
