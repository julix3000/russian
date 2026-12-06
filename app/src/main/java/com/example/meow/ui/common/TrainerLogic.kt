package com.example.meow.ui.common

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.meow.ui.common.TrainerColors
import kotlin.math.min
import kotlin.math.round
import kotlin.random.Random

object TrainerColors {
    val Primary = Color(0xFF6200EE)
    val Correct = Color(0xFF2E7D32)
    val Wrong = Color(0xFFC62828)
}


fun calcNewRate(rate: Double, isCorrect: Boolean): Double =
    if (isCorrect) {
        round(rate * 0.9 * 10000) / 10000.0
    } else {
        round(min(1.0, rate * 1.2) * 10000) / 10000.0
    }

fun SharedPreferences.loadRateOrNull(word: String): Double? {
    val savedRate = getFloat("rate_$word", -1f)
    return if (savedRate != -1f) savedRate.toDouble() else null
}

fun SharedPreferences.saveRate(word: String, rate: Double) {
    edit().putFloat("rate_$word", rate.toFloat()).apply()
}




// Empty screen
@Composable
fun EmptyState(text: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = text, color = Color.Gray)
        }
    }
}

data class AnsweredEntry<T>(val cardIndex: Int, val answer: T)
@Composable
fun TrainerScreen(
    currentIndex: Int,
    total: Int,
    currentStreak: Int,
    maxStreak: Int,
    onBack: () -> Unit,
    hint: String,
    isChecked: Boolean,
    canSubmit: Boolean,
    onActionClick: () -> Unit,

    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,

    cardContent: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // word
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "Подряд: $currentStreak",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TrainerColors.Primary
                    )
                    Text(
                        text = "Рекорд: $maxStreak",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Text(text = "Выход", color = TrainerColors.Primary)
                }
            }


            // Main card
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
                            text = hint,
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        cardContent()
                    }
                }
            }

            // aply and < >  buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavButton("<", canPrev, onPrev)

                Button(
                    onClick = onActionClick,
                    enabled = isChecked || canSubmit,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrainerColors.Primary,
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

                NavButton(">", canNext, onNext)
            }
        }
    }
}


 // Блок Правильно/Нет, rules button
@Composable
fun CheckedResult(
    isCorrect: Boolean,
    rate: Double,
    ruleTitle: String,
    ruleExplanation: String,
    showRule: Boolean,
    onToggleRule: () -> Unit,
    resultFontSize: TextUnit = 16.sp,
    ruleNoun: String = "правило",
    showResult: Boolean = true
) {

    if (ruleTitle != "") {
        OutlinedButton(
            onClick = onToggleRule,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(if (showRule) "Скрыть $ruleNoun" else "Посмотреть $ruleNoun")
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
                text = ruleTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (ruleExplanation != "") {
                val annotatedExplanation = buildAnnotatedString {
                    val index = ruleExplanation.indexOf("исключен", ignoreCase = true)
                    if (index != -1) {
                        append(ruleExplanation.substring(0, index))
                        withStyle(
                            style = SpanStyle(
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        ) {
                            append(ruleExplanation.substring(index))
                        }
                    } else {
                        append(ruleExplanation)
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
     if (showResult) {
         val resultColor = if (isCorrect) TrainerColors.Correct else TrainerColors.Wrong
         val resultText = if (isCorrect) "Правильно! $rate" else "Неверно $rate"

         Text(
             text = resultText,
             fontSize = resultFontSize,
             fontWeight = FontWeight.Bold,
             color = resultColor,
             textAlign = TextAlign.Center
         )
         Spacer(modifier = Modifier.height(16.dp))
     }
}

@Composable
private fun NavButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(width = 48.dp, height = 56.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TrainerColors.Primary,
            contentColor = Color.White,
            disabledContainerColor = Color(0xFFEDE7F6),
            disabledContentColor = Color(0xFFB39DDB)
        )
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}