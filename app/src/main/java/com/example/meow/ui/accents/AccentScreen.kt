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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.meow.data.AccentRepository
import kotlin.math.min
import kotlin.math.round
import kotlin.random.Random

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
            val savedRate = sharedPreferences.getFloat("rate_${card.word}", -1f)
            if (savedRate != -1f) {
                card.rate = savedRate.toDouble()
            }
        }
    }

    var currentIndex by remember { mutableIntStateOf(pickNextWordIndex(wordsList)) }
    var selectedVowelIndex by remember { mutableStateOf<Int?>(null) }
    var isChecked by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var showRule by remember { mutableStateOf(false) }
    var currentStreak by remember { mutableIntStateOf(0) }

    val currentCard = if (wordsList.isNotEmpty()) wordsList[currentIndex] else null

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (currentCard == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Слова для ударений не найдены", color = Color.Gray)
            }
            return@Surface
        }

        // Вычисляем адаптивный размер шрифта под длину слова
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Верхняя строка (прогресс, серия, выход)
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

            // Основная карточка со словом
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
                            text = "Выберите гласную с ударением",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        val vowels = setOf('а', 'е', 'ё', 'и', 'о', 'у', 'ы', 'э', 'ю', 'я', 'А', 'Е', 'Ё', 'И', 'О', 'У', 'Ы', 'Э', 'Ю', 'Я')

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            currentCard.word.forEachIndexed { index, char ->
                                val isVowel = vowels.contains(char)

                                if (isVowel) {
                                    val isSelected = selectedVowelIndex == index
                                    val isThisStressed = (index == currentCard.stressedIndex)

                                    // Определяем цвета фона и текста
                                    val backgroundColor = when {
                                        isChecked -> {
                                            if (isThisStressed) Color(0xFFE8F5E9) // Зеленый фон для правильной
                                            else if (isSelected) Color(0xFFFFEBEE) // Красный фон для ошибки
                                            else Color.Transparent
                                        }
                                        else -> {
                                            if (isSelected) Color(0xFFEDE7F6) else Color.Transparent
                                        }
                                    }

                                    val textColor = when {
                                        isChecked -> {
                                            if (isThisStressed) Color(0xFF2E7D32)
                                            else if (isSelected) Color(0xFFC62828)
                                            else Color.DarkGray
                                        }
                                        else -> {
                                            if (isSelected) Color(0xFF6200EE) else Color(0xFF383838)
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
                                            text = if (isSelected || (isChecked && isThisStressed)) char.toString().uppercase() else char.toString().lowercase(),
                                            fontSize = if (isSelected || (isChecked && isThisStressed)) selectedAdaptiveSize else adaptiveFontSize,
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
                            val resultColor = if (isCorrect) Color(0xFF2E7D32) else Color(0xFFC62828)
                            val resultText = if (isCorrect) "Правильно! ${currentCard.rate}" else "Неверно ${currentCard.rate}"


                            Text(
                                text = resultText,
                                fontSize = 15.sp,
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
                                    if (currentCard.ruleTitle == "Запоминалка"){
                                        Text(if (showRule) "Скрыть запоминалку" else "Посмотреть запоминалку")
                                    }
                                    else {Text(if (showRule) "Скрыть правило" else "Посмотреть правило")}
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
                                    Text(text = currentCard.ruleTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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

            // Нижняя кнопка управления
            Button(
                onClick = {
                    if (!isChecked) {
                        if (selectedVowelIndex != null) {
                            isCorrect = (selectedVowelIndex == currentCard.stressedIndex)
                            isChecked = true

                            val newRate = if (isCorrect) {
                                round(currentCard.rate * 0.95 * 10000) / 10000.0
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
                                    sharedPreferences.edit().putInt("max_streak_accents", maxStreak).apply()
                                }
                            } else {
                                currentStreak = 0
                            }
                        }
                    } else {
                        currentIndex = pickNextWordIndex(wordsList, currentIndex)
                        selectedVowelIndex = null
                        isChecked = false
                        showRule = false

                    }
                },
                enabled = isChecked || selectedVowelIndex != null,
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

private fun pickNextWordIndex(words: List<AccentCard>, excludeIndex: Int = -1): Int {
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