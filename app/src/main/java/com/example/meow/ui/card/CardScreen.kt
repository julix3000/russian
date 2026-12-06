package com.example.meow.ui.card

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.meow.data.WordRepository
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

data class WordCard(
    val word: String,
    val missingLetter: String,
    val ruleTitle: String,
    val ruleExplanation: String,
    val options: List<String>,
    var rate: Double
)

@Composable
fun CardScreen(
    selectedCategories: Set<String>,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Working with a saved record
    val sharedPreferences = remember {
        context.getSharedPreferences("ege_prefs", Context.MODE_PRIVATE)
    }
    var maxStreak by remember {
        mutableIntStateOf(sharedPreferences.getInt("max_streak", 0))
    }

    val wordsList = remember(selectedCategories) {
        WordRepository.loadWordsOnce(context)
        WordRepository.getCardsForCategories(selectedCategories).onEach { card ->
            sharedPreferences.loadRateOrNull(card.word)?.let { card.rate = it }
        }
    }
    var ratingSum by remember(wordsList) { mutableDoubleStateOf(wordsList.sumOf { it.rate }) }
    val mistakes = remember { ArrayDeque<String>() }

    var currentIndex by remember {
        mutableIntStateOf(
            pickNextIndex( wordsList.size, ratingSum, mistakes = mistakes, wordOf = { wordsList[it].word }
            ) { wordsList[it].rate } ) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var isChecked by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var showRule by remember { mutableStateOf(false) }

    val history = remember { mutableStateListOf<AnsweredEntry<String>>() }
    var viewPos by remember { mutableIntStateOf(0) }
    // Counters
    var currentStreak by remember { mutableIntStateOf(0) }

    val currentCard = if (wordsList.isNotEmpty()) wordsList[currentIndex] else null

    if (currentCard == null) {
        EmptyState("Слова для выбранных разделов не найдены")
        return
    }
    val reviewing = isChecked && viewPos < history.lastIndex
    val shownCard = if (reviewing) wordsList[history[viewPos].cardIndex] else currentCard
    val shownAnswer: String? = if (reviewing) history[viewPos].answer else selectedOption

    TrainerScreen(
        currentIndex = currentIndex,
        total = wordsList.size,
        currentStreak = currentStreak,
        maxStreak = maxStreak,
        onBack = onBack,
        hint = "Выберите правильный вариант для пропуска",
        isChecked = isChecked,
        canSubmit = selectedOption != null,
        onActionClick = {
            if (!isChecked) {
                if (selectedOption != null) {
                    isCorrect = selectedOption!!.trim().equals(currentCard.missingLetter.trim(), ignoreCase = true)
                    isChecked = true

                    history.add(AnsweredEntry(currentIndex, selectedOption!!))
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
                            sharedPreferences.edit().putInt("max_streak", maxStreak).apply()
                        }
                    } else {
                        currentStreak = 0
                        addMistake(mistakes, currentCard.word)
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
                selectedOption = null
                isChecked = false
                showRule = false
            }
        },
        canPrev = isChecked && viewPos > 0,
        canNext = isChecked && viewPos < history.lastIndex,
        onPrev = { if (viewPos > 0) { viewPos--; showRule = false } },
        onNext = { if (viewPos < history.lastIndex) { viewPos++; showRule = false } }
    ) {
        val wordLength = shownCard.word.length
        val adaptiveFontSize = when {
            wordLength > 17 -> 23.sp
            wordLength > 13 -> 26.sp
            else -> 32.sp
        }
        val adaptiveBoxHeight = when {
            wordLength > 12 -> 42.dp
            wordLength > 9 -> 46.dp
            else -> 52.dp
        }

        // word
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            val underscoreIndex = shownCard.word.indexOf('_').let { if (it == -1) 0 else it }
            val partBefore = if (shownCard.word.contains('_')) shownCard.word.substring(0, underscoreIndex) else shownCard.word
            val partAfter = if (shownCard.word.contains('_')) shownCard.word.substring(underscoreIndex + 1) else ""

            Text(
                text = partBefore,
                fontSize = adaptiveFontSize,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 1.sp
            )

            // skip
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .defaultMinSize(minWidth = 38.dp)
                    .height(adaptiveBoxHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isChecked) Color(0xFFF5F5F5) else Color(0xFFEDE7F6))
                    .border(
                        2.dp,
                        if (isChecked) Color.LightGray else TrainerColors.Primary,
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        reviewing -> shownAnswer?.uppercase() ?: "_"
                        isChecked -> currentCard.missingLetter.uppercase()
                        else -> selectedOption?.uppercase() ?: "_"
                    },
                    fontSize = adaptiveFontSize,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        reviewing -> TrainerColors.Primary
                        isChecked -> if (isCorrect) TrainerColors.Correct else TrainerColors.Wrong
                        else -> TrainerColors.Primary
                    },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            Text(
                text = partAfter,
                fontSize = adaptiveFontSize,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // buttons with letter variants
        if (!isChecked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                shownCard.options.forEach { option ->
                    val isSelected = selectedOption == option
                    Button(
                        onClick = { selectedOption = option },
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) TrainerColors.Primary else Color(0xFFF3E5F5)
                        )
                    ) {
                        Text(
                            text = option.uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else TrainerColors.Primary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (isChecked) {
            CheckedResult(
                isCorrect = isCorrect,
                rate = shownCard.rate,
                ruleTitle = shownCard.ruleTitle,
                ruleExplanation = shownCard.ruleExplanation,
                showRule = showRule,
                onToggleRule = { showRule = !showRule },
                resultFontSize = 16.sp,
                showResult = !reviewing
            )
        }
    }
}

