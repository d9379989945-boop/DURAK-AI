package com.durakai.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

private enum class Suit(val mark: String) { CLUBS("♣"), DIAMONDS("♦"), HEARTS("♥"), SPADES("♠") }
private data class Card(val rank: Int, val suit: Suit) {
    override fun toString() = "${listOf("", "", "", "", "", "6", "7", "8", "9", "10", "J", "Q", "K", "A")[rank]}${suit.mark}"
}
private class DurakTrainer {
    private val deck = (6..14).flatMap { r -> Suit.values().map { s -> Card(r, s) } }.shuffled().toMutableList()
    val hand = deck.take(6).toMutableList()
    val trump: Suit = deck.last().suit
    fun suggestion(): String {
        if (hand.isEmpty()) return "Рука пуста. Начни новую тренировку."
        val low = hand.filter { it.suit != trump }.minByOrNull { it.rank }
        val card = low ?: hand.minByOrNull { it.rank }!!
        return "Совет: начни с ${card}. Старайся беречь козыри и старшие карты."
    }
    fun discardOne(): String {
        if (hand.isEmpty()) return "Карты закончились."
        val card = hand.minWithOrNull(compareBy<Card> { if (it.suit == trump) 1 else 0 }.thenBy { it.rank })!!
        hand.remove(card)
        return "Тренировочный ход: ${card}. Осталось карт: ${hand.size}."
    }
}

class MainActivity : Activity() {
    private lateinit var trainer: DurakTrainer
    private lateinit var status: TextView
    private lateinit var handView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        trainer = DurakTrainer()
        showScreen()
    }

    private fun showScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 36, 24, 24)
        }
        val title = TextView(this).apply {
            text = "DURAK AI"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Тренажёр стратегии • колода 36 карт"
            textSize = 16f
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 18)
        }
        handView = TextView(this).apply {
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        val advice = Button(this).apply {
            text = "Подсказать ход"
            setOnClickListener { status.text = trainer.suggestion() }
        }
        val move = Button(this).apply {
            text = "Сделать тренировочный ход"
            setOnClickListener {
                status.text = trainer.discardOne()
                refreshHand()
            }
        }
        val restart = Button(this).apply {
            text = "Новая раздача"
            setOnClickListener {
                trainer = DurakTrainer()
                status.text = "Новая раздача готова."
                refreshHand()
            }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(TextView(this).apply { text = "Твои карты:"; textSize = 18f })
        root.addView(handView)
        root.addView(TextView(this).apply { text = "Козырь: ${trainer.trump.mark}"; textSize = 18f })
        root.addView(advice)
        root.addView(move)
        root.addView(restart)
        setContentView(root)
        status.text = "Готов к тренировке. Нажми «Подсказать ход»."
        refreshHand()
    }

    private fun refreshHand() {
        handView.text = trainer.hand.joinToString("   ")
    }
}
