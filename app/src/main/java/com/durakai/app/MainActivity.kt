package com.durakai.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

private class DurakTrainer {
    private val fullDeck = (6..14).flatMap { rank -> Suit.values().map { suit -> Card(rank, suit) } }
    private var deck = fullDeck.shuffled()
    val hand = deck.take(6).toMutableList()
    val trump: Suit = deck.last().suit

    fun sampleAttack(): Card = fullDeck.filter { it !in hand }.random()
}

class MainActivity : Activity() {
    private lateinit var trainer: DurakTrainer
    private lateinit var status: TextView
    private lateinit var handView: TextView
    private lateinit var modeView: TextView
    private lateinit var attackView: TextView
    private var mode = GameMode.THROW_IN

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        trainer = DurakTrainer()
        showScreen()
    }

    private fun showScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 28, 22, 24)
        }
        root.addView(TextView(this).apply {
            text = "DURAK AI"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Стратегический тренажёр • 36 карт"
            textSize = 16f
            gravity = Gravity.CENTER
        })
        modeView = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 8)
        }
        root.addView(modeView)
        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        modes.addView(Button(this).apply {
            text = "Подкидной"
            setOnClickListener { mode = GameMode.THROW_IN; updateMode() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        modes.addView(Button(this).apply {
            text = "Переводной"
            setOnClickListener { mode = GameMode.TRANSFER; updateMode() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(modes)

        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 14)
        }
        root.addView(status)
        root.addView(TextView(this).apply { text = "Твои карты:"; textSize = 18f })
        handView = TextView(this).apply {
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 18)
        }
        root.addView(handView)
        attackView = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14)
        }
        root.addView(attackView)
        root.addView(TextView(this).apply {
            text = "Выбери игровую ситуацию:"
            textSize = 17f
        })
        root.addView(actionButton("Подсказать атаку") { advise(Situation.ATTACK) })
        root.addView(actionButton("Подсказать защиту") { advise(Situation.DEFEND) })
        root.addView(actionButton("Проверить перевод") { advise(Situation.TRANSFER) })
        root.addView(actionButton("Новая раздача") {
            trainer = DurakTrainer()
            status.text = "Новая раздача готова."
            attackView.text = ""
            refreshHand()
        })
        setContentView(root)
        updateMode()
        status.text = "Готов к тренировке. Выбери ситуацию."
        refreshHand()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { action() }
    }

    private fun updateMode() {
        modeView.text = if (mode == GameMode.THROW_IN)
            "Режим: ПОДКИДНОЙ"
        else "Режим: ПЕРЕВОДНОЙ"
    }

    private fun advise(situation: Situation) {
        val engine = StrategyEngine(trainer.hand, trainer.trump)
        val advice = when (situation) {
            Situation.ATTACK -> engine.recommendAttack()
            Situation.DEFEND -> {
                val incoming = trainer.sampleAttack()
                attackView.text = "Атакующая карта соперника: ${incoming.label}"
                engine.recommendDefense(incoming)
            }
            Situation.TRANSFER -> {
                if (mode != GameMode.TRANSFER) {
                    status.text = "Переключи режим на «Переводной», чтобы проверить перевод."
                    return
                }
                val incoming = trainer.sampleAttack()
                attackView.text = "Атакующая карта соперника: ${incoming.label}"
                engine.recommendTransfer(incoming)
            }
        }
        status.text = "${advice.title}\n${advice.explanation}"
    }

    private fun refreshHand() {
        handView.text = trainer.hand.joinToString("   ")
        attackView.text = "Козырь: ${trainer.trump.mark}"
    }
}
