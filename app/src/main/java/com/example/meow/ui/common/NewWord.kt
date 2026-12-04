package com.example.meow.ui.common

import kotlin.random.Random

fun pickNextIndex(
size: Int,
ratingSum: Double,
mistakes: List<String>,
excludeIndex: Int = -1,
wordOf: (Int) -> String,
rateOf: (Int) -> Double
): Int {

    if (size <= 1) return 0
    val averageRate = ratingSum / size
    val availableIndices = (0 until size).filter { it != excludeIndex }

    val chance = Random.nextInt(100)
    val chosenGroup = when {
        chance < 60 -> availableIndices.filter { rateOf(it) in 0.45..0.55 }     // 50% шанс (рейтинг ~0.5) новые слова
        chance < 85 -> availableIndices.filter { rateOf(it) > 0.5 }           // 35% шанс (рейтинг > 0.5) слова с ошбками
        chance < 92 -> availableIndices.filter { rateOf(it) > averageRate }
        chance < 97 -> availableIndices.filter { rateOf(it) < 0.5 }    // 5% шанс (рейтинг < 0.5)
        else -> mistakes.mapNotNull { word ->
            availableIndices.firstOrNull { wordOf(it) == word }
        }
    }

    return if (chosenGroup.isNotEmpty()) {
        chosenGroup.random()
    } else {
        availableIndices.random()
    }
}


const val MAX_MISTAKES = 50
const val MAX_COPIES = 4

fun addMistake(queue: ArrayDeque<String>, word: String) {
    if (queue.count { it == word } >= MAX_COPIES) return
    queue.addLast(word)
    if (queue.size > MAX_MISTAKES) queue.removeFirst()
}