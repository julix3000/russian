package com.example.meow.ui.accents

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.meow.data.AccentRepository
import com.example.meow.ui.common.CheckedResult
import com.example.meow.ui.common.EmptyState
import com.example.meow.ui.common.TrainerColors
import com.example.meow.ui.common.TrainerScreen
import com.example.meow.ui.common.calcNewRate
import com.example.meow.ui.common.loadRateOrNull
import com.example.meow.ui.common.pickNextIndex
import com.example.meow.ui.common.saveRate
import com.example.meow.ui.common.addMistake
import com.example.meow.ui.common.AnsweredEntry

data class AccentCard(
    val word: String,
    val stressedIndex: Int,
    val ruleTitle: String,
    val ruleExplanation: String,
    var rate: Double
)

@Composable
fun AccentScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val sharedPreferences = remember {
        context.getSharedPreferences("ege_prefs_accents", Context.MODE_PRIVATE)
    }
    var maxStreak by remember {
        mutableIntStateOf(sharedPreferences.getInt("max_streak_accents", 0))
    }

    val wordsList = remember {
        AccentRepository.loadAccentsOnce(context)
        AccentRepository.getAllAccents().onEach { card ->
            sharedPreferences.loadRateOrNull(card.word)?.let { card.rate = it }
        }
    }
    var ratingSum by remember(wordsList) { mutableDoubleStateOf(wordsList.sumOf { it.rate }) }
    val mistakes = remember { ArrayDeque<String>() }

    var currentIndex by remember {
        mutableIntStateOf(
            pickNextIndex( wordsList.size, ratingSum, mistakes = mistakes, wordOf = { wordsList[it].word }
            ) { wordsList[it].rate } ) }
    var selectedVowelIndex by remember { mutableStateOf<Int?>(null) }
    var isChecked by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var showRule by remember { mutableStateOf(false) }

    val history = remember { mutableStateListOf<AnsweredEntry<Int>>() }
    var viewPos by remember { mutableIntStateOf(0) }

    var currentStreak by remember { mutableIntStateOf(0) }

    val currentCard = if (wordsList.isNotEmpty()) wordsList[currentIndex] else null

    if (currentCard == null) {
        EmptyState("Слова для ударений не найдены")
        return
    }
    val reviewing = isChecked && viewPos < history.lastIndex
    val shownCard = if (reviewing) wordsList[history[viewPos].cardIndex] else currentCard
    val shownSelected: Int? = if (reviewing) history[viewPos].answer else selectedVowelIndex

    // adaptive font size
    val wordLength = currentCard.word.length
    val adaptiveFontSize = when {
        wordLength > 15 -> 23.sp
        wordLength > 13 -> 26.sp
        else -> 32.sp
    }
    val selectedAdaptiveSize = when {
        wordLength > 17 -> 25.sp
        wordLength > 15 -> 28.sp
        else -> 34.sp
    }

    TrainerScreen(
        currentIndex = currentIndex,
        total = wordsList.size,
        currentStreak = currentStreak,
        maxStreak = maxStreak,
        onBack = onBack,
        hint = "Выберите гласную с ударением",
        isChecked = isChecked,
        canSubmit = selectedVowelIndex != null,
        onActionClick = {
            if (!isChecked) {
                if (selectedVowelIndex != null) {
                    isCorrect = (selectedVowelIndex == currentCard.stressedIndex)
                    isChecked = true

                    history.add(AnsweredEntry(currentIndex, selectedVowelIndex!!))
                    if (history.size > 5) history.removeAt(0)
                    viewPos = history.lastIndex

                    val oldRate = currentCard.rate
                    val newRate = calcNewRate(currentCard.rate, isCorrect)
                    currentCard.rate = newRate
                    ratingSum += newRate - oldRate
                    sharedPreferences.saveRate(currentCard.word, newRate)

                    if (isCorrect) {
                        currentStreak++
                        if (currentStreak > maxStreak) {
                            maxStreak = currentStreak
                            sharedPreferences.edit().putInt("max_streak_accents", maxStreak).apply()
                            addMistake(mistakes, currentCard.word)
                        }
                    } else {
                        currentStreak = 0
                    }
                }
            } else {
                currentIndex = pickNextIndex(
                    wordsList.size,
                    ratingSum,
                    mistakes,
                    currentIndex,
                    wordOf = { wordsList[it].word }
                ) { wordsList[it].rate }
                selectedVowelIndex = null
                isChecked = false
                showRule = false
            }
        },
        canPrev = isChecked && viewPos > 0,
        canNext = isChecked && viewPos < history.lastIndex,
        onPrev = { if (viewPos > 0) { viewPos--; showRule = false } },
        onNext = { if (viewPos < history.lastIndex) { viewPos++; showRule = false } }
    ) {
        val vowels = setOf('а', 'е', 'ё', 'и', 'о', 'у', 'ы', 'э', 'ю', 'я', 'А', 'Е', 'Ё', 'И', 'О', 'У', 'Ы', 'Э', 'Ю', 'Я')

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            shownCard.word.forEachIndexed { index, char ->
                val isVowel = vowels.contains(char)

                if (isVowel) {
                    val isSelected = shownSelected == index
                    val isThisStressed = (index == shownCard.stressedIndex)
                    val isHighlighted = isSelected || (!reviewing && isChecked && isThisStressed)

                    // Определяем цвета фона и текста
                    val backgroundColor = when {
                        reviewing -> if (isSelected) Color(0xFFEDE7F6) else Color.Transparent
                        isChecked -> {
                            if (isThisStressed) Color(0xFFE8F5E9) // green
                            else if (isSelected) Color(0xFFFFEBEE) // red
                            else Color.Transparent
                        }
                        else -> {
                            if (isSelected) Color(0xFFEDE7F6) else Color.Transparent
                        }
                    }

                    val textColor = when {
                        reviewing -> if (isSelected) TrainerColors.Primary else Color(0xFF383838)
                        isChecked -> {
                            if (isThisStressed) TrainerColors.Correct
                            else if (isSelected) TrainerColors.Wrong
                            else Color.DarkGray
                        }
                        else -> {
                            if (isSelected) TrainerColors.Primary else Color(0xFF383838)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .defaultMinSize(minWidth = 20.dp, minHeight = 40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isChecked) {
                                selectedVowelIndex = index
                            }
                            .background(backgroundColor, RoundedCornerShape(6.dp))
                            .border(
                                width = 0.dp, // Рамка полностью убрана
                                color = Color.Transparent,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isHighlighted) char.toString().uppercase() else char.toString().lowercase(),
                            fontSize = if (isHighlighted) selectedAdaptiveSize else adaptiveFontSize,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 0.dp)
                        )
                    }
                } else {
                    Text(
                        text = char.toString().lowercase(),
                        fontSize = adaptiveFontSize,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 1.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isChecked) {
            CheckedResult(
                isCorrect = isCorrect,
                rate = currentCard.rate,
                ruleTitle = currentCard.ruleTitle,
                ruleExplanation = currentCard.ruleExplanation,
                showRule = showRule,
                onToggleRule = { showRule = !showRule },
                resultFontSize = 15.sp,
                ruleNoun = if (currentCard.ruleTitle == "Запоминалка") "запоминалку" else "правило"
            )
        }
    }
}

