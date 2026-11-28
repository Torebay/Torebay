package app.pingboost.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SensitivityTest {

    @Test
    fun `ladder for 100 percent`() {
        val ladder = Sensitivity.ladder(100)
        assertEquals(
            listOf(100, 50, 35, 28, 22, 15, 11),
            ladder.map { it.percent },
        )
        assertEquals("Без прицела", ladder.first().scope)
        assertEquals("8×", ladder.last().scope)
    }

    @Test
    fun `ladder is strictly non increasing with scope magnification`() {
        for (base in listOf(20, 60, 100, 130, 300)) {
            val values = Sensitivity.ladder(base).map { it.percent }
            assertEquals(values.sortedDescending(), values, "base=$base")
        }
    }

    @Test
    fun `ladder never goes below one percent`() {
        assertTrue(Sensitivity.ladder(1).all { it.percent >= 1 })
        assertTrue(Sensitivity.ladder(5).all { it.percent >= 1 })
    }

    @Test
    fun `ladder rejects out of range input`() {
        assertFailsWith<IllegalArgumentException> { Sensitivity.ladder(0) }
        assertFailsWith<IllegalArgumentException> { Sensitivity.ladder(401) }
    }

    @Test
    fun `overshoot lowers and undershoot raises by a small step`() {
        assertEquals(92, Sensitivity.adjust(100, AimProblem.Overshoot).newPercent)
        assertEquals(108, Sensitivity.adjust(100, AimProblem.Undershoot).newPercent)
        assertEquals(20, Sensitivity.adjust(22, AimProblem.Overshoot).newPercent) // 8% от 22 это 1,76, округляем до шага 2
        assertEquals(24, Sensitivity.adjust(22, AimProblem.Undershoot).newPercent)
    }

    @Test
    fun `step is at least one point on small values`() {
        assertEquals(9, Sensitivity.adjust(10, AimProblem.Overshoot).newPercent)
        assertEquals(11, Sensitivity.adjust(10, AimProblem.Undershoot).newPercent)
    }

    @Test
    fun `shaky lowers a little and mentions gyroscope`() {
        val a = Sensitivity.adjust(100, AimProblem.Shaky)
        assertEquals(95, a.newPercent)
        assertTrue(a.advice.contains("гироскоп"))
    }

    @Test
    fun `adjust respects bounds`() {
        assertEquals(1, Sensitivity.adjust(1, AimProblem.Overshoot).newPercent)
        assertEquals(400, Sensitivity.adjust(400, AimProblem.Undershoot).newPercent)
        assertFailsWith<IllegalArgumentException> { Sensitivity.adjust(0, AimProblem.Shaky) }
    }

    @Test
    fun `advice mentions old and new value`() {
        val a = Sensitivity.adjust(100, AimProblem.Overshoot)
        assertTrue(a.advice.contains("92") && a.advice.contains("100"))
    }

    // region планшетный вид

    @Test
    fun `tablet view for common tall phones`() {
        val p = assertNotNull(TabletView.plan(1080, 2400))
        assertEquals(1080 to 1440, p.width to p.height)
        assertEquals("adb shell wm size 1080x1440", p.applyCommand)
        assertEquals("adb shell wm size reset", p.resetCommand)

        assertEquals(1440, assertNotNull(TabletView.plan(1080, 2340)).height)
        assertEquals(1440 to 2160, assertNotNull(TabletView.plan(1440, 3200, 3, 2)).let { it.width to it.height })
    }

    @Test
    fun `tablet view keeps orientation of the panel`() {
        val p = assertNotNull(TabletView.plan(2400, 1080))
        assertEquals(1440 to 1080, p.width to p.height)
    }

    @Test
    fun `tablet view height is always even`() {
        assertEquals(0, assertNotNull(TabletView.plan(1081, 2401)).height % 2)
    }

    @Test
    fun `tablet view is null when screen is already square enough`() {
        assertNull(TabletView.plan(1536, 2048))
        assertNull(TabletView.plan(1080, 1440))
        assertNull(TabletView.plan(1080, 1200))
    }

    @Test
    fun `tablet view rejects nonsense`() {
        assertFailsWith<IllegalArgumentException> { TabletView.plan(0, 2400) }
        assertFailsWith<IllegalArgumentException> { TabletView.plan(1080, 2400, 4, 0) }
    }

    // endregion
}
