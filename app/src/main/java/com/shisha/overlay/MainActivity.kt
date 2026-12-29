package com.shisha.overlay

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
            setBackgroundColor(0xFF120B24.toInt())
        }

        val title = TextView(this).apply {
            text = "SHISHA JI & VITA JI - Gaming Overlay"
            textSize = 22f
            setTextColor(0xFFFFD700.toInt())
        }

        val btnStartShisha = Button(this).apply {
            text = "शीशा जी (सफ़ेद साड़ी) चालू करें"
            setOnClickListener { startOverlay("shisha") }
        }

        val btnStartVita = Button(this).apply {
            text = "विता जी (लाल साड़ी) चालू करें"
            setOnClickListener { startOverlay("vita") }
        }

        val btnStop = Button(this).apply {
            text = "ओवरले बंद करें (Stop)"
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingCharacterService::class.java))
            }
        }

        layout.addView(title)
        layout.addView(btnStartShisha)
        layout.addView(btnStartVita)
        layout.addView(btnStop)
        setContentView(layout)
    }

    private fun startOverlay(character: String) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "कृपया Display over other apps की अनुमति दें", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        val serviceIntent = Intent(this, FloatingCharacterService::class.java).apply {
            putExtra("CHARACTER", character)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        Toast.makeText(this, "कैरेक्टर स्क्रीन पर आ गया है! अब अपना गेम खोलें", Toast.LENGTH_SHORT).show()
    }
}
