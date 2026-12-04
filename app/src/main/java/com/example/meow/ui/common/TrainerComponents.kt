package com.example.meow.ui.common

import android.content.SharedPreferences
import kotlin.math.min
import kotlin.math.round
import kotlin.random.Random

// Универсальный элемент истории (T — выбранный ответ: String для букв или Int для ударений)
data class HistoryEntry<T>(
    val wordIndex: Int,
    val selectedOption: T? = null,
    val isChecked: Boolean = false,
    val isCorrect: Boolean = false
)

// Универсальный выбор следующего слова по рейтингу (rate)
fun <T> pickNextIndexByRate(
    items: List<T>,
    excludeIndex: Int = -1,
    rateSelector: (T) -> Double
): Int {
    if (items.size <= 1) return 0

    val availableIndices = items.indices.filter { it != excludeIndex }
    val chance = Random.nextInt(100)

    val chosenGroup = when {
        chance < 60 -> availableIndices.filter { rateSelector(items[it]) in 0.45..0.55 }
        chance < 95 -> availableIndices.filter { rateSelector(items[it]) > 0.5 }
        else -> availableIndices.filter { rateSelector(items[it]) < 0.5 }
    }

    return if (chosenGroup.isNotEmpty()) chosenGroup.random() else availableIndices.random()
}

// Универсальный пересчёт и сохранение рейтинга
fun updateAndSaveRate(
    prefs: SharedPreferences,
    wordKey: String,
    currentRate: Double,
    isCorrect: Boolean,
    correctMultiplier: Double
): Double {
    val newRate = if (isCorrect) {
        round(currentRate * correctMultiplier * 10000) / 10000.0
    } else {
        round(min(1.0, currentRate * 1.2) * 10000) / 10000.0
    }
    prefs.edit().putFloat("rate_$wordKey", newRate.toFloat()).apply()
    return newRate
}
