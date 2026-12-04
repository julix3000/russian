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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.meow.data.WordRepository
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import kotlin.random.Random
import kotlin.math.min
import kotlin.math.round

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

            val savedRate = sharedPreferences.getFloat("rate_${card.word}", -1f)
            if (savedRate != -1f) {
                card.rate = savedRate.toDouble()
            }
        }
    }

    var currentIndex by remember { mutableIntStateOf(pickNextWordIndex(wordsList)) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var isChecked by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var showRule by remember { mutableStateOf(false) }

    // Counters
    var currentStreak by remember { mutableIntStateOf(0) }

    val currentCard = if (wordsList.isNotEmpty()) wordsList[currentIndex] else null

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (currentCard == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Слова для выбранных разделов не найдены", color = Color.Gray)
            }
            return@Surface
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Верхняя строка: прогресс, счетчики серии и кнопка выхода
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Слово ${currentIndex + 1} из ${wordsList.size}",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }

                // Счётчики серий в правом верхнем углу
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Подряд: $currentStreak",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6200EE)
                        )
                        Text(
                            text = "Рекорд: $maxStreak",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }

                    TextButton(onClick = onBack, contentPadding = PaddingValues(4.dp)) {
                        Text(text = "Выход", color = Color(0xFF6200EE))
                    }
                }
            }

            // Main Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Выберите правильный вариант для пропуска",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))


                        val wordLength = currentCard.word.length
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

                        // Слово с интерактивным окошком пропуска (с горизонтальной прокруткой на случай сверхдлинных слов)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            val underscoreIndex = currentCard.word.indexOf('_').let { if (it == -1) 0 else it }
                            val partBefore = if (currentCard.word.contains('_')) currentCard.word.substring(0, underscoreIndex) else currentCard.word
                            val partAfter = if (currentCard.word.contains('_')) currentCard.word.substring(underscoreIndex + 1) else ""

                            Text(
                                text = partBefore,
                                fontSize = adaptiveFontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                letterSpacing = 1.sp
                            )

                            // Окошко пропуска
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .defaultMinSize(minWidth = 38.dp)
                                    .height(adaptiveBoxHeight)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isChecked) Color(0xFFF5F5F5) else Color(0xFFEDE7F6))
                                    .border(
                                        2.dp,
                                        if (isChecked) Color.LightGray else Color(0xFF6200EE),
                                        RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isChecked) {
                                        currentCard.missingLetter.uppercase()
                                    } else {
                                        selectedOption?.uppercase() ?: "_"
                                    },
                                    fontSize = adaptiveFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChecked) {
                                        if (isCorrect) Color(0xFF2E7D32) else Color(0xFFC62828)
                                    } else {
                                        Color(0xFF6200EE)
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

                        // Кнопки с вариантами выбора
                        if (!isChecked) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                currentCard.options.forEach { option ->
                                    val isSelected = selectedOption == option
                                    Button(
                                        onClick = { selectedOption = option },
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelected) Color(0xFF6200EE) else Color(0xFFF3E5F5)
                                        )
                                    ) {
                                        Text(
                                            text = option.uppercase(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else Color(0xFF6200EE)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        if (isChecked) {
                            val resultColor = if (isCorrect) Color(0xFF2E7D32) else Color(0xFFC62828)
                            val resultText = if (isCorrect) "Правильно! ${currentCard.rate}" else "Неверно ${currentCard.rate}"



                            Text(
                                text = resultText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = resultColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            if (currentCard.ruleTitle != "") {
                                OutlinedButton(
                                    onClick = { showRule = !showRule },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(if (showRule) "Скрыть правило" else "Посмотреть правило")
                                }
                            }

                            if (showRule) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = currentCard.ruleTitle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (currentCard.ruleExplanation != "") {
                                        val annotatedExplanation = buildAnnotatedString {
                                            val index =
                                                currentCard.ruleExplanation.indexOf(
                                                    "исключен",
                                                    ignoreCase = true
                                                )
                                            if (index != -1) {
                                                append(
                                                    currentCard.ruleExplanation.substring(
                                                        0,
                                                        index
                                                    )
                                                )
                                                withStyle(
                                                    style = SpanStyle(
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.Black
                                                    )
                                                ) {
                                                    append(
                                                        currentCard.ruleExplanation.substring(
                                                            index
                                                        )
                                                    )
                                                }
                                            } else {
                                                append(currentCard.ruleExplanation)
                                            }
                                        }
                                        Text(
                                            text = annotatedExplanation,
                                            fontSize = 13.sp,
                                            color = Color.DarkGray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Нижняя кнопка подтверждения
            Button(
                onClick = {
                    if (!isChecked) {
                        if (selectedOption != null) {
                            isCorrect = selectedOption!!.trim().equals(currentCard.missingLetter.trim(), ignoreCase = true)
                            isChecked = true

                            val newRate = if (isCorrect) {
                                round(currentCard.rate * 0.9 * 10000) / 10000.0
                            } else {
                                round(min(1.0, currentCard.rate * 1.2) * 10000) / 10000.0
                            }
                            currentCard.rate = newRate

                            sharedPreferences.edit()
                                .putFloat("rate_${currentCard.word}", newRate.toFloat())
                                .apply()

                            if (isCorrect) {
                                currentStreak++
                                if (currentStreak > maxStreak) {
                                    maxStreak = currentStreak
                                    sharedPreferences.edit().putInt("max_streak", maxStreak).apply()
                                }
                            } else {
                                currentStreak = 0
                            }
                        }
                    } else {
                        currentIndex = pickNextWordIndex(wordsList, currentIndex)
                        selectedOption = null
                        isChecked = false
                        showRule = false

                    }
                },
                enabled = isChecked || selectedOption != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF6200EE),
                    disabledContainerColor = Color(0xFFE0E0E0)
                )
            ) {
                Text(
                    text = if (!isChecked) "Ответить" else "Следующее слово",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

private fun pickNextWordIndex(words: List<WordCard>, excludeIndex: Int = -1): Int {
    if (words.size <= 1) return 0

    val availableIndices = words.indices.filter { it != excludeIndex }

    val chance = Random.nextInt(100)
    val chosenGroup = when {
        chance < 60 -> availableIndices.filter {  words[it].rate in 0.45..0.55 }   // 0..49  -> 50% шанс (рейтинг 0.5)
        chance < 95 -> availableIndices.filter { words[it].rate > 0.5 } // 50..89 -> 40% шанс (рейтинг > 0.5)
        else -> availableIndices.filter { words[it].rate < 0.5 }           // 90..99 -> 10% шанс (рейтинг < 0.5)
    }

    return if (chosenGroup.isNotEmpty()) {
        chosenGroup.random()
    } else {
        availableIndices.random()
    }
}


