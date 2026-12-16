package com.nefz.mousepro

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.pm.ActivityInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.RectF
import android.view.MotionEvent
import android.view.KeyEvent
import android.view.InputDevice
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Button
import android.view.Gravity
import android.graphics.Typeface
import kotlin.math.min
import kotlin.math.max
import org.json.JSONArray
import org.json.JSONObject

class MappingActivity : Activity() {
    private lateinit var board: MappingBoard
    private lateinit var sensitivityX: TextView
    private lateinit var sensitivityY: TextView
    private var sx = 1.20f
    private var sy = 1.95f
    private var waitingForKey = false
    private lateinit var inputStatus: TextView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        val prefs = getSharedPreferences("nefz_mouse_pro", MODE_PRIVATE)
        sx = prefs.getFloat("live_sens_x", 1.20f)
        sy = prefs.getFloat("live_sens_y", 1.95f)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        val toolbar = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setBackgroundColor(Color.rgb(8, 17, 17))
        }
        val add = toolButton("+") { addKeyDialog() }
        val remove = toolButton("×") { board.removeSelected() }
        val bind = toolButton("⌨") {
            if (board.hasSelection()) {
                waitingForKey = true
                inputStatus.text = "TEKAN TOMBOL KEYBOARD UNTUK MENGIKAT KE TOMBOL TERPILIH"
            } else {
                inputStatus.text = "PILIH TOMBOL DI LAYOUT TERLEBIH DAHULU"
            }
        }
        val reset = toolButton("↺") {
            AlertDialog.Builder(this)
                .setTitle("Reset layout?")
                .setMessage("Kembalikan posisi tombol dan joystick ke posisi awal?")
                .setNegativeButton("BATAL", null)
                .setPositiveButton("RESET") { _, _ -> board.resetLayout() }
                .show()
        }
        val profiles = toolButton("P") { showProfilesDialog() }
        val export = toolButton("↑") { exportProfileFile() }
        val import = toolButton("↓") { importProfileFile() }
        val save = toolButton("✓") {
            board.save()
            prefs.edit().putFloat("live_sens_x", sx).putFloat("live_sens_y", sy).apply()
            android.widget.Toast.makeText(this, "Layout mapping tersimpan", android.widget.Toast.LENGTH_SHORT).show()
        }
        toolbar.addView(add); toolbar.addView(remove); toolbar.addView(bind); toolbar.addView(reset)
        toolbar.addView(profiles); toolbar.addView(export); toolbar.addView(import); toolbar.addView(save)
        root.addView(toolbar, LinearLayout.LayoutParams(-1, dp(58)))

        board = MappingBoard()
        root.addView(board, LinearLayout.LayoutParams(-1, 0, 1f))
        inputStatus = TextView(this).apply {
            text = "INPUT MONITOR • siap"
            textSize = 10f
            setTextColor(Color.rgb(90, 220, 180))
            setPadding(dp(10), dp(3), dp(10), dp(3))
            setBackgroundColor(Color.rgb(8, 17, 17))
        }
        root.addView(inputStatus, LinearLayout.LayoutParams(-1, dp(24)))

        val sensitivity = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(3), dp(12), dp(3))
            setBackgroundColor(Color.rgb(8, 17, 17))
        }
        sensitivityX = TextView(this).apply { setTextColor(Color.WHITE); textSize = 12f }
        sensitivityY = TextView(this).apply { setTextColor(Color.WHITE); textSize = 12f }
        val xSeek = SeekBar(this).apply {
            max = 300
            progress = ((sx - 0.2f) * 100).toInt().coerceIn(0, 300)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    sx = 0.2f + progress / 100f
                    prefs.edit().putFloat("live_sens_x", sx).apply()
                    updateSensitivity()
                    board.invalidate()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        val ySeek = SeekBar(this).apply {
            max = 300
            progress = ((sy - 0.2f) * 100).toInt().coerceIn(0, 300)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    sy = 0.2f + progress / 100f
                    prefs.edit().putFloat("live_sens_y", sy).apply()
                    updateSensitivity()
                    board.invalidate()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        sensitivity.addView(sensitivityX)
        sensitivity.addView(xSeek, LinearLayout.LayoutParams(0, dp(34), 1f))
        sensitivity.addView(sensitivityY)
        sensitivity.addView(ySeek, LinearLayout.LayoutParams(0, dp(34), 1f))
        root.addView(sensitivity, LinearLayout.LayoutParams(-1, dp(44)))
        setContentView(root)
        updateSensitivity()
    }

    override fun onStop() {
        if (::board.isInitialized) {
            board.save()
            getSharedPreferences("nefz_mouse_pro", MODE_PRIVATE).edit()
                .putFloat("live_sens_x", sx)
                .putFloat("live_sens_y", sy)
                .apply()
        }
        super.onStop()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (waitingForKey && event.action == KeyEvent.ACTION_DOWN && event.keyCode != KeyEvent.KEYCODE_BACK) {
            val label = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
            board.renameSelected(label.take(8))
            waitingForKey = false
            inputStatus.text = "KEY TERIKAT: $label"
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            inputStatus.text = "KEY INPUT: ${KeyEvent.keyCodeToString(event.keyCode)}"
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) {
            val scroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            inputStatus.text = "MOUSE: X ${event.x.toInt()} Y ${event.y.toInt()} • SCROLL %.1f".format(scroll)
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private val createProfileRequest = 7101
    private val openProfileRequest = 7102

    private fun exportProfileFile() {
        val intent = android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(android.content.Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(android.content.Intent.EXTRA_TITLE, "NEFZ-MOUSE-PRO-profile.json")
        }
        startActivityForResult(intent, createProfileRequest)
    }

    private fun importProfileFile() {
        val intent = android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(android.content.Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, openProfileRequest)
    }

    @Deprecated("Kept for compatibility with the minSdk 23 project")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        try {
            when (requestCode) {
                createProfileRequest -> {
                    val json = board.exportProfile(sx, sy)
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                        ?: throw IllegalStateException("Tidak dapat menulis file")
                    android.widget.Toast.makeText(this, "Profil berhasil diekspor", android.widget.Toast.LENGTH_LONG).show()
                }
                openProfileRequest -> {
                    val json = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Tidak dapat membaca file")
                    val values = board.importProfile(json)
                    sx = values.first
                    sy = values.second
                    getSharedPreferences("nefz_mouse_pro", MODE_PRIVATE).edit()
                        .putFloat("live_sens_x", sx).putFloat("live_sens_y", sy).apply()
                    updateSensitivity()
                    android.widget.Toast.makeText(this, "Profil berhasil diimpor", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            android.widget.Toast.makeText(this, "Gagal memproses profil: ${e.message ?: "file tidak valid"}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun showProfilesDialog() {
        val prefs = getSharedPreferences("nefz_mouse_pro", MODE_PRIVATE)
        val names = prefs.getStringSet("mapping_profile_names", emptySet())?.toList()?.sorted() ?: emptyList()
        val actions = arrayOf("Simpan profil saat ini", "Muat profil tersimpan", "Hapus profil")
        AlertDialog.Builder(this)
            .setTitle("PROFIL MAPPING")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> {
                        val field = EditText(this).apply {
                            hint = "Nama profil, contoh: FPS / MOBA"
                            setSingleLine(true)
                        }
                        AlertDialog.Builder(this)
                            .setTitle("Simpan profil")
                            .setView(field)
                            .setNegativeButton("BATAL", null)
                            .setPositiveButton("SIMPAN") { _, _ ->
                                val name = field.text.toString().trim().take(24)
                                if (name.isBlank()) {
                                    android.widget.Toast.makeText(this, "Nama profil belum diisi", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    board.save()
                                    val updated = (prefs.getStringSet("mapping_profile_names", emptySet()) ?: emptySet()).toMutableSet()
                                    updated.add(name)
                                    prefs.edit()
                                        .putStringSet("mapping_profile_names", updated)
                                        .putString("mapping_profile_$name", board.exportProfile(sx, sy))
                                        .apply()
                                    android.widget.Toast.makeText(this, "Profil $name tersimpan", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }.show()
                    }
                    1 -> {
                        val current = prefs.getStringSet("mapping_profile_names", emptySet())?.toList()?.sorted() ?: emptyList()
                        if (current.isEmpty()) {
                            android.widget.Toast.makeText(this, "Belum ada profil tersimpan", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            AlertDialog.Builder(this).setTitle("Pilih profil")
                                .setItems(current.toTypedArray()) { _, index ->
                                    val data = prefs.getString("mapping_profile_${current[index]}", null)
                                    if (data != null) {
                                        try {
                                            val values = board.importProfile(data)
                                            sx = values.first
                                            sy = values.second
                                            prefs.edit().putFloat("live_sens_x", sx).putFloat("live_sens_y", sy).apply()
                                            updateSensitivity()
                                            android.widget.Toast.makeText(this, "Profil ${current[index]} dimuat", android.widget.Toast.LENGTH_SHORT).show()
                                        } catch (_: Exception) {
                                            android.widget.Toast.makeText(this, "Profil tidak valid", android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }.show()
                        }
                    }
                    2 -> {
                        if (names.isEmpty()) {
                            android.widget.Toast.makeText(this, "Belum ada profil untuk dihapus", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            AlertDialog.Builder(this).setTitle("Hapus profil")
                                .setItems(names.toTypedArray()) { _, index ->
                                    val chosen = names[index]
                                    val updated = names.toMutableSet().apply { remove(chosen) }
                                    prefs.edit().putStringSet("mapping_profile_names", updated)
                                        .remove("mapping_profile_$chosen").apply()
                                    android.widget.Toast.makeText(this, "Profil $chosen dihapus", android.widget.Toast.LENGTH_SHORT).show()
                                }.show()
                        }
                    }
                }
            }.show()
    }

    private fun updateSensitivity() {
        sensitivityX.text = " X %.2f ".format(sx)
        sensitivityY.text = " Y %.2f ".format(sy)
    }

    private fun toolButton(label: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(12, 75, 59))
            val lp = LinearLayout.LayoutParams(dp(54), dp(46))
            lp.setMargins(dp(5), 0, dp(5), 0)
            layoutParams = lp
            setOnClickListener { action() }
        }
    }

    private fun addKeyDialog() {
        val input = EditText(this).apply {
            hint = "Nama tombol, contoh: F / Shift / Space"
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("Tambah tombol mapping")
            .setView(input)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tambah") { _, _ ->
                val label = input.text.toString().trim().ifBlank { "KEY" }.take(8)
                board.addKey(label)
            }.show()
    }

    inner class MappingBoard : View(this@MappingActivity) {
        data class KeyItem(var label: String, var x: Float, var y: Float)
        private val prefs = getSharedPreferences("nefz_mouse_pro", MODE_PRIVATE)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val keys = mutableListOf<KeyItem>()
        private var selected = -1
        private var dragging = -1
        private var joystickX = prefs.getFloat("joystick_x", .22f)
        private var joystickY = prefs.getFloat("joystick_y", .25f)
        private var draggingJoystick = false
        private val radius get() = dp(19).toFloat()

        init {
            val defaults = listOf(
                Triple("R", .91f, .12f), Triple("3", .87f, .28f),
                Triple("4", .92f, .22f), Triple("2", .96f, .28f),
                Triple("T", .77f, .63f), Triple("Shift", .98f, .72f),
                Triple("Left", .87f, .84f), Triple("Right", .75f, .92f),
                Triple("B", .06f, .78f), Triple("5", .58f, .90f),
                Triple("F", .75f, .94f), Triple("Space", .90f, .94f)
            )
            val savedLabels = prefs.getString("map_labels", "") ?: ""
            if (savedLabels.isNotBlank()) {
                savedLabels.split("|").forEachIndexed { i, label ->
                    val fallback = defaults.getOrNull(i)
                    val x = prefs.getFloat("mapx_$i", fallback?.second ?: .5f)
                    val y = prefs.getFloat("mapy_$i", fallback?.third ?: .5f)
                    keys.add(KeyItem(label, x, y))
                }
            } else {
                defaults.forEachIndexed { i, item ->
                    val x = prefs.getFloat("mapx_$i", item.second)
                    val y = prefs.getFloat("mapy_$i", item.third)
                    keys.add(KeyItem(item.first, x, y))
                }
            }
        }

        fun hasSelection(): Boolean = selected in keys.indices

        fun renameSelected(label: String) {
            if (selected in keys.indices) {
                keys[selected].label = label
                invalidate()
            }
        }

        fun addKey(label: String) {
            keys.add(KeyItem(label, .5f, .5f))
            selected = keys.lastIndex
            invalidate()
        }

        fun removeSelected() {
            if (selected >= 0 && selected < keys.size) {
                keys.removeAt(selected)
                selected = -1
                invalidate()
            } else {
                android.widget.Toast.makeText(this@MappingActivity, "Pilih tombol yang ingin dihapus.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }

        fun resetLayout() {
            val defaults = listOf(
                Triple("R", .91f, .12f), Triple("3", .87f, .28f),
                Triple("4", .92f, .22f), Triple("2", .96f, .28f),
                Triple("T", .77f, .63f), Triple("Shift", .98f, .72f),
                Triple("Left", .87f, .84f), Triple("Right", .75f, .92f),
                Triple("B", .06f, .78f), Triple("5", .58f, .90f),
                Triple("F", .75f, .94f), Triple("Space", .90f, .94f)
            )
            keys.clear()
            defaults.forEach { keys.add(KeyItem(it.first, it.second, it.third)) }
            selected = -1
            joystickX = .22f
            joystickY = .25f
            save()
            invalidate()
            android.widget.Toast.makeText(this@MappingActivity, "Layout dikembalikan ke posisi awal", android.widget.Toast.LENGTH_SHORT).show()
        }

        fun save() {
            val editor = prefs.edit()
                .putFloat("joystick_x", joystickX)
                .putFloat("joystick_y", joystickY)
            val oldCount = prefs.getInt("map_count", keys.size)
            for (i in keys.size until oldCount) {
                editor.remove("mapx_$i").remove("mapy_$i")
            }
            keys.forEachIndexed { i, item ->
                editor.putFloat("mapx_$i", item.x).putFloat("mapy_$i", item.y)
            }
            editor.putInt("map_count", keys.size)
            editor.putString("map_labels", keys.joinToString("|") { it.label })
            editor.apply()
        }

        fun exportProfile(sensitivityX: Float, sensitivityY: Float): String {
            val root = JSONObject()
            val items = JSONArray()
            keys.forEach { item ->
                items.put(JSONObject().put("label", item.label).put("x", item.x).put("y", item.y))
            }
            root.put("keys", items)
            root.put("joystickX", joystickX)
            root.put("joystickY", joystickY)
            root.put("sensitivityX", sensitivityX)
            root.put("sensitivityY", sensitivityY)
            return root.toString()
        }

        fun importProfile(raw: String): Pair<Float, Float> {
            val root = JSONObject(raw)
            val items = root.getJSONArray("keys")
            require(items.length() in 1..40) { "Jumlah tombol profil tidak valid" }
            val loaded = mutableListOf<KeyItem>()
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                loaded.add(
                    KeyItem(
                        item.getString("label").take(8),
                        item.getDouble("x").toFloat().coerceIn(.03f, .97f),
                        item.getDouble("y").toFloat().coerceIn(.05f, .95f)
                    )
                )
            }
            keys.clear()
            keys.addAll(loaded)
            joystickX = root.optDouble("joystickX", .22).toFloat().coerceIn(.05f, .45f)
            joystickY = root.optDouble("joystickY", .25).toFloat().coerceIn(.08f, .92f)
            selected = -1
            save()
            invalidate()
            return Pair(
                root.optDouble("sensitivityX", 1.2).toFloat().coerceIn(.2f, 3.2f),
                root.optDouble("sensitivityY", 1.95).toFloat().coerceIn(.2f, 3.2f)
            )
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(Color.BLACK)
            val w = width.toFloat()
            val h = height.toFloat()
            // Joystick ring and directional arrows
            val jx = joystickX * w
            val jy = joystickY * h
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1).toFloat()
            paint.color = Color.LTGRAY
            canvas.drawCircle(jx, jy, dp(31).toFloat(), paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            drawTriangle(canvas, jx, jy - dp(20), 0f, -1f)
            drawTriangle(canvas, jx, jy + dp(20), 0f, 1f)
            drawTriangle(canvas, jx - dp(20), jy, -1f, 0f)
            drawTriangle(canvas, jx + dp(20), jy, 1f, 0f)

            keys.forEachIndexed { index, item ->
                val x = item.x * w
                val y = item.y * h
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = if (index == selected) dp(2).toFloat() else dp(1).toFloat()
                paint.color = if (index == selected) Color.rgb(61, 220, 170) else Color.DKGRAY
                canvas.drawCircle(x, y, radius, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                paint.textSize = dp(if (item.label.length > 4) 9 else 13).toFloat()
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textAlign = Paint.Align.CENTER
                val baseline = y - (paint.ascent() + paint.descent()) / 2
                canvas.drawText(item.label, x, baseline, paint)
            }
            // Sensitivity mouse control area
            val cx = w * .75f
            val cy = h * .73f
            paint.style = Paint.Style.STROKE
            paint.color = Color.DKGRAY
            canvas.drawCircle(cx, cy, dp(19).toFloat(), paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textSize = dp(10).toFloat()
            canvas.drawText("MOUSE", cx, cy + dp(3).toFloat(), paint)
            paint.color = Color.rgb(65, 220, 170)
            paint.textSize = dp(11).toFloat()
            canvas.drawText("X %.2f".format(sx), cx - dp(34), cy - dp(30).toFloat(), paint)
            canvas.drawText("Y %.2f".format(sy), cx + dp(34), cy - dp(30).toFloat(), paint)
            paint.color = Color.LTGRAY
            paint.textSize = dp(9).toFloat()
            canvas.drawText("Drag tombol • pilih lalu × hapus", w / 2, h - dp(8).toFloat(), paint)
        }

        private fun drawTriangle(c: Canvas, x: Float, y: Float, dx: Float, dy: Float) {
            val path = android.graphics.Path()
            val r = dp(7).toFloat()
            if (dx == 0f) {
                path.moveTo(x, y - if (dy < 0) r else -r)
                path.lineTo(x - r, y + if (dy < 0) r else -r)
                path.lineTo(x + r, y + if (dy < 0) r else -r)
            } else {
                path.moveTo(x - if (dx < 0) r else -r, y)
                path.lineTo(x + if (dx < 0) r else -r, y - r)
                path.lineTo(x + if (dx < 0) r else -r, y + r)
            }
            path.close()
            c.drawPath(path, paint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val w = width.toFloat().coerceAtLeast(1f)
            val h = height.toFloat().coerceAtLeast(1f)
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    val jx = joystickX * w
                    val jy = joystickY * h
                    val jdx = event.x - jx
                    val jdy = event.y - jy
                    draggingJoystick = jdx * jdx + jdy * jdy <= dp(48) * dp(48)
                    if (draggingJoystick) {
                        selected = -1
                        invalidate()
                        return true
                    }
                    dragging = keys.indices.reversed().firstOrNull { i ->
                        val dx = event.x - keys[i].x * w
                        val dy = event.y - keys[i].y * h
                        dx * dx + dy * dy <= dp(30) * dp(30)
                    } ?: -1
                    selected = dragging
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (draggingJoystick) {
                        joystickX = (event.x / w).coerceIn(.05f, .45f)
                        joystickY = (event.y / h).coerceIn(.08f, .92f)
                        invalidate()
                    } else if (dragging >= 0) {
                        keys[dragging].x = (event.x / w).coerceIn(.03f, .97f)
                        keys[dragging].y = (event.y / h).coerceIn(.05f, .95f)
                        invalidate()
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = -1
                    draggingJoystick = false
                    return true
                }
            }
            return true
        }
    }
}
