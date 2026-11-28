package app.pingboost.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import app.pingboost.core.ConnectionType
import app.pingboost.core.DeviceFacts
import app.pingboost.core.NetworkFacts

/** Размер экрана: родной (`physical`) и тот, который включён сейчас (`current`, отличается после `wm size`). */
data class ScreenSize(val physicalWidth: Int, val physicalHeight: Int, val currentWidth: Int, val currentHeight: Int) {
    val overrideActive: Boolean
        get() = physicalWidth != currentWidth || physicalHeight != currentHeight
}

/** Читает состояние телефона, от которого зависят FPS и задержка. Ничего не меняет. */
object DeviceReader {

    fun read(context: Context, gameInstalled: Boolean): DeviceFacts {
        val app = context.applicationContext

        val displays = app.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display: Display? = displays.getDisplay(Display.DEFAULT_DISPLAY)
        val currentHz = display?.refreshRate ?: 60f
        val maxHz = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: currentHz

        val power = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) power.currentThermalStatus else null

        val battery = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else null
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val activity = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also { activity.getMemoryInfo(it) }

        return DeviceFacts(
            maxRefreshHz = maxHz,
            currentRefreshHz = currentHz,
            thermalStatus = thermal,
            powerSave = power.isPowerSaveMode,
            batteryPercent = percent,
            charging = charging,
            availRamMb = memory.availMem / MB,
            totalRamMb = memory.totalMem / MB,
            network = readNetwork(app),
            gameInstalled = gameInstalled,
        )
    }

    /**
     * Тип подключения, частота и сигнал Wi-Fi, чужой VPN. Туннель самого PingBoost пускает через себя только игру,
     * поэтому на «активную сеть» приложения он не влияет, и TRANSPORT_VPN означает именно посторонний VPN.
     */
    @Suppress("DEPRECATION")
    private fun readNetwork(app: Context): NetworkFacts {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true

        var frequency: Int? = null
        var rssi: Int? = null
        try {
            val wifi = app.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val info = wifi.connectionInfo
            if (info != null && info.frequency > 0) {
                frequency = info.frequency
                rssi = info.rssi.takeIf { it > INVALID_RSSI }
            }
        } catch (_: SecurityException) {
            // Нет доступа к данным Wi-Fi: просто не показываем частоту и сигнал.
        }

        val type = when {
            caps == null || !hasInternet -> ConnectionType.None
            frequency != null -> ConnectionType.Wifi
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.Cellular
            else -> ConnectionType.Other
        }
        return NetworkFacts(type, frequency, rssi, otherVpnActive = vpn)
    }

    /** Размеры экрана для расчёта команд «планшетного вида». null, если телефон их не отдаёт. */
    @Suppress("DEPRECATION")
    fun screenSize(context: Context): ScreenSize? {
        val displays = context.applicationContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displays.getDisplay(Display.DEFAULT_DISPLAY) ?: return null
        val mode = display.mode
        val current = Point().also { display.getRealSize(it) }
        // В вертикальном положении ширина меньше высоты; приводим обе пары к этому виду.
        val physical = mode.physicalWidth to mode.physicalHeight
        val (pw, ph) = physical.let { (w, h) -> minOf(w, h) to maxOf(w, h) }
        val (cw, ch) = minOf(current.x, current.y) to maxOf(current.x, current.y)
        if (pw <= 0 || ph <= 0) return null
        return ScreenSize(pw, ph, cw, ch)
    }

    private const val MB = 1024L * 1024L
    private const val INVALID_RSSI = -127
}
