package com.schoolmate.app.ui.quarter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.schoolmate.app.domain.QuarterGrade
import com.schoolmate.app.ui.components.SchoolCard
import com.schoolmate.app.ui.components.ScreenTitle

/** Одноразовый калькулятор: оценки хранятся только на экране (переживают поворот, но не закрытие приложения). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuarterScreen() {
    // Оценки как строка цифр, например "53454" — безопасно для сохранения состояния.
    var digits by rememberSaveable { mutableStateOf("") }
    val grades = digits.map { it - '0' }
    val result = QuarterGrade.calculate(grades)

    Column(Modifier.verticalScroll(rememberScrollState())) {
        ScreenTitle("Четвертная оценка", "Введите оценки — получите итоговую")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

            SchoolCard(containerColor = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.animateContentSize()) {
                if (result == null) {
                    Text(
                        "Нажимайте на оценки ниже, чтобы добавить их",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    Text(
                        "Четвертная оценка",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    AnimatedContent(
                        targetState = result.grade,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.7f)) togetherWith fadeOut() },
                        label = "quarterGrade",
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { g ->
                        Text(
                            g.toString(),
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        "Среднее: ${result.averageText}  (${result.sum} ÷ ${result.count})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            SchoolCard {
                Text("Добавить оценку", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuarterGrade.ALLOWED.forEach { g ->
                        FilledTonalButton(
                            onClick = { if (digits.length < MAX_GRADES) digits += g.toString() },
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) { Text(g.toString(), style = MaterialTheme.typography.titleLarge) }
                    }
                }
            }

            if (grades.isNotEmpty()) {
                SchoolCard(modifier = Modifier.animateContentSize()) {
                    Text("Ваши оценки (${grades.size})", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Нажмите на оценку, чтобы убрать её",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        grades.forEachIndexed { index, g ->
                            InputChip(
                                selected = false,
                                onClick = { digits = digits.removeRange(index, index + 1) },
                                label = { Text(g.toString(), style = MaterialTheme.typography.titleMedium) },
                                trailingIcon = { Icon(Icons.Rounded.Close, "Убрать", Modifier.padding(0.dp)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { digits = digits.dropLast(1) }) {
                            Icon(Icons.Rounded.Backspace, null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Последнюю")
                        }
                        Button(onClick = { digits = "" }) {
                            Icon(Icons.Rounded.DeleteSweep, null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Очистить")
                        }
                    }
                }
            }

            Text(
                "Правило: оценки складываются и делятся на их количество. Результат от x,5 и выше округляется вверх, ниже x,5 — вниз.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}

private const val MAX_GRADES = 60
