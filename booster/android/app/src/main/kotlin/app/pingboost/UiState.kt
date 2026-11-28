package app.pingboost

import app.pingboost.core.Check
import app.pingboost.core.GameVariant
import app.pingboost.core.ProbeResult
import app.pingboost.core.TabletView
import app.pingboost.core.Verdict
import app.pingboost.data.Server
import app.pingboost.device.ScreenSize

enum class Phase { Idle, Connecting, Connected, Disconnecting }

/** Состояние вкладки «Игра»: проверка готовности телефона к PUBG. */
data class GameState(
    val checks: List<Check> = emptyList(),
    val verdict: Verdict = Verdict.AlmostReady,
    /** Сколько FPS в принципе может показать экран: 60/90/120/144. */
    val fpsCap: Int = 60,
    /** Пакет игры для кнопки «Запустить» или null, если игры нет. */
    val launchPackage: String? = null,
    /** Размер экрана для «планшетного вида» или null, если телефон его не отдаёт. */
    val screen: ScreenSize? = null,
    /** Команды 4:3 для этого экрана или null, если экран уже не вытянутее 4:3. */
    val tablet: TabletView.Plan? = null,
)

data class UiState(
    val servers: List<Server> = emptyList(),
    /** Последние замеры до каждого сервера (ключ: id сервера). */
    val probes: Map<String, ProbeResult> = emptyMap(),
    val probing: Boolean = false,
    val autoMode: Boolean = true,
    val selectedId: String? = null,

    val phase: Phase = Phase.Idle,
    val activeServerId: String? = null,

    // Живые показатели, пока туннель включён.
    val livePingMs: Double? = null,
    val liveLossPercent: Double = 0.0,
    val liveJitterMs: Double = 0.0,
    val history: List<Double?> = emptyList(),
    val rxBytes: Long = 0,
    val txBytes: Long = 0,

    val installedGames: List<GameVariant> = emptyList(),
    val enabledPackages: Set<String> = emptySet(),

    /** Одноразовое сообщение для показа внизу экрана. */
    val message: String? = null,
) {
    val activeServer: Server? get() = servers.firstOrNull { it.id == activeServerId }
    val selectedServer: Server? get() = servers.firstOrNull { it.id == selectedId } ?: servers.firstOrNull()
}
