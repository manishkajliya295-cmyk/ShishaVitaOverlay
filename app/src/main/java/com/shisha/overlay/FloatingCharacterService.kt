package com.shisha.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat

class FloatingCharacterService : Service() {

    private lateinit var windowManager: WindowManager
    private var containerView: FrameLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private var isTouchThroughLocked = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ACTION_TOGGLE_LOCK") {
            toggleTouchThrough()
            return START_STICKY
        }

        val charType = intent?.getStringExtra("CHARACTER") ?: "shisha"
        startForegroundNotification()
        showFloatingCharacter(charType)
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "shisha_vita_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "SHISHA JI & VITA JI Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val toggleIntent = Intent(this, FloatingCharacterService::class.java).apply {
            action = "ACTION_TOGGLE_LOCK"
        }
        val pendingToggle = PendingIntent.getService(
            this, 0, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (isTouchThroughLocked) {
            "गेम मोड लॉक है (अनलॉक करने के लिए टैप करें)"
        } else {
            "कैरेक्टर को खींचें या ज़ूम करें (गेम बटन के लिए लॉक करें)"
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("शीशा जी / विता जी लाइव")
            .setContentText(statusText)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(android.R.drawable.ic_lock_lock, "Lock / Unlock Touch", pendingToggle)
            .build()

        startForeground(101, notification)
    }

    private fun showFloatingCharacter(charType: String) {
        removeCharacter()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val resId = if (charType == "vita") R.drawable.char_red else R.drawable.char_white
        val physicsView = CharacterPhysicsView(this, resId)

        containerView = FrameLayout(this).apply {
            addView(physicsView)
        }

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            360,
            640,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 180
        }

        setupDragAndZoom(containerView!!)
        windowManager.addView(containerView, params)
    }

    private fun setupDragAndZoom(view: FrameLayout) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        val scaleDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                params.width = (params.width * factor).toInt().coerceIn(180, 900)
                params.height = (params.height * factor).toInt().coerceIn(320, 1500)
                windowManager.updateViewLayout(view, params)
                return true
            }
        })

        view.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress) {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(view, params)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun toggleTouchThrough() {
        isTouchThroughLocked = !isTouchThroughLocked
        containerView?.let { view ->
            params.flags = if (isTouchThroughLocked) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
            windowManager.updateViewLayout(view, params)
        }
        startForegroundNotification()
    }

    private fun removeCharacter() {
        containerView?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
        containerView = null
    }

    override fun onDestroy() {
        removeCharacter()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
