package com.shisha.overlay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 201)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
            setBackgroundColor(Color.parseColor("#120B24"))
        }

        val title = TextView(this).apply {
            text = "SHISHA JI & VITA JI - AI Gaming Overlay"
            textSize = 22f
            setTextColor(Color.parseColor("#FFD700"))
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
            text = "ओवरले बंद करें"
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingCharacterService::class.java))
                Toast.makeText(this@MainActivity, "ओवरले बंद कर दिया गया", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "कृपया दूसरे ऐप पर दिखाने की अनुमति दें", Toast.LENGTH_LONG).show()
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
        Toast.makeText(this, "AI कैरेक्टर स्क्रीन पर आ गया है! अब अपना गेम खोलें", Toast.LENGTH_SHORT).show()
    }
}
