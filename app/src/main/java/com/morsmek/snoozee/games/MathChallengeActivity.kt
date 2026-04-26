package com.morsmek.snoozee.games

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.morsmek.snoozee.databinding.ActivityMathChallengeBinding
import kotlin.random.Random

/**
 * Math Challenge: Solve 5 arithmetic problems to prove your brain is awake.
 * Randomised difficulty — starts easy, gets slightly harder each round.
 */
class MathChallengeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMathChallengeBinding

    private data class Problem(val expression: String, val answer: Int)

    private val problems = mutableListOf<Problem>()
    private var currentIndex = 0
    private val totalProblems = 5

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        binding = ActivityMathChallengeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        generateProblems()
        showCurrentProblem()

        binding.btnSubmit.setOnClickListener { checkAnswer() }
        binding.etAnswer.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                checkAnswer()
                true
            } else false
        }
    }

    override fun onBackPressed() {
        // Must complete the game — no escape
    }

    private fun generateProblems() {
        problems.clear()
        repeat(totalProblems) { i ->
            problems.add(generateProblem(i))
        }
    }

    private fun generateProblem(difficulty: Int): Problem {
        val maxNum = 10 + difficulty * 5  // Increases per problem
        val a = Random.nextInt(1, maxNum)
        val b = Random.nextInt(1, maxNum)
        return when {
            difficulty < 2 -> Problem("$a + $b = ?", a + b)
            difficulty < 4 -> {
                val bigger = maxOf(a, b)
                val smaller = minOf(a, b)
                Problem("$bigger − $smaller = ?", bigger - smaller)
            }
            else -> {
                val x = Random.nextInt(2, 12)
                val y = Random.nextInt(2, 12)
                Problem("$x × $y = ?", x * y)
            }
        }
    }

    private fun showCurrentProblem() {
        val progress = "${currentIndex + 1} / $totalProblems"
        binding.tvProgress.text = progress
        binding.progressBar.max = totalProblems
        binding.progressBar.progress = currentIndex
        binding.tvProblem.text = problems[currentIndex].expression
        binding.etAnswer.text?.clear()
        binding.etAnswer.requestFocus()
        binding.tvFeedback.isVisible = false
    }

    private fun checkAnswer() {
        val input = binding.etAnswer.text.toString().trim()
        if (input.isEmpty()) {
            Toast.makeText(this, "Enter your answer!", Toast.LENGTH_SHORT).show()
            return
        }

        val userAnswer = input.toIntOrNull()
        val correctAnswer = problems[currentIndex].answer

        if (userAnswer == correctAnswer) {
            currentIndex++
            if (currentIndex >= totalProblems) {
                gameCompleted()
            } else {
                binding.tvFeedback.text = "Correct! Keep going!"
                binding.tvFeedback.isVisible = true
                binding.tvFeedback.postDelayed({ showCurrentProblem() }, 500)
            }
        } else {
            binding.tvFeedback.text = "Wrong! Try again."
            binding.tvFeedback.isVisible = true
            binding.etAnswer.text?.clear()
        }
    }

    private fun gameCompleted() {
        setResult(Activity.RESULT_OK)
        finish()
    }
}
