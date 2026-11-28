package app.pingboost.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReadinessTest {
    private val goodWifi = NetworkFacts(
        type = ConnectionType.Wifi,
        wifiFrequencyMhz = 5180,
        wifiRssiDbm = -52,
        otherVpnActive = false,
    )

    private val good = DeviceFacts(
        maxRefreshHz = 120f,
        currentRefreshHz = 120f,
        thermalStatus = 0,
        powerSave = false,
        batteryPercent = 80,
        charging = false,
        availRamMb = 3000,
        totalRamMb = 8000,
        network = goodWifi,
        gameInstalled = true,
    )

    private fun Readiness.levelOf(f: DeviceFacts, titlePart: String): Level =
        checks(f).first { it.title.contains(titlePart, ignoreCase = true) }.level

    @Test
    fun `fully prepared phone is ready`() {
        val checks = Readiness.checks(good)
        assertTrue(checks.all { it.level == Level.Ok }, checks.toString())
        assertEquals(Verdict.Ready, Readiness.verdict(checks))
    }

    @Test
    fun `fps cap follows display`() {
        assertEquals(144, Readiness.fpsCap(144f))
        assertEquals(144, Readiness.fpsCap(143.99f)) // 143.99 Гц, как отдают некоторые панели
        assertEquals(120, Readiness.fpsCap(120f))
        assertEquals(120, Readiness.fpsCap(119.9f))
        assertEquals(90, Readiness.fpsCap(90f))
        assertEquals(60, Readiness.fpsCap(60f))
        assertEquals(60, Readiness.fpsCap(75f)) // игра такого потолка не предлагает
    }

    @Test
    fun `60 Hz screen is a warning and says so`() {
        val c = Readiness.checks(good.copy(maxRefreshHz = 60f, currentRefreshHz = 60f))
            .first { it.title.contains("60 Гц") }
        assertEquals(Level.Warn, c.level)
    }

    @Test
    fun `90 Hz screen never promises 120`() {
        val c = Readiness.checks(good.copy(maxRefreshHz = 90f)).first { it.title.contains("Экран") }
        assertEquals(Level.Ok, c.level)
        assertTrue(c.detail.contains("120 и 144 на этом экране невозможны"))
    }

    @Test
    fun `thermal states`() {
        assertEquals(Level.Ok, Readiness.levelOf(good.copy(thermalStatus = 1), "Температура"))
        assertEquals(Level.Warn, Readiness.levelOf(good.copy(thermalStatus = 2), "нагрет"))
        assertEquals(Level.Bad, Readiness.levelOf(good.copy(thermalStatus = 3), "перегрет"))
        assertEquals(Level.Bad, Readiness.levelOf(good.copy(thermalStatus = 5), "перегрет"))
    }

    @Test
    fun `unknown thermal status adds no check`() {
        val titles = Readiness.checks(good.copy(thermalStatus = null)).map { it.title }
        assertTrue(titles.none { it.contains("Температура") || it.contains("нагрет") || it.contains("перегрет") })
    }

    @Test
    fun `power save is bad`() {
        assertEquals(Level.Bad, Readiness.levelOf(good.copy(powerSave = true), "энергосбережение"))
    }

    @Test
    fun `low battery only matters when not charging`() {
        assertEquals(Level.Warn, Readiness.levelOf(good.copy(batteryPercent = 10, charging = false), "Заряд"))
        assertEquals(Level.Ok, Readiness.levelOf(good.copy(batteryPercent = 10, charging = true), "Заряд"))
        assertEquals(Level.Ok, Readiness.levelOf(good.copy(batteryPercent = 50), "Заряд"))
    }

    @Test
    fun `unknown battery adds no check`() {
        assertTrue(Readiness.checks(good.copy(batteryPercent = null)).none { it.title.startsWith("Заряд") })
    }

    @Test
    fun `memory thresholds`() {
        assertEquals(Level.Bad, Readiness.levelOf(good.copy(availRamMb = 500), "памяти"))
        assertEquals(Level.Warn, Readiness.levelOf(good.copy(availRamMb = 900), "Свободно"))
        assertEquals(Level.Ok, Readiness.levelOf(good.copy(availRamMb = 1200), "Свободно"))
    }

    @Test
    fun `game missing is bad`() {
        assertEquals(Level.Bad, Readiness.levelOf(good.copy(gameInstalled = false), "PUBG"))
    }

    @Test
    fun `verdict takes the worst level`() {
        assertEquals(Verdict.AlmostReady, Readiness.verdict(Readiness.checks(good.copy(thermalStatus = 2))))
        assertEquals(Verdict.Problems, Readiness.verdict(Readiness.checks(good.copy(thermalStatus = 2, powerSave = true))))
    }

    // region сеть

    private fun wifi(freq: Int?, rssi: Int?, vpn: Boolean = false) =
        good.copy(network = NetworkFacts(ConnectionType.Wifi, freq, rssi, vpn))

    private fun wifiCheck(f: DeviceFacts) = Readiness.checks(f).first { it.title.startsWith("Wi-Fi") }

    @Test
    fun `5 GHz with strong signal is fine`() {
        val c = wifiCheck(wifi(5180, -50))
        assertEquals(Level.Ok, c.level)
        assertTrue(c.title.contains("5 ГГц") && c.title.contains("-50"))
    }

    @Test
    fun `2_4 GHz wifi warns and suggests 5 GHz`() {
        val c = wifiCheck(wifi(2437, -50))
        assertEquals(Level.Warn, c.level)
        assertTrue(c.title.contains("2,4 ГГц"))
        assertTrue(c.detail.contains("5 ГГц"))
    }

    @Test
    fun `6 GHz is recognised`() {
        assertTrue(wifiCheck(wifi(6115, -55)).title.contains("6 ГГц"))
    }

    @Test
    fun `wifi signal thresholds`() {
        assertEquals(Level.Ok, wifiCheck(wifi(5180, -67)).level)
        assertEquals(Level.Warn, wifiCheck(wifi(5180, -68)).level)
        assertEquals(Level.Warn, wifiCheck(wifi(5180, -75)).level)
        assertEquals(Level.Bad, wifiCheck(wifi(5180, -76)).level)
    }

    @Test
    fun `weak signal on 2_4 GHz reports both problems at worst level`() {
        val c = wifiCheck(wifi(2412, -80))
        assertEquals(Level.Bad, c.level)
        assertTrue(c.detail.contains("2,4 ГГц") && c.detail.contains("Сигнал слабый"))
    }

    @Test
    fun `wifi without frequency or rssi still reports without crashing`() {
        val c = wifiCheck(wifi(null, null))
        assertEquals("Wi-Fi", c.title)
        assertEquals(Level.Ok, c.level)
    }

    @Test
    fun `no internet is bad`() {
        val f = good.copy(network = NetworkFacts(ConnectionType.None, null, null, false))
        assertEquals(Level.Bad, Readiness.levelOf(f, "Нет интернета"))
    }

    @Test
    fun `cellular is informational not a warning`() {
        val f = good.copy(network = NetworkFacts(ConnectionType.Cellular, null, null, false))
        assertEquals(Level.Ok, Readiness.levelOf(f, "Мобильный"))
    }

    @Test
    fun `other vpn is a warning even on good wifi`() {
        val f = wifi(5180, -50, vpn = true)
        assertEquals(Level.Warn, Readiness.levelOf(f, "VPN"))
        assertEquals(Verdict.AlmostReady, Readiness.verdict(Readiness.checks(f)))
    }

    @Test
    fun `unknown connection type adds no network row`() {
        val f = good.copy(network = NetworkFacts(ConnectionType.Other, null, null, false))
        val titles = Readiness.checks(f).map { it.title }
        assertTrue(titles.none { it.startsWith("Wi-Fi") || it.contains("интернет") || it.contains("VPN") })
    }

    // endregion
}
