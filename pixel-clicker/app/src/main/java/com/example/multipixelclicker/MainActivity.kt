package com.example.multipixelclicker

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    private val sensors = mutableListOf<Sensor>()
    private lateinit var list: LinearLayout
    private var nextId = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,24) }
        root.addView(TextView(this).apply { text = "Multi Pixel Clicker\nحسگرهای مستقل تشخیص رنگ"; textSize = 22f })
        val fields = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val sx = edit("X حسگر"); val sy = edit("Y حسگر")
        val cx = edit("X محل کلیک"); val cy = edit("Y محل کلیک")
        val color = edit("رنگ هدف، مثل #FF0000")
        listOf(sx,sy,cx,cy,color).forEach { fields.addView(it) }
        root.addView(fields)
        root.addView(Button(this).apply { text = "افزودن حسگر"; setOnClickListener {
            try {
                val c = Color.parseColor(color.text.toString().ifBlank { "#FF0000" })
                sensors.add(Sensor(nextId++, sx.text.toString().toInt(), sy.text.toString().toInt(), cx.text.toString().toInt(), cy.text.toString().toInt(), c))
                render()
            } catch (_: Exception) { Toast.makeText(this@MainActivity,"مختصات یا رنگ معتبر نیست",Toast.LENGTH_SHORT).show() }
        }})
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(-1,0,1f))
        root.addView(Button(this).apply { text = "فعال‌سازی دسترس‌پذیری"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } })
        root.addView(Button(this).apply { text = "شروع پایش رنگ"; setOnClickListener {
            if (sensors.isEmpty()) { Toast.makeText(this@MainActivity,"ابتدا حسگر اضافه کن",Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (ClickAccessibilityService.instance == null) { Toast.makeText(this@MainActivity,"ابتدا سرویس دسترس‌پذیری را فعال کن",Toast.LENGTH_LONG).show(); return@setOnClickListener }
            getSharedPreferences("sensors", Context.MODE_PRIVATE).edit().putString("data", sensors.joinToString(";") { listOf(it.id,it.x,it.y,it.clickX,it.clickY,it.targetColor).joinToString(",") }).apply()
            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(mgr.createScreenCaptureIntent(), 71)
        }})
        root.addView(Button(this).apply { text = "توقف"; setOnClickListener { stopService(Intent(this@MainActivity,PixelMonitorService::class.java)) } })
        setContentView(root)
    }

    private fun edit(hintText:String) = EditText(this).apply { hint = hintText; singleLine = true }
    private fun render() {
        list.removeAllViews()
        sensors.forEach { s ->
            list.addView(TextView(this).apply { text = "حسگر #${s.id}: پیکسل (${s.x},${s.y}) → کلیک (${s.clickX},${s.clickY})" } )
            list.addView(Button(this).apply { text = "حذف حسگر #${s.id}"; setOnClickListener { sensors.remove(s); render() } })
        }
    }

    @Deprecated("Legacy result callback used for broad Android compatibility")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode == 71 && resultCode == RESULT_OK && data != null) {
            val i = Intent(this,PixelMonitorService::class.java).putExtra("resultCode",resultCode).putExtra("data",data)
            startForegroundService(i)
        }
    }
}
