package com.durakai.app

enum class Suit(val mark: String) {
    CLUBS("♣"), DIAMONDS("♦"), HEARTS("♥"), SPADES("♠")
}

data class Card(val rank: Int, val suit: Suit) {
    val label: String
        get() = "${when (rank) { 11 -> "J"; 12 -> "Q"; 13 -> "K"; 14 -> "A"; else -> rank.toString() }}${suit.mark}"
    override fun toString(): String = label
}

enum class GameMode { THROW_IN, TRANSFER }
enum class Situation { ATTACK, DEFEND, TRANSFER }

data class Advice(val title: String, val explanation: String, val card: Card? = null)

class StrategyEngine(
    private val hand: List<Card>,
    private val trump: Suit,
    private val knownOut: Set<Card> = emptySet()
) {
    private fun beats(defense: Card, attack: Card): Boolean {
        if (defense.suit == attack.suit) return defense.rank > attack.rank
        return defense.suit == trump && attack.suit != trump
    }

    private fun unseenHigherCards(card: Card): Int {
        return (card.rank + 1..14).sumOf { rank ->
            Suit.values().count { suit ->
                val candidate = Card(rank, suit)
                candidate != card && candidate !in hand && candidate !in knownOut &&
                    (suit == card.suit || suit == trump)
            }
        }
    }

    private fun attackCost(card: Card): Double {
        val sameRank = hand.count { it.rank == card.rank }
        val trumpCost = if (card.suit == trump) 9.0 else 0.0
        val pairValue = if (sameRank > 1) 1.8 else 0.0
        val futureRisk = unseenHigherCards(card) * 0.08
        return card.rank + trumpCost + pairValue + futureRisk
    }

    fun recommendAttack(): Advice {
        if (hand.isEmpty()) return Advice("Нет карт", "Начни новую раздачу.")
        val chosen = hand.minByOrNull { attackCost(it) }!!
        val pairCount = hand.count { it.rank == chosen.rank }
        val reason = buildString {
            append("Выбрана низкая по ценности карта, чтобы не тратить козырь.")
            if (pairCount > 1) append(" У тебя есть карты того же достоинства — пару лучше сохранить.")
            append(" Козырь: ${trump.mark}.")
        }
        return Advice("Атакуй картой ${chosen.label}", reason, chosen)
    }

    fun recommendDefense(attack: Card): Advice {
        val options = hand.filter { beats(it, attack) }
        if (options.isEmpty()) {
            return Advice("Побить нечем", "В руке нет карты, которая бьёт ${attack.label}. По правилам этой ситуации придётся брать карты.")
        }
        val chosen = options.minWithOrNull(
            compareBy<Card> { if (it.suit == trump && attack.suit != trump) 1 else 0 }
                .thenBy { it.rank }
        )!!
        val usesTrump = chosen.suit == trump && attack.suit != trump
        return Advice("Отбей картой ${chosen.label}", if (usesTrump)
            "Эта карта побеждает, но расходует козырь. Если можно сохранить козырь, обычно это выгоднее."
        else "Это самая дешёвая подходящая карта в руке; козырь сохраняется.", chosen)
    }

    fun recommendTransfer(attack: Card): Advice {
        val options = hand.filter { it.rank == attack.rank }
        if (options.isEmpty()) return Advice("Перевод невозможен", "Для перевода нужна карта того же достоинства, что и атакующая карта ${attack.label}.")
        val chosen = options.minWithOrNull(compareBy<Card> { if (it.suit == trump) 1 else 0 }.thenBy { it.rank })!!
        return Advice("Можно перевести картой ${chosen.label}", "Достоинство совпадает с ${attack.label}. Перед переводом проверь, что у следующего игрока достаточно карт для принятия увеличенной атаки.", chosen)
    }
}
