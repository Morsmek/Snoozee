package com.morsmek.snoozee.games

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.morsmek.snoozee.R
import com.morsmek.snoozee.databinding.ActivityMemoryMatchBinding

/**
 * Memory Match: Flip cards and match all emoji pairs to dismiss the alarm.
 * 4×4 grid = 8 pairs. Simple flip simulation with color reveals.
 */
class MemoryMatchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMemoryMatchBinding
    private val handler = Handler(Looper.getMainLooper())

    private val emojis = listOf("🔥","⚡","🌊","🎯","💥","🚀","👾","🎪")
    private lateinit var cards: MutableList<CardData>
    private val flippedIndices = mutableListOf<Int>()
    private var matchedPairs = 0
    private var isChecking = false

    data class CardData(val emoji: String, var isFlipped: Boolean = false, var isMatched: Boolean = false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        binding = ActivityMemoryMatchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initGame()
    }

    override fun onBackPressed() {
        // Must complete the game
    }

    private fun initGame() {
        matchedPairs = 0
        flippedIndices.clear()
        isChecking = false

        val pairs = (emojis + emojis).shuffled()
        cards = pairs.map { CardData(it) }.toMutableList()

        buildGrid()
        updateProgress()
    }

    private fun buildGrid() {
        binding.gridLayout.removeAllViews()
        binding.gridLayout.columnCount = 4
        binding.gridLayout.rowCount = 4

        val size = resources.getDimensionPixelSize(R.dimen.card_size)
        val margin = resources.getDimensionPixelSize(R.dimen.card_margin)

        cards.forEachIndexed { index, _ ->
            val cardView = CardView(this).apply {
                radius = resources.getDimension(R.dimen.card_radius)
                cardElevation = 4f
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_back))
            }

            val label = TextView(this).apply {
                textSize = 28f
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                gravity = android.view.Gravity.CENTER
                text = "?"
                setTextColor(ContextCompat.getColor(context, R.color.card_back_text))
            }

            cardView.addView(label, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                gravity = android.view.Gravity.CENTER
            })

            val params = GridLayout.LayoutParams().apply {
                width = size
                height = size
                setMargins(margin, margin, margin, margin)
            }

            cardView.setOnClickListener { onCardClicked(index, cardView, label) }
            binding.gridLayout.addView(cardView, params)
        }
    }

    private fun onCardClicked(index: Int, cardView: CardView, label: TextView) {
        if (isChecking) return
        val card = cards[index]
        if (card.isFlipped || card.isMatched) return
        if (flippedIndices.size >= 2) return

        card.isFlipped = true
        flipCardUp(cardView, label, card.emoji)
        flippedIndices.add(index)

        if (flippedIndices.size == 2) {
            isChecking = true
            handler.postDelayed({ checkMatch() }, 800)
        }
    }

    private fun flipCardUp(cardView: CardView, label: TextView, emoji: String) {
        cardView.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_front))
        label.text = emoji
        label.setTextColor(ContextCompat.getColor(this, R.color.card_front_text))
    }

    private fun flipCardDown(cardView: CardView, label: TextView) {
        cardView.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_back))
        label.text = "?"
        label.setTextColor(ContextCompat.getColor(this, R.color.card_back_text))
    }

    private fun markMatched(cardView: CardView) {
        cardView.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_matched))
    }

    private fun checkMatch() {
        val idx1 = flippedIndices[0]
        val idx2 = flippedIndices[1]

        if (cards[idx1].emoji == cards[idx2].emoji) {
            cards[idx1].isMatched = true
            cards[idx2].isMatched = true
            markMatchedCards(idx1, idx2)
            matchedPairs++
            updateProgress()
            if (matchedPairs == emojis.size) {
                handler.postDelayed({ gameCompleted() }, 400)
            }
        } else {
            unflipCards(idx1, idx2)
        }

        flippedIndices.clear()
        isChecking = false
    }

    private fun markMatchedCards(idx1: Int, idx2: Int) {
        val grid = binding.gridLayout
        markMatched(grid.getChildAt(idx1) as CardView)
        markMatched(grid.getChildAt(idx2) as CardView)
    }

    private fun unflipCards(idx1: Int, idx2: Int) {
        cards[idx1].isFlipped = false
        cards[idx2].isFlipped = false
        val grid = binding.gridLayout
        val card1 = grid.getChildAt(idx1) as CardView
        val card2 = grid.getChildAt(idx2) as CardView
        val label1 = card1.getChildAt(0) as TextView
        val label2 = card2.getChildAt(0) as TextView
        flipCardDown(card1, label1)
        flipCardDown(card2, label2)
    }

    private fun updateProgress() {
        binding.tvProgress.text = "${matchedPairs} / ${emojis.size} pairs matched"
        binding.progressBar.max = emojis.size
        binding.progressBar.progress = matchedPairs
    }

    private fun gameCompleted() {
        setResult(Activity.RESULT_OK)
        finish()
    }
}
