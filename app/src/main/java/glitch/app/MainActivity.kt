package glitch.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                @Suppress("DEPRECATION")
                val maxMode = windowManager.defaultDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
                if (maxMode != null) {
                    window.attributes = window.attributes.apply { preferredDisplayModeId = maxMode.modeId }
                }
            } catch (e: Exception) {}
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFF09090D.toInt())
        }

        val title = TextView(this).apply {
            text = "EYE - CRIMSON & GLITCH"
            textSize = 20f
            setTextColor(0xFFFF2A55.toInt())
            setPadding(0, 0, 0, 32)
        }

        val btnStart = Button(this).apply {
            text = "Запустить на рабочий стол"
            textSize = 15f
            setOnClickListener { checkAndStart() }
        }

        val btnStop = Button(this).apply {
            text = "Остановить и очистить"
            textSize = 14f
            setOnClickListener { stopService(Intent(this@MainActivity, GlitchService::class.java)) }
        }

        val btnModeBoth = Button(this).apply {
            text = "Режим: 3D ASCII-Глаз + Вирус-Глитч"
            textSize = 13f
            setOnClickListener { GlitchService.instance?.setMode("both") }
        }

        val btnModeEye = Button(this).apply {
            text = "Режим: Только 3D ASCII-Глаз"
            textSize = 13f
            setOnClickListener { GlitchService.instance?.setMode("eye") }
        }

        val btnModeGlitch = Button(this).apply {
            text = "Режим: Только Ошибки и Щупальца"
            textSize = 13f
            setOnClickListener { GlitchService.instance?.setMode("glitch") }
        }

        layout.addView(title)
        layout.addView(btnStart)
        layout.addView(btnStop)
        layout.addView(btnModeBoth)
        layout.addView(btnModeEye)
        layout.addView(btnModeGlitch)
        setContentView(layout)
    }

    private fun checkAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Разреши показ поверх других окон!", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val i = Intent(this, GlitchService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i) else startService(i)
        moveTaskToBack(true)
    }
}

class GlitchService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var web: WebView
    private lateinit var touchSensor: View

    companion object {
        var instance: GlitchService? = null
    }

    fun setMode(mode: String) {
        if (::web.isInitialized) {
            web.evaluateJavascript("window.setMode && window.setMode('$mode')", null)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_GLITCH") {
            stopSelf()
            return START_NOT_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val chId = "glitch_ch"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(chId, "Crimson Eye & Glitch", NotificationManager.IMPORTANCE_LOW)
            )
        }

        val stopIntent = Intent(this, GlitchService::class.java).apply { action = "STOP_GLITCH" }
        val stopPending = PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)

        startForeground(
            3,
            NotificationCompat.Builder(this, chId)
                .setContentTitle("Eye - Crimson активен")
                .setContentText("Нажми, чтобы остановить")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "СТОП", stopPending)
                .build()
        )

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val webParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            flag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    @Suppress("DEPRECATION")
                    val maxMode = wm.defaultDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
                    if (maxMode != null) preferredDisplayModeId = maxMode.modeId
                } catch (e: Exception) {}
            }
        }

        web = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            settings.javaScriptEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient()
            loadUrl("file:///android_asset/index.html")
        }

        val sensorParams = WindowManager.LayoutParams(
            1, 1, flag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        touchSensor = View(this).apply {
            setOnTouchListener { _, e ->
                if (e.action == MotionEvent.ACTION_OUTSIDE) {
                    web.evaluateJavascript("window.onScreenTap && window.onScreenTap(${e.rawX}, ${e.rawY})", null)
                }
                false
            }
        }

        wm.addView(web, webParams)
        wm.addView(touchSensor, sensorParams)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        if (::web.isInitialized) {
            wm.removeView(web)
            web.destroy()
        }
        if (::touchSensor.isInitialized) {
            wm.removeView(touchSensor)
        }
    }
}
