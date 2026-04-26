package com.morsmek.snoozee.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.morsmek.snoozee.AlarmReceiver
import com.morsmek.snoozee.data.Alarm
import java.util.Calendar

object AlarmScheduler {

    fun schedule(context: Context, alarm: Alarm) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) return
        }

        val triggerTimes = getNextTriggerTimes(alarm)
        triggerTimes.forEachIndexed { index, triggerTime ->
            val requestCode = alarm.id * 10 + index
            val intent = buildIntent(context, alarm, requestCode)
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerTime, intent),
                intent
            )
        }
    }

    fun cancel(context: Context, alarm: Alarm) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel all day-of-week slots (0-6) plus one-shot slot (0)
        for (i in 0..7) {
            val requestCode = alarm.id * 10 + i
            val intent = buildIntent(context, alarm, requestCode)
            alarmManager.cancel(intent)
        }
    }

    private fun buildIntent(context: Context, alarm: Alarm, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.morsmek.snoozee.ALARM_TRIGGER"
            putExtra("ALARM_ID", alarm.id)
            putExtra("ALARM_LABEL", alarm.label)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getNextTriggerTimes(alarm: Alarm): List<Long> {
        val now = System.currentTimeMillis()
        val days = alarm.daysOfWeek.split(",").filter { it.isNotBlank() }

        if (days.isEmpty()) {
            // One-time alarm
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
            }
            return listOf(cal.timeInMillis)
        }

        val dayMap = mapOf(
            "SUN" to Calendar.SUNDAY, "MON" to Calendar.MONDAY, "TUE" to Calendar.TUESDAY,
            "WED" to Calendar.WEDNESDAY, "THU" to Calendar.THURSDAY, "FRI" to Calendar.FRIDAY,
            "SAT" to Calendar.SATURDAY
        )

        return days.mapNotNull { day ->
            val calDay = dayMap[day] ?: return@mapNotNull null
            val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, calDay)
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.WEEK_OF_YEAR, 1)
            }
            cal.timeInMillis
        }
    }
}
