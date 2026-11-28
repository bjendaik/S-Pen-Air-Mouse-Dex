package vn.spenairmouse.dex

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import rikka.shizuku.Shizuku

class MainActivity : PanelActivity() {
    private val main = Handler(Looper.getMainLooper())
    private lateinit var settings: MouseSettings
    private lateinit var start: Button
    private lateinit var reconnectPen: Button
    private lateinit var backend: Spinner
    private lateinit var scrollMode: Switch
    private lateinit var autoPen: Switch
    private lateinit var autoPenStatus: TextView
    private lateinit var center: Button
    private lateinit var angle: Button
    private lateinit var shizukuStatus: TextView
    private lateinit var backendStatus: TextView
    private lateinit var penStatus: TextView
    private lateinit var calibration: TextView
    private lateinit var displayStatus: TextView
    private var rendering = false
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { request, result ->
        if (request == SHIZUKU_REQUEST) main.post {
            SessionState.log(if (result == PackageManager.PERMISSION_GRANTED) "Đã cấp quyền Shizuku." else "Quyền Shizuku chưa được cấp.")
            if (::start.isInitialized) renderState()
        }
    }
    private val refresh = object : Runnable {
        override fun run() {
            renderState()
            main.postDelayed(this, 650)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = MouseSettings(this)
        val content = scrollingPage()
        val hero = horizontal()
        hero.gravity = Gravity.CENTER_VERTICAL
        val icon = ImageView(this).apply { setImageResource(R.drawable.ic_pointer) }
        hero.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginEnd = dp(14) })
        val title = column()
        title.addView(label(getString(R.string.app_name), 26, true))
        title.addView(label("Chuột không dây cho Galaxy và DeX", 14, muted = true))
        hero.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(hero, item(bottom = 18))

        val session = card(content, "Phiên điều khiển")
        val statusBlock = column().apply {
            background = rounded(R.color.accent_panel, 14)
            setPadding(dp(13), dp(11), dp(13), dp(11))
        }
        shizukuStatus = label("", 14)
        penStatus = label("", 14)
        backendStatus = label("", 15, true)
        statusBlock.addView(backendStatus)
        statusBlock.addView(shizukuStatus, item(top = 4))
        statusBlock.addView(penStatus, item(top = 4))
        session.addView(statusBlock, item(top = 10, bottom = 9))
        session.addView(label("Cơ chế chuột", 14, true))
        backend = spinner(Backend.entries.map { it.title })
        backend.contentDescription = "Cơ chế chuột"
        backend.setSelection(Backend.entries.getOrNull(settings.prefs.getInt("backend", 0))?.ordinal ?: 0)
        session.addView(backend, item(bottom = 4))
        start = action("Bắt đầu phiên", primary = true) {
            if (SessionState.running) MouseSessionService.instance?.stopActiveSession()
            else prepareSession()
        }
        session.addView(start, item(top = 4))
        autoPen = toggle("Tự chạy khi rút S Pen, dừng khi cắm", settings.autoPenSession) { enabled ->
            if (!rendering) {
                settings.prefs.edit().putBoolean("autoPenSession", enabled).apply()
                if (enabled) prepareSession(automatic = true)
                renderState()
            }
        }
        session.addView(autoPen, item(top = 6))
        autoPenStatus = label("", 14, muted = true)
        session.addView(autoPenStatus, item(top = 4))
        reconnectPen = action("Kết nối lại S Pen") { MouseSessionService.instance?.reconnectPen() }
        session.addView(reconnectPen, item(top = 8))
        session.addView(action("Thiết lập quyền Shizuku") { grantShizuku() }, item(top = 8))
        scrollMode = toggle("Cuộn và điều hướng", false) {
            if (!rendering) MouseSessionService.instance?.setScroll(it)
        }
        session.addView(scrollMode, item(top = 6))
        session.addView(label(
            "Bấm nhanh để nhấp trái. Bấm một lần rồi bấm lần hai và giữ để nhấp phải. " +
                "Giữ yên nút để giữ chuột trái, thả nút để nhả. Rê bút để di chuyển con trỏ. " +
                "Trong chế độ cuộn, giữ nút rồi rê dọc để cuộn hoặc quét ngang để Back/Next.",
            14, muted = true
        ), item(top = 5))

        val controls = card(content, "Điều chỉnh chuyển động")
        slider(controls, "Độ nhạy", "sensitivity", 30, 250, 100, "%")
        slider(controls, "Làm mượt", "smoothing", 0, 85, 33, "%")
        slider(controls, "Vùng chống rung", "deadZone", 0, 60, 8, "/1000")
        controls.addView(toggle("Đảo trục ngang", settings.invertX) {
            settings.prefs.edit().putBoolean("invertX", it).apply()
        })
        controls.addView(toggle("Đảo trục dọc", settings.invertY) {
            settings.prefs.edit().putBoolean("invertY", it).apply()
        })
        calibration = label("", 14, muted = true)
        controls.addView(calibration, item(top = 5))
        center = action("Hiệu chỉnh tâm") { MouseSessionService.instance?.calibrate() }
        controls.addView(center, item(top = 8))
        angle = action("Hiệu chỉnh góc 90°") { MouseSessionService.instance?.calibrateAngle() }
        controls.addView(angle, item(top = 6))
        controls.addView(action("Khôi phục hiệu chỉnh mặc định") {
            val service = MouseSessionService.instance
            if (service == null) {
                settings.center(0f, 0f)
                settings.prefs.edit().remove("sweep90").apply()
                SessionState.calibration = "Đã khôi phục hiệu chỉnh mặc định."
            } else service.resetCalibration()
            renderState()
        }, item(top = 6))

        val desktop = card(content, "Màn hình và pin")
        desktop.addView(toggle("Ưu tiên màn hình DeX", settings.preferDex) {
            settings.prefs.edit().putBoolean("preferDex", it).apply()
        })
        desktop.addView(toggle("Tiết kiệm pin khi không dùng bút", settings.powerSaving) {
            settings.prefs.edit().putBoolean("powerSaving", it).apply()
        })
        desktop.addView(label("Chờ nhẹ sau 3 giây. Chờ sâu sau 15 giây.", 14, muted = true), item(top = 4))
        displayStatus = label("", 14)
        desktop.addView(displayStatus, item(top = 4))

        Shizuku.addRequestPermissionResultListener(permissionResult)
        renderState()
    }

    override fun onStart() {
        super.onStart()
        main.post(refresh)
        if (settings.autoPenSession && SpenSource.packaged() && !SessionState.watchingPen) {
            if (hasPenPermission() || !settings.prefs.getBoolean("autoPermissionAsked", false)) {
                prepareSession(automatic = true)
            }
        }
    }

    override fun onStop() {
        main.removeCallbacks(refresh)
        super.onStop()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        super.onDestroy()
    }

    private fun prepareSession(automatic: Boolean = false) {
        val selected = backend.selectedItemPosition.coerceAtLeast(0)
        settings.prefs.edit().putInt("backend", selected).apply()
        val needed = mutableListOf<String>()
        if (!hasPenPermission()) {
            needed.add(Manifest.permission.BLUETOOTH_CONNECT)
            if (automatic) settings.prefs.edit().putBoolean("autoPermissionAsked", true).apply()
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !settings.prefs.getBoolean("notificationAsked", false)
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
            settings.prefs.edit().putBoolean("notificationAsked", true).apply()
        }
        if (needed.isEmpty()) {
            if (automatic) startPenWatcher() else startSession()
        } else requestPermissions(needed.toTypedArray(), if (automatic) AUTO_SESSION_REQUEST else SESSION_REQUEST)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SESSION_REQUEST) startSession()
        if (requestCode == AUTO_SESSION_REQUEST) {
            startPenWatcher()
            renderState()
        }
    }

    private fun startSession() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            SessionState.pen = "Cần quyền Thiết bị ở gần để đọc S Pen."
            renderState()
            return
        }
        val selected = Backend.entries.getOrNull(settings.prefs.getInt("backend", 0)) ?: Backend.AUTO
        try {
            startForegroundService(
                Intent(this, MouseSessionService::class.java)
                    .setAction(MouseSessionService.ACTION_START)
                    .putExtra(MouseSessionService.EXTRA_BACKEND, selected.name)
            )
        } catch (failure: Exception) {
            SessionState.backend = "Không thể khởi động phiên: ${failure.message}"
        }
        renderState()
    }

    private fun grantShizuku() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED &&
                !Shizuku.shouldShowRequestPermissionRationale()
            ) {
                Shizuku.requestPermission(SHIZUKU_REQUEST)
            } else {
                val launch = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (launch != null) startActivity(launch)
                else Toast.makeText(this, "Cài Shizuku từ shizuku.rikka.app/download.", Toast.LENGTH_LONG).show()
            }
        } catch (failure: Exception) {
            SessionState.log("Không mở được Shizuku: ${failure.message}")
        }
        renderState()
    }

    private fun renderState() {
        rendering = true
        if (SessionState.running) start.text = "Dừng phiên" else start.text = "Bắt đầu phiên"
        backend.isEnabled = !SessionState.running
        reconnectPen.isEnabled = SessionState.running && SpenSource.packaged()
        scrollMode.isEnabled = SessionState.running && SessionState.mouseId != null
        scrollMode.isChecked = SessionState.scroll
        autoPen.isEnabled = SpenSource.packaged()
        autoPen.isChecked = settings.autoPenSession
        autoPenStatus.visibility = if (settings.autoPenSession) View.VISIBLE else View.GONE
        autoPenStatus.setIfChanged(if (!hasPenPermission()) {
            "Cấp quyền Thiết bị ở gần để tự động chạy khi rút bút."
        } else SessionState.autoPenStatus)
        center.isEnabled = SessionState.running && !SessionState.calibrating && SpenSource.packaged()
        angle.isEnabled = center.isEnabled
        shizukuStatus.setIfChanged(shellAvailability() ?: "Đã cấp quyền Shizuku · ADB shell")
        penStatus.setIfChanged(when {
            !SpenSource.packaged() -> "Thiếu Samsung S Pen Remote SDK"
            SessionState.penPowerMode == PenPowerMode.LIGHT_STANDBY -> "Đang chờ nhẹ. Rê bút hoặc bấm nút để tiếp tục."
            SessionState.penPowerMode == PenPowerMode.DEEP_STANDBY -> "Đang chờ sâu. Bấm nút bút một lần để tiếp tục."
            else -> SessionState.pen
        })
        backendStatus.setIfChanged(SessionState.backend + if (SessionState.dragging) " · đang kéo" else "")
        val angleStatus = if (settings.sweep90 > 0f) " · Đang dùng tầm quét 90°." else ""
        calibration.setIfChanged(SessionState.calibration + if (SessionState.calibrating) "" else angleStatus)
        val target = if (settings.preferDex) desktopDisplay() else null
        val inches = if (SessionState.running) SessionState.displayInches else target?.estimatedDiagonalInches()
        val connectedScreen = target?.let { display ->
            val mode = display.mode
            val size = inches?.let { " · khoảng " + String.format(Locale.getDefault(), "%.1f″", it) }.orEmpty()
            "${display.name} · ${mode.physicalWidth}×${mode.physicalHeight}$size"
        } ?: "Màn hình điện thoại"
        val scale = String.format(Locale.getDefault(), "%.2f", SessionState.pointerScale)
        displayStatus.setIfChanged("$connectedScreen\n${SessionState.routing}\nHệ số màn hình cho cú quơ nhanh ×$scale")
        rendering = false
    }

    private fun slider(section: LinearLayout, title: String, key: String, min: Int, max: Int, initial: Int, unit: String) {
        val name = label(title, 14, true)
        section.addView(name, item(top = 10))
        val slider = SeekBar(this).apply {
            contentDescription = title
            this.min = min
            this.max = max
            progress = settings.prefs.getInt(key, initial)
            minimumHeight = dp(48)
        }
        name.text = "$title  ${slider.progress}$unit"
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                name.text = "$title  $value$unit"
                if (fromUser) settings.prefs.edit().putInt(key, value).apply()
            }
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        section.addView(slider)
    }

    companion object {
        private const val SHIZUKU_REQUEST = 491
        private const val SESSION_REQUEST = 492
        private const val AUTO_SESSION_REQUEST = 493
    }
}

abstract class PanelActivity : Activity() {
    override fun onStart() {
        super.onStart()
        SessionState.visibility(this, true)
        MouseSessionService.instance?.panelStarted(this)
    }

    override fun onStop() {
        SessionState.visibility(this, false)
        super.onStop()
    }

    override fun onDestroy() {
        MouseSessionService.instance?.panelDestroyed(this)
        super.onDestroy()
    }

    protected fun scrollingPage(): LinearLayout {
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        val frame = FrameLayout(this)
        val content = column().apply { setPadding(dp(20), dp(18), dp(20), dp(28)) }
        frame.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        frame.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left == oldRight - oldLeft) return@addOnLayoutChangeListener
            val desired = (right - left).coerceAtMost(dp(780))
            if (content.layoutParams.width != desired) {
                content.layoutParams = (content.layoutParams as FrameLayout.LayoutParams).apply { width = desired }
            }
        }
        scroll.addView(frame)
        installRoot(scroll)
        return content
    }

    protected fun installRoot(root: View) {
        root.setBackgroundColor(getColor(R.color.page))
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(root)
    }

    protected fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    protected fun horizontal() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    protected fun card(parent: LinearLayout, title: String): LinearLayout = column().apply {
        setPadding(dp(16), dp(13), dp(16), dp(15))
        background = rounded(R.color.panel, 18, addStroke = true)
        addView(label(title, 19, true))
        parent.addView(this, item(bottom = 14))
    }

    protected fun action(title: String, primary: Boolean = false, click: () -> Unit): Button =
        Button(this).apply {
            text = title
            isAllCaps = false
            minimumHeight = dp(48)
            setTextColor(getColor(if (primary) R.color.on_accent else R.color.ink))
            background = android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(getColor(if (primary) R.color.stroke else R.color.accent_panel)),
                rounded(if (primary) R.color.accent else R.color.panel, 11, addStroke = !primary),
                null
            )
            setPadding(dp(14), dp(7), dp(14), dp(7))
            setOnClickListener { click() }
        }

    protected fun spinner(items: List<String>): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(this@PanelActivity, android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        minimumHeight = dp(48)
    }

    protected fun toggle(title: String, checked: Boolean, change: (Boolean) -> Unit): Switch =
        Switch(this).apply {
            text = title
            setTextColor(getColor(R.color.ink))
            minHeight = dp(48)
            isChecked = checked
            setOnCheckedChangeListener { _, value -> change(value) }
        }

    protected fun label(value: String, size: Int, bold: Boolean = false, muted: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(getColor(if (muted) R.color.muted else R.color.ink))
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    protected fun rounded(color: Int, radius: Int, addStroke: Boolean = false): GradientDrawable =
        GradientDrawable().apply {
            setColor(getColor(color))
            cornerRadius = dp(radius).toFloat()
            if (addStroke) setStroke(dp(1), getColor(R.color.stroke))
        }

    protected fun item(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = dp(top)
        bottomMargin = dp(bottom)
    }

    protected fun dp(value: Int) = (resources.displayMetrics.density * value + 0.5f).toInt()
}

internal fun TextView.setIfChanged(value: String) {
    if (text.toString() != value) text = value
}
