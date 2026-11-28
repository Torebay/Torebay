package app.pingboost.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pingboost.GameState
import app.pingboost.core.Check as DeviceCheck
import app.pingboost.core.Level
import app.pingboost.core.Verdict

@Composable
fun GameScreen(
    game: GameState,
    onPlay: () -> Unit,
    onCopy: (String) -> Unit,
    onOpenDeveloper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text("Игра", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Что мешает FPS и добавляет задержку на этом телефоне",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        VerdictCard(game, onPlay)

        AppCard {
            Text("Проверка телефона и сети", fontWeight = FontWeight.SemiBold)
            Text(
                "Данные снимаются с телефона прямо сейчас и обновляются сами.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            game.checks.forEachIndexed { i, check ->
                if (i > 0) Spacer(Modifier.height(10.dp))
                CheckRow(check)
            }
        }

        TabletViewCard(game, onCopy, onOpenDeveloper)

        InfoCard(
            "Настройки FPS в PUBG Mobile",
            listOf(
                "Настройки → Графика. Качество поставь «Плавная»: именно на ней обычно открываются самые высокие частоты кадров.",
                "Частота кадров: выбери максимальную из доступных. Если нужного значения (120 или 144) в списке нет, игра не поддерживает твою модель. Это ограничение игры, его нельзя обойти.",
                "По желанию отключи тени и сглаживание: добавляет кадров на слабых телефонах.",
                "После смены графики перезапусти игру.",
                "У Vivo и iQOO есть игровой режим оболочки («Игровой куб», «Ультра игровой режим» или «Режим монстра», название зависит от модели). Включи в нём высокую производительность.",
                "Не играй с зарядкой и толстым чехлом: перегрев режет FPS сильнее любых настроек.",
            ),
        )

        InfoCard(
            "Меньше задержки",
            listOf(
                "Wi-Fi 5 ГГц и сигнал ближе к роутеру дают заметно меньше скачков пинга, чем 2,4 ГГц и соседняя комната.",
                "Выключи посторонний VPN и тяжёлые загрузки на других устройствах в сети на время матча.",
                "Вкладка «Пинг» (если есть свои серверы) направляет трафик игры по лучшему маршруту.",
                "Задержка касания зависит от телефона: включи в игровом режиме оболочки приоритет производительности и не играй при перегреве.",
            ),
        )

        InfoCard(
            "iPad",
            listOf(
                "На iPad это приложение не установить: Apple требует Mac и платный аккаунт разработчика.",
                "Используй те же настройки внутри игры. На iPad с экраном 120 Гц в списке частот кадров должно быть 120. Если его нет, этот iPad или версия игры его не поддерживают.",
            ),
        )

        AppCard {
            Text("Чего приложение не делает", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "• Не поднимает FPS выше предела экрана и процессора. Его задают телефон и игра.\n" +
                    "• Не «чистит память» кнопкой: на Android это почти не добавляет кадров.\n" +
                    "• Не наводит прицел и не помогает попадать в голову: это чит, за него банят аккаунт навсегда.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun VerdictCard(game: GameState, onPlay: () -> Unit) {
    val (title, color) = when (game.verdict) {
        Verdict.Ready -> "Телефон готов к игре" to Good
        Verdict.AlmostReady -> "Почти готово" to Warn
        Verdict.Problems -> "Есть проблемы, которые ухудшат игру" to Bad
    }
    AppCard {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
        Text(
            "Экран позволяет до ${game.fpsCap} FPS",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        Button(onClick = onPlay, enabled = game.launchPackage != null, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (game.launchPackage != null) "Запустить PUBG Mobile" else "PUBG Mobile не найден")
        }
    }
}

@Composable
private fun TabletViewCard(game: GameState, onCopy: (String) -> Unit, onOpenDeveloper: () -> Unit) {
    AppCard {
        Text("iPad-вид: экран 4:3 на телефоне", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "На планшете PUBG показывает формат 4:3: по вертикали видно больше, интерфейс крупнее. " +
                "Телефон сам формат не меняет, это делается командой adb с ноутбука по USB. Ниже команды, посчитанные под твой экран.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(10.dp))

        val screen = game.screen
        val plan = game.tablet
        when {
            screen == null -> Text("Не удалось узнать размер экрана.", color = Warn)
            plan == null -> Text(
                "Экран ${screen.physicalWidth}×${screen.physicalHeight} уже не вытянутее 4:3, менять нечего.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                Text("Экран телефона: ${screen.physicalWidth}×${screen.physicalHeight}", fontWeight = FontWeight.Medium)
                if (screen.overrideActive) {
                    Text(
                        "Сейчас включён размер ${screen.currentWidth}×${screen.currentHeight}. Чтобы вернуть, используй команду сброса.",
                        color = Warn,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(6.dp))
                CommandRow("Включить 4:3", plan.applyCommand, onCopy)
                CommandRow("Вернуть как было", plan.resetCommand, onCopy)
            }
        }

        Spacer(Modifier.height(10.dp))
        listOf(
            "1. Нажми кнопку ниже и включи «Отладку по USB» (если нет меню, 7 раз нажми «Номер сборки» в «О телефоне»).",
            "2. Подключи телефон кабелем к ноутбуку и разреши отладку.",
            "3. На ноутбуке самое простое: python tablet_view.py on (скрипт сам найдёт adb из Android Studio). " +
                "Или вставь команду выше в PowerShell из папки platform-tools (там перед adb ставь .\\ ).",
            "4. Полностью закрой PUBG и запусти заново.",
        ).forEach {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
        }
        Text(
            "Картинка станет меньше: по бокам или снизу появятся чёрные полосы. Если картинка растянута или тач странный, " +
                "сразу верни как было. Это не функция игры; случаев бана за смену формата экрана я не знаю, но гарантий нет.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenDeveloper, modifier = Modifier.fillMaxWidth()) {
            Text("Открыть «Для разработчиков»")
        }
    }
}

@Composable
private fun CommandRow(label: String, command: String, onCopy: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                command,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onCopy(command) }) { Text("Копировать") }
        }
    }
}

@Composable
private fun CheckRow(check: DeviceCheck) {
    val color: Color = when (check.level) {
        Level.Ok -> Good
        Level.Warn -> Warn
        Level.Bad -> Bad
    }
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            if (check.level == Level.Ok) Icons.Default.Check else Icons.Default.Warning,
            contentDescription = null,
            tint = color,
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(check.title, fontWeight = FontWeight.Medium)
            Text(
                check.detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun InfoCard(title: String, points: List<String>) {
    AppCard {
        Text(title, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        points.forEachIndexed { i, text ->
            if (i > 0) Spacer(Modifier.height(6.dp))
            Row {
                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
