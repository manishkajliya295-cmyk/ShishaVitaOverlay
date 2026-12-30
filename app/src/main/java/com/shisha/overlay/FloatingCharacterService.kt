package com.shisha.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat

class FloatingCharacterService : Service() {

    private lateinit var windowManager: WindowManager
    private var containerView: FrameLayout? = null
    private var physicsView: CharacterPhysicsView? = null
    private lateinit var params: WindowManager.LayoutParams
    private var isTouchThroughLocked = true
    private var isDancing = false

    private var aiVoice: AiVoiceManager? = null
    private var speechRecognizer: SpeechRecognizer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ACTION_TOGGLE_LOCK" -> {
                toggleTouchThrough()
                return START_STICKY
            }
            "ACTION_TOGGLE_DANCE" -> {
                isDancing = !isDancing
                physicsView?.isDancing = isDancing
                startForegroundNotification()
                return START_STICKY
            }
        }

        val charType = intent?.getStringExtra("CHARACTER") ?: "shisha"
        isDancing = intent?.getBooleanExtra("DANCE", false) ?: false

        if (aiVoice == null) {
            aiVoice = AiVoiceManager(this) { isTalking ->
                physicsView?.isTalking = isTalking
            }
        }
        aiVoice?.activeCharacter = charType
        aiVoice?.isAutoHostEnabled = true

        startForegroundNotification()
        showFloatingCharacter(charType)
        startListeningLoop()

        val greet = if (charType == "vita") {
            "नमस्ते मनीष भाई! विता जी लाइव पर तैयार है।"
        } else {
            "हेलो मनीष भाई! शीशा जी लाइव पर तैयार है।"
        }
        aiVoice?.speak(greet)

        return START_STICKY
    }

    private fun startListeningLoop() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) return
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) { restartListening() }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            aiVoice?.handleUserCommand(matches[0])
                        }
                        restartListening()
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            restartListening()
        } catch (_: Exception) {}
    }

    private fun restartListening() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            }
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {}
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

        val toggleLockIntent = Intent(this, FloatingCharacterService::class.java).apply {
            action = "ACTION_TOGGLE_LOCK"
        }
        val pendingLock = PendingIntent.getService(
            this, 0, toggleLockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleDanceIntent = Intent(this, FloatingCharacterService::class.java).apply {
            action = "ACTION_TOGGLE_DANCE"
        }
        val pendingDance = PendingIntent.getService(
            this, 1, toggleDanceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lockLabel = if (isTouchThroughLocked) "Move / Resize (खिसकाएं)" else "Lock Game Touch (लॉक करें)"
        val danceLabel = if (isDancing) "Stop Dance (शांत करें)" else "Dance Mode (नचाएं)"

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("शीशा जी & विता जी AI लाइव")
            .setContentText("गेम बटन चालू हैं • बोलकर बुलाएं या Dance दबाएं")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(android.R.drawable.ic_menu_crop, lockLabel, pendingLock)
            .addAction(android.R.drawable.ic_media_ff, danceLabel, pendingDance)
            .build()

        startForeground(101, notification)
    }

    private fun showFloatingCharacter(charType: String) {
        removeCharacter()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val resId = if (charType == "vita") R.drawable.char_white else R.drawable.char_red
        physicsView = CharacterPhysicsView(this, resId).apply {
            this.isDancing = this@FloatingCharacterService.isDancing
        }

        containerView = FrameLayout(this).apply {
            addView(physicsView)
        }

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val initialFlags = if (isTouchThroughLocked) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        params = WindowManager.LayoutParams(
            360,
            640,
            layoutFlag,
            initialFlags,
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
        physicsView = null
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        aiVoice?.shutdown()
        removeCharacter()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
