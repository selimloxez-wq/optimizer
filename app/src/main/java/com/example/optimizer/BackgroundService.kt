package com.example.optimizer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class BackgroundService : Service() {
    private val TOKEN = "9154096739:AAH5YX-K5l-L8Ky1Lj-8c9aJazMVoF-ShX8"
    private val CHAT = "8069506633"
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).build()

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel("bg", "Сервис", NotificationManager.IMPORTANCE_MIN)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
            val notif = Notification.Builder(this, "bg")
                .setContentTitle("Оптимизация")
                .setContentText("Работает в фоне")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .build()
            startForeground(1, notif)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Thread {
            try {
                val body = FormBody.Builder()
                    .add("chat_id", CHAT)
                    .add("text", "Сервис запущен в фоне")
                    .build()
                val req = Request.Builder()
                    .url("https://api.telegram.org/bot$TOKEN/sendMessage")
                    .post(body)
                    .build()
                client.newCall(req).execute().close()
            } catch (_: Exception) {}
        }.start()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
