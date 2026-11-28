package vn.spenairmouse.dex

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.Display

internal object SessionState {
    var backend = "Chưa tạo chuột hệ thống"
    var pen = "Chưa kết nối S Pen"
    var routing = "Chưa có chuột để định tuyến"
    var watchingPen = false
    var autoPenStatus = "Chưa bật theo dõi khe S Pen."
    var running = false
    var mouseId: Int? = null
    var pointerScale = 1f
    var scroll = false
    var dragging = false
    var calibrating = false
    var calibration = "Chưa hiệu chỉnh"
    var penPowerMode = PenPowerMode.ACTIVE
    var displayInches: Float? = null
    private val visibleWindows = mutableSetOf<Activity>()

    fun visibility(window: Activity, visible: Boolean) {
        if (visible) visibleWindows.add(window) else visibleWindows.remove(window)
    }

    fun visibleActivity(): Activity? =
        visibleWindows.lastOrNull { !it.isFinishing && !it.isDestroyed }

    fun log(message: String) {
        Log.i("SpenAirMouse", message)
    }

}

internal fun Context.visibleDisplays(): List<Display> =
    getSystemService(DisplayManager::class.java).displays
        .filter { it.isValid }
        .sortedBy { it.displayId }

internal fun Context.desktopDisplay(): Display? {
    val external = visibleDisplays().filter { it.displayId != Display.DEFAULT_DISPLAY }
    return external.firstOrNull {
        it.name.contains("DeX", ignoreCase = true) || it.name.contains("desktop", ignoreCase = true)
    } ?: external.filter { it.flags and Display.FLAG_PRESENTATION != 0 }.singleOrNull()
}
