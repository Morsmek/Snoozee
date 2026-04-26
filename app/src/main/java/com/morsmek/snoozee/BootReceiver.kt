package com.morsmek.snoozee

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.morsmek.snoozee.data.AlarmDatabase
import com.morsmek.snoozee.util.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.LOCKED_BOOT_COMPLETED") return

        CoroutineScope(Dispatchers.IO).launch {
            val db = AlarmDatabase.getDatabase(context)
            val enabledAlarms = db.alarmDao().getEnabledAlarms()
            enabledAlarms.forEach { alarm ->
                AlarmScheduler.schedule(context, alarm)
            }
        }
    }
}
