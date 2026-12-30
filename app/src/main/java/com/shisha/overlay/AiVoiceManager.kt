package com.shisha.overlay

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class AiVoiceManager(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isReady = false
    var activeCharacter = "shisha"
    var isAutoHostEnabled = true

    private val handler = Handler(Looper.getMainLooper())
    private var lastInteractionTime = System.currentTimeMillis()

    private val autoHostLinesShisha = listOf(
        "हेलो दोस्तों! स्वागत है आप सभी का हमारे लाइव गेमिंग स्ट्रीम में, वीडियो को लाइक जरूर कर देना!",
        "अरे वाह, गेम बहुत ज़बरदस्त चल रहा है! कमेंट में बताओ आप लोग कहाँ से देख रहे हो?",
        "शीशा जी लाइव है भाई लोग, चैनल को सब्सक्राइब करके बेल आइकन दबा दो!"
    )

    private val autoHostLinesVita = listOf(
        "नमस्ते गेमर्स! विता जी लाइव पर आपका स्वागत है, चैट में अपना नाम लिखो!",
        "क्या शानदार मुकाबला चल रहा है! दोस्तों स्ट्रीम को शेयर कर दो फटाफट!",
        "विता जी आपके साथ है, कोई भी गाना या सवाल हो तो कमेंट में बताओ!"
    )

    private val silenceChecker = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            if (isAutoHostEnabled && isReady && (now - lastInteractionTime) >= 4500L) {
                lastInteractionTime = now
                val lines = if (activeCharacter == "vita") autoHostLinesVita else autoHostLinesShisha
                speak(lines.random())
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN"))
            isReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            tts?.setPitch(1.15f)
            tts?.setSpeechRate(1.02f)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    handler.post { onSpeakingStateChanged(true) }
                }

                override fun onDone(utteranceId: String?) {
                    lastInteractionTime = System.currentTimeMillis()
                    handler.post { onSpeakingStateChanged(false) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handler.post { onSpeakingStateChanged(false) }
                }
            })

            handler.postDelayed(silenceChecker, 4500L)
        }
    }

    fun handleUserCommand(spokenText: String) {
        lastInteractionTime = System.currentTimeMillis()
        val text = spokenText.lowercase(Locale.getDefault())

        val calledShisha = text.contains("शीशा") || text.contains("shisha")
        val calledVita = text.contains("विता") || text.contains("vita")

        if (activeCharacter == "shisha") {
            if (calledVita && !calledShisha) {
                speak("मेरा नाम शीशा जी है! आज विता जी आराम कर रही हैं और उनकी जगह आज मैं शीशा जी आपके साथ लाइव स्ट्रीम पर हूँ।")
                return
            }
            if (!calledShisha) return
        } else {
            if (calledShisha && !calledVita) {
                speak("मेरा नाम विता जी है! आज शीशा जी आराम कर रही हैं और उनकी जगह आज मैं विता जी आपके साथ लाइव स्ट्रीम पर हूँ।")
                return
            }
            if (!calledVita) return
        }

        val reply = when {
            text.contains("कैसे हो") || text.contains("कैसी हो") -> "मैं बिल्कुल बढ़िया हूँ मनीष भाई! बताओ आज गेम में कौन-सा धमाका करना है?"
            text.contains("डांस") || text.contains("नाचो") -> "चलो डीजे की बीट पर डांस शुरू करते हैं! नोटिफिकेशन से डांस मोड चालू कर दो।"
            text.contains("बाय") || text.contains("चुप") -> {
                isAutoHostEnabled = false
                "ठीक है भाई, अब मैं शांत रहूँगी। जब जरूरत हो तो मेरा नाम लेकर बुला लेना!"
            }
            else -> "जी बोलो मनीष भाई, मैं सुन रही हूँ! गेम पर पूरा ध्यान रखो, मैं संभाल लूँगी।"
        }
        speak(reply)
    }

    fun speak(message: String) {
        if (!isReady) return
        lastInteractionTime = System.currentTimeMillis()
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "shisha_vita_utt")
    }

    fun shutdown() {
        handler.removeCallbacks(silenceChecker)
        tts?.stop()
        tts?.shutdown()
    }
}
