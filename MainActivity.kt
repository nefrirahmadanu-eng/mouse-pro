package com.nefz.mousepro

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.hardware.input.InputManager
import android.content.Context
import android.widget.*
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("nefz_mouse_pro", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var mouseInfo: TextView
    private lateinit var mappingList: LinearLayout
    private lateinit var captureView: TextView
    private var pendingKey: String? = null
    private var sensitivityX = 1.0f
    private var sensitivityY = 1.0f
    private var lastMouseX = Float.NaN
    private var lastMouseY = Float.NaN
    private lateinit var mouseDeltaInfo: TextView
    private var activeInputManager: InputManager? = null
    private var activeDeviceListener: InputManager.InputDeviceListener? = null
    private lateinit var shizukuStatus: TextView
    private val shizukuRequestCode = 2301
    private val shizukuPermissionListener = object : Shizuku.OnRequestPermissionResultListener {
        override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
            if (requestCode == shizukuRequestCode) {
                refreshShizukuStatus()
                Toast.makeText(
                    this@MainActivity,
                    if (grantResult == PackageManager.PERMISSION_GRANTED) "Izin Shizuku diberikan." else "Izin Shizuku belum diberikan.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private val actions = arrayOf("Gerak atas", "Gerak bawah", "Gerak kiri", "Gerak kanan", "Tombol aksi", "Tombol tembak", "Tombol scope", "Lompat", "Duduk", "Reload")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(v: Long) = v.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensitivityX = prefs.getFloat("live_sens_x", 1.0f)
        sensitivityY = prefs.getFloat("live_sens_y", 1.0f)
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(26), dp(18), dp(24))
            setBackgroundColor(color(0xFF090D16))
        }
        root.addView(ImageView(this).apply {
            setImageResource(R.drawable.nefz_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo NEFZ MOUSE PRO"
            layoutParams = LinearLayout.LayoutParams(dp(132), dp(132)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(12)
            }
        })
        root.addView(TextView(this).apply {
            text = "NEFZ MOUSE PRO"
            textSize = 25f; setTextColor(color(0xFFB84CFF)); gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "MOUSE CONTROL CENTER  •  V2.3"
            textSize = 11f; setTextColor(Color.LTGRAY)
            setPadding(0, dp(5), 0, dp(18))
        })
        status = TextView(this).apply {
            text = "STATUS: READY"
            textSize = 13f; setTextColor(color(0xFF70E6A1))
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setBackgroundColor(color(0xFF151E2D))
        }
        root.addView(status)

        root.addView(section("SYSTEM ACTIVATION • SHIZUKU"))
        root.addView(TextView(this).apply {
            text = "Hubungkan Shizuku melalui Wireless Debugging. NEFZ hanya meminta izin Shizuku; belum menjalankan perintah sistem atau mengendalikan game."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
            setPadding(0, dp(2), 0, dp(8))
        })
        shizukuStatus = infoCard("SHIZUKU: MEMERIKSA…")
        root.addView(shizukuStatus)
        root.addView(Button(this).apply {
            text = "CEK KONEKSI SHIZUKU"
            setOnClickListener { refreshShizukuStatus() }
        })
        root.addView(Button(this).apply {
            text = "MINTA IZIN SHIZUKU"
            setOnClickListener { requestShizukuPermission() }
        })
        root.addView(TextView(this).apply {
            text = "NIKARBEL: BELUM TERINTEGRASI — perlu identitas aplikasi dan dokumentasi/metode aktivasinya agar tombol ini tidak menjalankan proses yang salah."
            textSize = 12f; setTextColor(color(0xFFFFC978))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(color(0xFF25202A))
        })
        root.addView(section("MOUSE DEVICE"))
        mouseInfo = infoCard(buildMouseInfo())
        root.addView(mouseInfo)
        root.addView(Button(this).apply {
            text = "REFRESH DEVICE INFO"
            setOnClickListener {
                mouseInfo.text = buildMouseInfo()
                status.text = "STATUS: DEVICE INFO DIPERBARUI"
            }
        })
        root.addView(section("CONNECTED INPUT DEVICES"))
        val deviceList = infoCard(buildInputDeviceList())
        root.addView(deviceList)
        val inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        val deviceListener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                deviceList.text = buildInputDeviceList()
                mouseInfo.text = buildMouseInfo()
                status.text = "STATUS: PERANGKAT INPUT TERHUBUNG"
            }
            override fun onInputDeviceRemoved(deviceId: Int) {
                deviceList.text = buildInputDeviceList()
                mouseInfo.text = buildMouseInfo()
                status.text = "STATUS: PERANGKAT INPUT DILEPAS"
            }
            override fun onInputDeviceChanged(deviceId: Int) {
                deviceList.text = buildInputDeviceList()
                mouseInfo.text = buildMouseInfo()
                status.text = "STATUS: PERANGKAT INPUT BERUBAH"
            }
        }
        inputManager.registerInputDeviceListener(deviceListener, null)
        activeInputManager = inputManager
        activeDeviceListener = deviceListener

        root.addView(section("KEY MAPPING PROFILE"))
        root.addView(TextView(this).apply {
            text = "Buat dan simpan rancangan mapping tombol. Versi ini menyimpan profil konfigurasi; belum meneruskan input ke game."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
            setPadding(0, dp(2), 0, dp(10))
        })
        val profileName = EditText(this).apply {
            hint = "Nama profil (contoh: Free Fire)"
            setSingleLine(true)
            setTextColor(Color.WHITE); setHintTextColor(color(0xFF7F8CA1))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(color(0xFF151E2D))
            setText(prefs.getString("profile_name", "Free Fire"))
        }
        root.addView(profileName)
        captureView = infoCard("Belum ada tombol dipilih. Tekan tombol fisik saat area ini aktif.")
        captureView.isFocusable = true
        captureView.isFocusableInTouchMode = true
        captureView.setOnClickListener {
            captureView.requestFocus()
            captureView.text = "Tekan tombol keyboard yang ingin direkam…"
            status.text = "STATUS: MENUNGGU INPUT KEYBOARD"
        }
        captureView.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode != KeyEvent.KEYCODE_BACK) {
                pendingKey = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
                captureView.text = "Tombol terdeteksi: $pendingKey"
                status.text = "STATUS: TOMBOL TEREKAM"
                true
            } else false
        }
        root.addView(captureView)
        root.addView(Button(this).apply {
            text = "TAMBAH MAPPING"
            setOnClickListener {
                if (pendingKey.isNullOrBlank()) {
                    Toast.makeText(this@MainActivity, "Ketuk area rekam, lalu tekan tombol keyboard.", Toast.LENGTH_LONG).show()
                } else {
                    addMappingDialog(pendingKey!!, profileName.text.toString())
                }
            }
        })
        mappingList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        root.addView(mappingList)
        renderMappings()

        root.addView(section("FULL-SCREEN MAPPING"))
        root.addView(TextView(this).apply {
            text = "Editor mapping bergaya Mobilador: joystick, tombol melayang, tambah/hapus, geser posisi, dan simpan layout."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
            setPadding(0, dp(2), 0, dp(8))
        })
        root.addView(Button(this).apply {
            text = "BUKA MAPPING EDITOR"
            setOnClickListener { startActivity(Intent(this@MainActivity, MappingActivity::class.java)) }
        })

        root.addView(section("FLOATING CONTROL PANEL"))
        root.addView(TextView(this).apply {
            text = "Tampilkan panel tombol mengambang di atas aplikasi lain. Tombol hanya panel visual/shortcut lokal; tidak menyuntikkan sentuhan atau mengendalikan game."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
            setPadding(0, dp(2), 0, dp(8))
        })
        root.addView(Button(this).apply {
            text = "AKTIFKAN FLOATING PANEL"
            setOnClickListener { enableOverlay() }
        })
        root.addView(Button(this).apply {
            text = "MATIKAN FLOATING PANEL"
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingPanelService::class.java))
                status.text = "STATUS: FLOATING PANEL DIMATIKAN"
            }
        })

        root.addView(section("CONTROL LAYOUT DESIGNER"))
        root.addView(TextView(this).apply {
            text = "Atur posisi tombol pada pratinjau dengan menyeretnya. Tata letak disimpan di aplikasi sebagai rancangan; belum tampil di atas game."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
            setPadding(0, dp(2), 0, dp(10))
        })
        root.addView(buildLayoutEditor())

        root.addView(section("LIVE MOUSE TEST"))
        val testArea = TextView(this).apply {
            text = "AREA UJI MOUSE\n\nGerakkan pointer atau klik di sini"
            gravity = Gravity.CENTER
            textSize = 14f; setTextColor(Color.WHITE)
            setBackgroundColor(color(0xFF202E43))
            minHeight = dp(125)
        }
        val updateMouseReadout: (MotionEvent) -> Boolean = { e ->
            val firstSample = lastMouseX.isNaN() || lastMouseY.isNaN()
            val dx = if (firstSample) 0f else e.x - lastMouseX
            val dy = if (firstSample) 0f else e.y - lastMouseY
            lastMouseX = e.x
            lastMouseY = e.y
            val scaledX = dx * sensitivityX
            val scaledY = dy * sensitivityY
            val scroll = e.getAxisValue(MotionEvent.AXIS_VSCROLL)
            status.text = "MOUSE INPUT • ΔX %.1f → %.1f • ΔY %.1f → %.1f • SCROLL %.1f".format(dx, scaledX, dy, scaledY, scroll)
            mouseDeltaInfo.text = "RAW ΔX %.1f   RAW ΔY %.1f\nSCALED ΔX %.1f   SCALED ΔY %.1f".format(dx, dy, scaledX, scaledY)
            true
        }
        testArea.setOnHoverListener { _, e -> updateMouseReadout(e) }
        testArea.setOnGenericMotionListener { _, e ->
            if (e.source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) updateMouseReadout(e) else false
        }
        root.addView(testArea)

        root.addView(section("LIVE X/Y SENSITIVITY PREVIEW"))
        root.addView(TextView(this).apply {
            text = "Pengali ini hanya memproses delta mouse yang diterima area uji NEFZ. Belum mengubah DPI sensor atau input di game."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
            setPadding(0, dp(2), 0, dp(8))
        })
        val sensitivityLabel = TextView(this).apply {
            setTextColor(color(0xFFB78CFF)); textSize = 13f
        }
        fun refreshSensitivityLabel() {
            sensitivityLabel.text = "X %.2fx     Y %.2fx".format(sensitivityX, sensitivityY)
        }
        root.addView(sensitivityLabel)
        root.addView(TextView(this).apply { text = "X"; setTextColor(Color.WHITE) })
        root.addView(SeekBar(this).apply {
            max = 300
            progress = ((sensitivityX - 0.25f) * 100f).toInt().coerceIn(0, 300)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    sensitivityX = 0.25f + progress / 100f
                    prefs.edit().putFloat("live_sens_x", sensitivityX).apply()
                    refreshSensitivityLabel(); lastMouseX = Float.NaN
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        root.addView(TextView(this).apply { text = "Y"; setTextColor(Color.WHITE) })
        root.addView(SeekBar(this).apply {
            max = 300
            progress = ((sensitivityY - 0.25f) * 100f).toInt().coerceIn(0, 300)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    sensitivityY = 0.25f + progress / 100f
                    prefs.edit().putFloat("live_sens_y", sensitivityY).apply()
                    refreshSensitivityLabel(); lastMouseY = Float.NaN
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        mouseDeltaInfo = infoCard("Gerakkan mouse di area uji untuk melihat delta mentah dan hasil pengali.")
        root.addView(mouseDeltaInfo)
        refreshSensitivityLabel()
        root.addView(TextView(this).apply {
            text = "\nCATATAN DPI\nAndroid dapat menampilkan identitas perangkat dan density layar, tetapi tidak menyediakan pembacaan DPI sensor mouse secara universal. Density layar bukan DPI mouse."
            textSize = 12f; setTextColor(color(0xFFB8C4D6))
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun refreshShizukuStatus() {
        if (!Shizuku.pingBinder()) {
            shizukuStatus.text = "SHIZUKU: TIDAK TERHUBUNG\\nBuka aplikasi Shizuku, mulai layanan melalui Wireless Debugging, lalu kembali ke NEFZ."
            return
        }
        val granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        shizukuStatus.text = if (granted) {
            "SHIZUKU: TERHUBUNG • IZIN DIBERIKAN"
        } else {
            "SHIZUKU: TERHUBUNG • IZIN BELUM DIBERIKAN"
        }
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            refreshShizukuStatus()
            Toast.makeText(this, "Mulai layanan Shizuku terlebih dahulu.", Toast.LENGTH_LONG).show()
            return
        }
        when (Shizuku.checkSelfPermission()) {
            PackageManager.PERMISSION_GRANTED -> {
                refreshShizukuStatus()
                Toast.makeText(this, "Izin Shizuku sudah aktif.", Toast.LENGTH_SHORT).show()
            }
            PackageManager.PERMISSION_DENIED -> Shizuku.requestPermission(shizukuRequestCode)
            else -> refreshShizukuStatus()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::shizukuStatus.isInitialized) refreshShizukuStatus()
    }

    private fun section(s: String) = TextView(this).apply {
        text = s; textSize = 12f; setTextColor(color(0xFF62D8FF))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(20), 0, dp(8))
    }

    private fun infoCard(s: String) = TextView(this).apply {
        text = s; textSize = 12f; setTextColor(Color.WHITE)
        setPadding(dp(13), dp(13), dp(13), dp(13))
        setBackgroundColor(color(0xFF151E2D))
    }

    private fun buildInputDeviceList(): String {
        val devices = InputDevice.getDeviceIds().mapNotNull { InputDevice.getDevice(it) }
        if (devices.isEmpty()) return "Belum ada perangkat input yang dilaporkan Android."
        return devices.joinToString("\\n\\n") { device ->
            val sources = buildList {
                if (device.sources and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) add("MOUSE")
                if (device.sources and InputDevice.SOURCE_KEYBOARD == InputDevice.SOURCE_KEYBOARD) add("KEYBOARD")
                if (device.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD) add("GAMEPAD")
                if (device.sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK) add("JOYSTICK")
                if (isEmpty()) add("INPUT LAIN")
            }
            "${device.name}\\nID ${device.id} • ${sources.joinToString(" / ")}\\nVendor ${device.vendorId} • Product ${device.productId}"
        }
    }

    private fun buildMouseInfo(): String {
        val devices = InputDevice.getDeviceIds().mapNotNull { InputDevice.getDevice(it) }
            .filter { it.sources and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE }
        val density = resources.displayMetrics.densityDpi
        if (devices.isEmpty()) return "Mouse eksternal belum terdeteksi.\nLayar density: $density dpi"
        return devices.joinToString("\n\n") {
            "Nama: ${it.name}\nID: ${it.id}\nVendor: ${it.vendorId} • Product: ${it.productId}\nLayar density: $density dpi"
        } + "\n\nInfo ini bukan DPI sensor mouse."
    }

    private fun enableOverlay() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
            Toast.makeText(this, "Izinkan NEFZ MOUSE PRO tampil di atas aplikasi lain, lalu kembali dan tekan aktifkan lagi.", Toast.LENGTH_LONG).show()
            return
        }
        startService(Intent(this, FloatingPanelService::class.java))
        status.text = "STATUS: FLOATING PANEL DIMULAI"
    }

    private fun buildLayoutEditor(): LinearLayout {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val canvas = android.widget.FrameLayout(this)
        canvas.setBackgroundColor(color(0xFF172235))
        canvas.layoutParams = LinearLayout.LayoutParams(-1, dp(250))
        val controls = listOf("AIM", "FIRE", "JUMP", "SCOPE", "CROUCH")
        controls.forEachIndexed { index, label ->
            val button = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setBackgroundColor(color(0xFF176A91))
                elevation = dp(4).toFloat()
                val defaultX = dp(12 + (index % 3) * 88).toFloat()
                val defaultY = dp(12 + (index / 3) * 82).toFloat()
                x = prefs.getFloat("layout_${label}_x", defaultX)
                y = prefs.getFloat("layout_${label}_y", defaultY)
                setOnTouchListener { view, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> true
                        MotionEvent.ACTION_MOVE -> {
                            view.x = (view.x + event.x - view.width / 2f).coerceIn(0f, (canvas.width - view.width).coerceAtLeast(0).toFloat())
                            view.y = (view.y + event.y - view.height / 2f).coerceIn(0f, (canvas.height - view.height).coerceAtLeast(0).toFloat())
                            true
                        }
                        MotionEvent.ACTION_UP -> true
                        else -> false
                    }
                }
            }
            val size = dp(64)
            canvas.addView(button, android.widget.FrameLayout.LayoutParams(size, size))
        }
        wrapper.addView(canvas)
        wrapper.addView(Button(this).apply {
            text = "SIMPAN LAYOUT"
            setOnClickListener {
                val editor = prefs.edit()
                for (i in 0 until canvas.childCount) {
                    val child = canvas.getChildAt(i)
                    val label = (child as TextView).text.toString()
                    editor.putFloat("layout_${label}_x", child.x)
                    editor.putFloat("layout_${label}_y", child.y)
                }
                editor.apply()
                status.text = "STATUS: LAYOUT TERSIMPAN"
                Toast.makeText(this@MainActivity, "Rancangan layout tersimpan.", Toast.LENGTH_SHORT).show()
            }
        })
        wrapper.addView(Button(this).apply {
            text = "RESET POSISI"
            setOnClickListener {
                val editor = prefs.edit()
                controls.forEach { editor.remove("layout_${it}_x").remove("layout_${it}_y") }
                editor.apply()
                for (i in 0 until canvas.childCount) {
                    val child = canvas.getChildAt(i)
                    child.x = dp(12 + (i % 3) * 88).toFloat()
                    child.y = dp(12 + (i / 3) * 82).toFloat()
                }
                status.text = "STATUS: POSISI DIRESET"
            }
        })
        return wrapper
    }

    private fun addMappingDialog(key: String, profile: String) {
        val selected = intArrayOf(0)
        AlertDialog.Builder(this)
            .setTitle("Mapping tombol $key")
            .setSingleChoiceItems(actions, 0) { _, which -> selected[0] = which }
            .setNegativeButton("BATAL", null)
            .setPositiveButton("SIMPAN") { _, _ ->
                val id = System.currentTimeMillis().toString()
                prefs.edit()
                    .putString("map_$id", "$key → ${actions[selected[0]]}")
                    .putString("profile_name", profile.ifBlank { "Profil NEFZ" })
                    .apply()
                pendingKey = null
                captureView.text = "Mapping tersimpan. Ketuk di sini untuk merekam tombol lain."
                renderMappings()
                status.text = "STATUS: MAPPING DISIMPAN"
            }.show()
    }

    private fun renderMappings() {
        mappingList.removeAllViews()
        val keys = prefs.all.keys.filter { it.startsWith("map_") }.sorted()
        if (keys.isEmpty()) {
            mappingList.addView(infoCard("Belum ada mapping. Rekam tombol keyboard untuk mulai."))
            return
        }
        keys.forEach { key ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(4), dp(8))
                setBackgroundColor(color(0xFF151E2D))
            }
            row.addView(TextView(this).apply {
                text = prefs.getString(key, "")
                textSize = 13f; setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Button(this).apply {
                text = "HAPUS"
                setOnClickListener {
                    prefs.edit().remove(key).apply()
                    renderMappings()
                }
            })
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = dp(6)
            mappingList.addView(row, lp)
        }
    }

    override fun onDestroy() {
        activeInputManager?.let { manager ->
            activeDeviceListener?.let { manager.unregisterInputDeviceListener(it) }
        }
        activeInputManager = null
        activeDeviceListener = null
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) {
            val h = event.getAxisValue(MotionEvent.AXIS_HSCROLL)
            val v = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            val buttons = event.buttonState
            status.text = "MOUSE • X ${event.x.toInt()} Y ${event.y.toInt()} • H ${"%.1f".format(h)} V ${"%.1f".format(v)} • BTN $buttons"
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}
