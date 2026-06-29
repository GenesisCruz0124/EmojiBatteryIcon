package com.emojibattery.icon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && (prefs.serviceEnabled || prefs.overlayEnabled)) {
            BatteryIconService.start(context)
        }
    }
}
