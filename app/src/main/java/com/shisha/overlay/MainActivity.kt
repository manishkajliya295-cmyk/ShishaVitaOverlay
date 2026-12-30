package com.shisha.overlay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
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

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0719"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 56, 36, 48)
        }

        // प्रोफेशनल हेडर कार्ड
        val headerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            background = makeCardBg("#1A1136", "#FFD700", 28f)
        }

        val badge = TextView(this).apply {
            text = "★ PRO AI GAMING COMPANION v2.0 ★"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#00F5D4"))
        }

        val title = TextView(this).apply {
            text = "SHISHA JI & VITA JI"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFD700"))
            setPadding(0, 8, 0, 4)
        }

        val subTitle = TextView(this).apply {
            text = "AI वॉइस • लिपसिंक • हाई-बास डांस • गेम टच-थ्रू लाइव"
            textSize = 13f
            setTextColor(Color.parseColor("#D0C9E8"))
        }

        headerBox.addView(badge)
        headerBox.addView(title)
        headerBox.addView(subTitle)
        root.addView(headerBox)

        // दोनों कैरेक्टर के लाइव फोटो कार्ड
        val charRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 28, 0, 20)
        }

        val shishaCard = makeCharacterCard(
            name = "शीशा जी (सफ़ेद साड़ी)",
            role = "AI होस्ट • लिपसिंक • डांस",
            imgRes = R.drawable.char_red,
            borderColor = "#00F5D4",
            btnText = "शीशा जी लाइव करें"
        ) { startOverlay("shisha", false) }

        val vitaCard = makeCharacterCard(
            name = "विता जी (लाल साड़ी)",
            role = "AI होस्ट • लिपसिंक • डांस",
            imgRes = R.drawable.char_white,
            borderColor = "#FF4D8D",
            btnText = "विता जी लाइव करें"
        ) { startOverlay("vita", false) }

        val lpLeft = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 12 }
        val lpRight = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = 12 }
        charRow.addView(shishaCard, lpLeft)
        charRow.addView(vitaCard, lpRight)
        root.addView(charRow)

        // कंट्रोल पैनल कार्ड
        val controlBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            background = makeCardBg("#150E2D", "#4A3A7A", 24f)
        }

        val secTitle = TextView(this).apply {
            text = "⚡ लाइव स्ट्रीम और एनिमेशन कंट्रोल"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 18)
        }
        controlBox.addView(secTitle)

        controlBox.addView(makeActionButton("💃 हाई-बास डांस मोड चालू / बंद करें", "#6C2BD9") {
            sendServiceAction("ACTION_TOGGLE_DANCE")
        })

        controlBox.addView(makeActionButton("🎯 खिसकाएं (Move) / गेम टच लॉक करें", "#008080") {
            sendServiceAction("ACTION_TOGGLE_LOCK")
        })

        controlBox.addView(makeActionButton("⏹️ लाइव ओवरले और AI बंद करें (STOP)", "#C81E45") {
            stopService(Intent(this@MainActivity, FloatingCharacterService::class.java))
            Toast.makeText(this@MainActivity, "ओवरले बंद कर दिया गया", Toast.LENGTH_SHORT).show()
        })

        root.addView(controlBox)

        // कैसे इस्तेमाल करें गाइड
        val tipText = TextView(this).apply {
            text = "💡 टिप: लाइव चालू करने के बाद 'शीशा जी' या 'विता जी' नाम लेकर बोलें, और 4.5 सेकंड चुप रहने पर वह खुद दर्शकों से बात करेंगी।"
            textSize = 12f
            setTextColor(Color.parseColor("#A59BC7"))
            setPadding(8, 24, 8, 8)
        }
        root.addView(tipText)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun makeCharacterCard(
        name: String,
        role: String,
        imgRes: Int,
        borderColor: String,
        btnText: String,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 22, 18, 22)
            background = makeCardBg("#181033", borderColor, 24f)

            val img = ImageView(this@MainActivity).apply {
                setImageResource(imgRes)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(220, 300)
            }

            val tvName = TextView(this@MainActivity).apply {
                text = name
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, 12, 0, 4)
            }

            val tvRole = TextView(this@MainActivity).apply {
                text = role
                textSize = 11f
                setTextColor(Color.parseColor("#B8AED8"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 14)
            }

            val btn = Button(this@MainActivity).apply {
                text = btnText
                textSize = 12f
                isAllCaps = false
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.BLACK)
                background = makeCardBg(borderColor, borderColor, 16f)
                setOnClickListener { onClick() }
            }

            addView(img)
            addView(tvName)
            addView(tvRole)
            addView(btn)
        }
    }

    private fun makeActionButton(label: String, bgHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 14f
            isAllCaps = false
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = makeCardBg(bgHex, "#FFFFFF", 18f)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 16 }
            layoutParams = lp
            setPadding(24, 24, 24, 24)
            setOnClickListener { onClick() }
        }
    }

    private fun makeCardBg(fillHex: String, strokeHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }

    private fun sendServiceAction(actionName: String) {
        val intent = Intent(this, FloatingCharacterService::class.java).apply {
            action = actionName
        }
        startService(intent)
    }

    private fun startOverlay(character: String, dance: Boolean) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "कृपया दूसरे ऐप पर दिखाने की अनुमति दें", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val serviceIntent = Intent(this, FloatingCharacterService::class.java).apply {
            putExtra("CHARACTER", character)
            putExtra("DANCE", dance)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        Toast.makeText(this, "PRO AI ओवरले चालू हो गया! अब अपना गेम खोलें", Toast.LENGTH_SHORT).show()
    }
}
