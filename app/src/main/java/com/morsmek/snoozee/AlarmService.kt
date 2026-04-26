package com.morsmek.snoozee

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.morsmek.snoozee.sound.AlarmSoundManager

class AlarmService : Service() {

    companion object {
        const val CHANNEL_ID = "snoozee_alarm_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.morsmek.snoozee.STOP_ALARM"

        private var instance: AlarmService? = null
        fun isRunning() = instance != null
        fun stopAlarm() { instance?.stopSelf() }
    }

    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var soundManager: AlarmSoundManager
    private var alarmId: Int = -1
    private var alarmLabel: String = ""

    override fun onCreate() {
        super.onCreate()
        instance = this
        soundManager = AlarmSoundManager(this)
        createNotificationChannel()

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
            "Snoozee:AlarmWakeLock"
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        alarmId = intent?.getIntExtra("ALARM_ID", -1) ?: -1
        alarmLabel = intent?.getStringExtra("ALARM_LABEL") ?: "Wake up!"

        if (!wakeLock.isHeld) {
            wakeLock.acquire(10 * 60 * 1000L) // max 10 min
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        soundManager.playRandomAlarm()
        launchAlarmActivity()

        return START_STICKY
    }

    override fun onDestroy() {
        soundManager.stop()
        if (wakeLock.isHeld) wakeLock.release()
        instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun launchAlarmActivity() {
        val activityIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_NO_HISTORY
            putExtra("ALARM_ID", alarmId)
            putExtra("ALARM_LABEL", alarmLabel)
        }
        startActivity(activityIntent)
    }

    private fun buildNotification(): Notification {
        val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY
            putExtra("ALARM_ID", alarmId)
            putExtra("ALARM_LABEL", alarmLabel)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(alarmLabel.ifEmpty { "Snoozee Alarm" })
            .setContentText("Tap to dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPi, true)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Snoozee Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarm notifications"
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }
}
