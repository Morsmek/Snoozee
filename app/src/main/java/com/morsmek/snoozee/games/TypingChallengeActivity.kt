package com.morsmek.snoozee.games

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.morsmek.snoozee.R
import com.morsmek.snoozee.databinding.ActivityTypingChallengeBinding

/**
 * Typing Challenge: Type a randomised phrase EXACTLY to dismiss the alarm.
 * Forces fine motor control and reading comprehension — both require genuine wakefulness.
 */
class TypingChallengeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTypingChallengeBinding

    private val phrases = listOf(
        "I am awake and ready to conquer the day",
        "The early bird catches the worm",
        "Rise and shine it is time to be great",
        "No more snoozing I am up and going",
        "Today is going to be an amazing day",
        "Wide awake and feeling fantastic",
        "My brain is fully online right now",
        "Sleep is for the night not the morning",
        "I choose productivity over comfort",
        "Getting up early is a superpower"
    )

    private lateinit var targetPhrase: String
    private var currentRound = 0
    private val totalRounds = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        binding = ActivityTypingChallengeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        showNextRound()

        binding.etTyping.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                onTypingChanged(s?.toString() ?: "")
            }
        })
    }

    override fun onBackPressed() {
        // Must complete the game
    }

    private fun showNextRound() {
        targetPhrase = phrases.random()
        binding.etTyping.text?.clear()
        updateProgress()
        binding.tvPhrase.text = targetPhrase
        binding.tvStatus.text = ""
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        highlightProgress("")
    }

    private fun onTypingChanged(typed: String) {
        highlightProgress(typed)

        // Check character by character for live feedback
        val lowerTyped = typed.lowercase()
        val lowerTarget = targetPhrase.lowercase()

        when {
            lowerTyped == lowerTarget -> {
                binding.tvStatus.text = "✓ Correct!"
                binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.success_green))
                binding.etTyping.isEnabled = false
                binding.etTyping.postDelayed({
                    currentRound++
                    if (currentRound >= totalRounds) {
                        gameCompleted()
                    } else {
                        binding.etTyping.isEnabled = true
                        showNextRound()
                    }
                }, 600)
            }
            lowerTarget.startsWith(lowerTyped) -> {
                binding.tvStatus.text = "Keep typing…"
                binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            }
            else -> {
                binding.tvStatus.text = "Oops, doesn't match"
                binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.alarm_red))
            }
        }
    }

    private fun highlightProgress(typed: String) {
        // Show how far along the user is with a simple character counter hint
        val percent = if (targetPhrase.isEmpty()) 0
            else (typed.length.coerceAtMost(targetPhrase.length) * 100) / targetPhrase.length
        binding.progressBar.progress = percent
    }

    private fun updateProgress() {
        binding.tvProgress.text = "Phrase ${currentRound + 1} of $totalRounds"
        binding.progressBar.max = 100
        binding.progressBar.progress = 0
    }

    private fun gameCompleted() {
        setResult(Activity.RESULT_OK)
        finish()
    }
}
