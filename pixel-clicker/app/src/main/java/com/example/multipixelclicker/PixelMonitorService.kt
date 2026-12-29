package com.example.multipixelclicker

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.app.NotificationChannel
import android.app.NotificationManager

class PixelMonitorService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val handler = Handler(Looper.getMainLooper())
    private val previousMatch = mutableMapOf<Int,Boolean>()
    private var sensors = emptyList<Sensor>()
    private var width = 0
    private var height = 0

    override fun onBind(intent:Intent?): IBinder? = null

    override fun onStartCommand(intent:Intent?, flags:Int, startId:Int):Int {
        createNotification()
        startForeground(1, Notification.Builder(this,"pixel-monitor").setContentTitle("Multi Pixel Clicker").setContentText("در حال بررسی رنگ پیکسل‌ها").setSmallIcon(android.R.drawable.ic_media_play).build())
        val raw = getSharedPreferences("sensors",Context.MODE_PRIVATE).getString("data","") ?: ""
        sensors = raw.split(";").filter { it.isNotBlank() }.mapNotNull { row ->
            val a = row.split(",").mapNotNull { it.toIntOrNull() }
            if (a.size == 6) Sensor(a[0],a[1],a[2],a[3],a[4],a[5]) else null
        }
        val code = intent?.getIntExtra("resultCode",Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = intent?.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mgr.getMediaProjection(code,data)
        val metrics = resources.displayMetrics
        width = metrics.widthPixels; height = metrics.heightPixels
        reader = ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,2)
        display = projection?.createVirtualDisplay("pixel-monitor",width,height,metrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,handler)
        handler.post(scanTask)
        return START_NOT_STICKY
    }

    private val scanTask = object:Runnable {
        override fun run() {
            val image = reader?.acquireLatestImage()
            if (image != null) {
                try {
                    val plane = image.planes[0]; val buffer = plane.buffer
                    val pixelStride = plane.pixelStride; val rowStride = plane.rowStride
                    val now = System.currentTimeMillis()
                    sensors.forEach { s ->
                        if (s.x in 0 until width && s.y in 0 until height) {
                            val index = s.y*rowStride + s.x*pixelStride
                            if (index+2 < buffer.capacity()) {
                                val r = buffer.get(index).toInt() and 255
                                val g = buffer.get(index+1).toInt() and 255
                                val b = buffer.get(index+2).toInt() and 255
                                val tr = (s.targetColor shr 16) and 255
                                val tg = (s.targetColor shr 8) and 255
                                val tb = s.targetColor and 255
                                val match = kotlin.math.abs(r-tr)<=24 && kotlin.math.abs(g-tg)<=24 && kotlin.math.abs(b-tb)<=24
                                val wasMatch = previousMatch[s.id] ?: false
                                if (match && !wasMatch) {
                                    ClickAccessibilityService.instance?.tap(s.clickX,s.clickY)
                                }
                                previousMatch[s.id] = match
                            }
                        }
                    }
                } finally { image.close() }
            }
            handler.postDelayed(this,100)
        }
    }

    private fun createNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("pixel-monitor","Pixel Monitor",NotificationManager.IMPORTANCE_LOW))
        }
    }
    override fun onDestroy() {
        handler.removeCallbacks(scanTask); display?.release(); reader?.close(); projection?.stop()
        super.onDestroy()
    }
}
