package com.nefz.mousepro

import rikka.shizuku.Shizuku
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingPanelService : Service() {
    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    /**
     * Menjalankan perintah input melalui proses shell Shizuku.
     * Proses berjalan di thread terpisah agar UI overlay tidak macet.
     * Exit code 0 hanya berarti perintah shell berhasil dijalankan,
     * bukan jaminan game menerima aksi pada koordinat tersebut.
     */


    private fun showPanel() {
        if (panel != null) return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(0xEE101B2B.toInt())
        }
        val header = TextView(this).apply {
            text = "NEFZ • DRAG"
            textSize = 11f
            setTextColor(0xFF62D8FF.toInt())
            setPadding(dp(8), dp(6), dp(8), dp(10))
        }
        root.addView(header)
        header.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var touchX = 0f
            var touchY = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val p = params ?: return false
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = p.x; startY = p.y
                        touchX = e.rawX; touchY = e.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        p.x = startX + (e.rawX - touchX).toInt()
                        p.y = startY + (e.rawY - touchY).toInt()
                        windowManager.updateViewLayout(root, p)
                        return true
                    }
                }
                return true
            }
        })
        listOf("AIM", "FIRE", "JUMP", "SCOPE", "HIDE").forEach { label ->
            val item = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setBackgroundColor(0xFF176A91.toInt())
            }
            val lp = LinearLayout.LayoutParams(dp(90), dp(42))
            lp.bottomMargin = dp(5)
            root.addView(item, lp)
            item.setOnClickListener {
                if (label == "HIDE") {
                    stopSelf()
                } else {
                    // Koordinat contoh untuk layar landscape; sesuaikan dengan layout kontrol game.
                    val command = when (label) {
                        "FIRE" -> "input tap 900 700"
                        "JUMP" -> "input tap 1000 800"
                        "AIM" -> "input tap 850 600"
                        "SCOPE" -> "input tap 850 600"
                        else -> null
                    }
                    if (command != null) jalankanCmdShizuku(command)
                }
            }
        }
        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = dp(16); p.y = dp(120)
        params = p
        panel = root
        windowManager.addView(root, p)
    }

    override fun onDestroy() {
        panel?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
        }
        panel = null
        super.onDestroy()
    }

    fun jalankanCmdShizuku(cmd: String) {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Shizuku belum terhubung.", Toast.LENGTH_SHORT).show()
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Izin Shizuku belum diberikan. Buka aplikasi NEFZ lalu minta izin.", Toast.LENGTH_LONG).show()
            return
        }

        Thread {
            var message = "Perintah gagal dijalankan."
            try {
                val process = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
                val exitCode = process.waitFor()
                message = if (exitCode == 0) {
                    "Perintah input dijalankan (exit 0). Periksa respons game."
                } else {
                    "Perintah Shizuku gagal (exit $exitCode)."
                }
            } catch (e: Exception) {
                message = "Shizuku error: ${e.javaClass.simpleName}"
                e.printStackTrace()
            }
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
