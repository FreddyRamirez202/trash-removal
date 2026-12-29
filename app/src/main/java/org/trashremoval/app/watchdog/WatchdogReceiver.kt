package org.trashremoval.app.watchdog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Triggered after device boot or app update.
 * Strictly validates intent.action and never trusts intent.data.
 */
class WatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            WatchdogWorker.schedulePeriodic(context.applicationContext)
            WatchdogWorker.enqueueImmediate(context.applicationContext)
        }
    }
}
