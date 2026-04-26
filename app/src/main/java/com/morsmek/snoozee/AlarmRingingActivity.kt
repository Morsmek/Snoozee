package com.morsmek.snoozee

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.morsmek.snoozee.databinding.ActivityAlarmRingingBinding
import com.morsmek.snoozee.games.MathChallengeActivity
import com.morsmek.snoozee.games.MemoryMatchActivity
import com.morsmek.snoozee.games.TypingChallengeActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmRingingActivity : AppCompatActivity() {

    companion object {
        private const val GAME_REQUEST_CODE = 42
    }

    private lateinit var binding: ActivityAlarmRingingBinding
    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            clockHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on and show over lock screen
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        binding = ActivityAlarmRingingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val alarmLabel = intent.getStringExtra("ALARM_LABEL") ?: "Wake up!"
        binding.tvAlarmLabel.text = alarmLabel.ifEmpty { "Wake up!" }

        updateClock()
        clockHandler.post(clockRunnable)

        val pulseAnim = AnimationUtils.loadAnimation(this, R.anim.pulse)
        binding.tvTime.startAnimation(pulseAnim)

        binding.btnStopAlarm.setOnClickListener {
            launchRandomGame()
        }

        binding.tvNeuroscienceTip.text = getString(R.string.neuroscience_tip)
    }

    override fun onBackPressed() {
        // Prevent dismissing with back button — must complete the game
    }

    override fun onDestroy() {
        super.onDestroy()
        clockHandler.removeCallbacks(clockRunnable)
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == GAME_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            dismissAlarm()
        }
        // If game was cancelled or failed, the alarm keeps ringing
    }

    private fun launchRandomGame() {
        val games = listOf(
            MathChallengeActivity::class.java,
            MemoryMatchActivity::class.java,
            TypingChallengeActivity::class.java
        )
        val gameClass = games.random()
        val intent = Intent(this, gameClass).apply {
            putExtra("ALARM_ID", this@AlarmRingingActivity.intent.getIntExtra("ALARM_ID", -1))
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, GAME_REQUEST_CODE)
    }

    private fun dismissAlarm() {
        AlarmService.stopAlarm()
        finish()
    }

    private fun updateClock() {
        val sdf = SimpleDateFormat("hh:mm", Locale.getDefault())
        val amPm = SimpleDateFormat("a", Locale.getDefault())
        binding.tvTime.text = sdf.format(Date())
        binding.tvAmPm.text = amPm.format(Date())
    }
}
