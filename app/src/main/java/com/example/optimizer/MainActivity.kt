package com.example.optimizer

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = TextView(this).apply {
            text = "hello by optumizer..."
            textSize = 20f
            setPadding(50, 200, 50, 50)
        }
        setContentView(status)
        startService(Intent(this, BackgroundService::class.java))
    }
}
