package app.pingboost.core

import kotlin.math.roundToInt

data class ScopeSensitivity(val scope: String, val percent: Int)

enum class AimProblem { Overshoot, Undershoot, Shaky }

data class Adjustment(val newPercent: Int, val advice: String)

/**
 * Помощник по настройке чувствительности. Он ничего не делает в игре, только считает числа,
 * которые ты вводишь в настройках PUBG руками.
 */
object Sensitivity {
    const val MIN_PERCENT = 1
    const val MAX_PERCENT = 400

    /** Типичная «лесенка»: доли от чувствительности без прицела. Стартовая точка, а не истина. */
    private val ladderRatios = listOf(
        "Без прицела" to 1.00,
        "Красная точка / голограмма" to 0.50,
        "2×" to 0.35,
        "3×" to 0.28,
        "4×" to 0.22,
        "6×" to 0.15,
        "8×" to 0.11,
    )

    /** Значения для каждого прицела по чувствительности без прицела [basePercent]. */
    fun ladder(basePercent: Int): List<ScopeSensitivity> {
        require(basePercent in MIN_PERCENT..MAX_PERCENT) { "Чувствительность должна быть от $MIN_PERCENT до $MAX_PERCENT" }
        return ladderRatios.map { (scope, ratio) ->
            ScopeSensitivity(scope, maxOf(MIN_PERCENT, (basePercent * ratio).roundToInt()))
        }
    }

    /**
     * Следующий шаг подстройки для прицела с текущим значением [current].
     * Шаг небольшой (8% от значения, не меньше 1), чтобы не сбивать привыкание.
     */
    fun adjust(current: Int, problem: AimProblem): Adjustment {
        require(current in MIN_PERCENT..MAX_PERCENT) { "Чувствительность должна быть от $MIN_PERCENT до $MAX_PERCENT" }
        return when (problem) {
            AimProblem.Overshoot -> {
                val next = (current - step(current, 0.08)).coerceAtLeast(MIN_PERCENT)
                Adjustment(next, "Перелетаешь цель: поставь $next (было $current). Проверь на мишенях 5 минут, потом решай, нужен ли ещё шаг.")
            }
            AimProblem.Undershoot -> {
                val next = (current + step(current, 0.08)).coerceAtMost(MAX_PERCENT)
                Adjustment(next, "Не успеваешь довернуть: поставь $next (было $current). Если станет перелётом, вернись на половину шага.")
            }
            AimProblem.Shaky -> {
                val next = (current - step(current, 0.05)).coerceAtLeast(MIN_PERCENT)
                Adjustment(
                    next,
                    "Прицел дрожит: поставь $next (было $current), а гироскоп в этом прицеле сделай немного ниже. " +
                        "Держи телефон двумя руками, облокоти локти.",
                )
            }
        }
    }

    private fun step(current: Int, share: Double): Int = maxOf(1, (current * share).roundToInt())
}

/** Расчёт команд для «планшетного вида»: экран телефона в формате 4:3 через adb. */
object TabletView {
    data class Plan(val width: Int, val height: Int, val applyCommand: String, val resetCommand: String)

    /**
     * План для экрана [physicalWidth] x [physicalHeight] или null, если экран уже не вытянутее формата.
     * Короткая сторона остаётся родной, длинная укорачивается до чётного числа пикселей.
     */
    fun plan(physicalWidth: Int, physicalHeight: Int, ratioWidth: Int = 4, ratioHeight: Int = 3): Plan? {
        require(physicalWidth > 0 && physicalHeight > 0 && ratioWidth > 0 && ratioHeight > 0)
        val short = minOf(physicalWidth, physicalHeight)
        val long = maxOf(physicalWidth, physicalHeight)
        val hi = maxOf(ratioWidth, ratioHeight)
        val lo = minOf(ratioWidth, ratioHeight)
        var want = (short.toLong() * hi + lo / 2) / lo
        want -= want % 2
        if (want >= long) return null
        val (w, h) = if (physicalWidth <= physicalHeight) short to want.toInt() else want.toInt() to short
        return Plan(w, h, "adb shell wm size ${w}x$h", "adb shell wm size reset")
    }
}
