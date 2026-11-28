package app.pingboost.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pingboost.core.AimProblem
import app.pingboost.core.Sensitivity
import kotlin.math.roundToInt

private const val SLIDER_MAX = 300

/**
 * Помощник по настройке прицеливания: считает чувствительность по прицелам, подсказывает следующий шаг
 * подстройки и даёт план тренировки. Игра при этом не затрагивается, значения вводятся в её настройках руками.
 */
@Composable
fun AimScreen(modifier: Modifier = Modifier) {
    var base by rememberSaveable { mutableIntStateOf(100) }
    var current by rememberSaveable { mutableIntStateOf(30) }
    var problem by rememberSaveable { mutableStateOf(AimProblem.Overshoot) }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text("Прицел", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Настройка и тренировка. Целишься ты сам, помощь в подборе чувствительности.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        AppCard {
            Text("Лесенка чувствительности", fontWeight = FontWeight.SemiBold)
            Text(
                "Чем сильнее увеличение прицела, тем ниже должна быть чувствительность. Выбери значение без прицела, " +
                    "ниже получишь стартовые числа для остальных. Вводи их в «Настройки → Чувствительность» в PUBG.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
            Text("Без прицела: $base%", fontWeight = FontWeight.Medium)
            Slider(
                value = base.toFloat(),
                onValueChange = { base = it.roundToInt() },
                valueRange = 20f..SLIDER_MAX.toFloat(),
            )
            Spacer(Modifier.height(4.dp))
            Sensitivity.ladder(base).forEach {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(it.scope)
                    Text("${it.percent}%", fontWeight = FontWeight.SemiBold, color = Good)
                }
            }
            Text(
                "Это типичная стартовая точка, а не готовый ответ: у каждого свой телефон, экран и хват.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        AppCard {
            Text("Подстройка по ощущениям", fontWeight = FontWeight.SemiBold)
            Text(
                "Возьми прицел, который хочешь подправить, укажи его текущее значение и что не так.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
            Text("Сейчас у прицела: $current%", fontWeight = FontWeight.Medium)
            Slider(
                value = current.toFloat(),
                onValueChange = { current = it.roundToInt() },
                valueRange = 1f..SLIDER_MAX.toFloat(),
            )
            ProblemOption("Перелетаю цель", AimProblem.Overshoot, problem) { problem = it }
            ProblemOption("Не успеваю довернуть", AimProblem.Undershoot, problem) { problem = it }
            ProblemOption("Прицел дрожит, не могу удержать", AimProblem.Shaky, problem) { problem = it }
            val adjustment = Sensitivity.adjust(current, problem)
            Spacer(Modifier.height(10.dp))
            Text("Поставь: ${adjustment.newPercent}%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Good)
            Text(
                adjustment.advice,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        InfoCard(
            "Гироскоп",
            listOf(
                "Настройки → Чувствительность → Гироскоп. Включи его при прицеливании: мелкие подруливания телефоном точнее, чем пальцем. Названия пунктов зависят от версии игры.",
                "Начни с низких значений гироскопа и поднимай по 5–10%. Слишком высокий гироскоп даёт дрожь, а не точность.",
                "Держи телефон двумя руками и опирайся локтями: так дрожь меньше.",
            ),
        )

        InfoCard(
            "Тренировка на 10 минут",
            listOf(
                "«Тренировочная площадка» → мишени на разной дистанции.",
                "3 минуты: неподвижные цели, цель в голову без спешки, важна точность, а не скорость.",
                "3 минуты: движущиеся цели, веди прицел плавно, не дёргай.",
                "2 минуты: стрельба очередью, учись компенсировать отдачу движением вниз.",
                "2 минуты: быстрое переключение между целями.",
                "Делай так каждый день, но настройки не меняй чаще раза в несколько дней: на привыкание уходит 1–2 недели.",
            ),
        )

        InfoCard(
            "Мелочи, которые влияют",
            listOf(
                "Протри экран и убери толстый чехол с краёв: палец должен скользить ровно.",
                "Положение прицела на уровне головы заранее: двигаться придётся меньше.",
                "Играй на той же частоте кадров, на которой тренировался: от FPS зависит ощущение плавности.",
            ),
        )

        AppCard {
            Text(
                "Автонаведения нет: это чит, за него банят аккаунт навсегда. Здесь только подбор чувствительности и тренировка.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ProblemOption(label: String, value: AimProblem, selected: AimProblem, onSelect: (AimProblem) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onSelect(value) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected == value, onClick = { onSelect(value) })
        Text(label)
    }
}
