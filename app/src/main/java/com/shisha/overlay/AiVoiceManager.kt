package com.shisha.overlay

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class AiVoiceManager(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private val geminiApiKey = "AIzaSyDB6N6JoVDj5N8tCiVLNQg2gqTO8JPP61bUOqKLG-NxsaltrIA"

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isReady = false
    var activeCharacter = "shisha"
    var isAutoHostEnabled = true

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private var lastInteractionTime = System.currentTimeMillis()
    private var isBusy = false

    private val silenceChecker = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            if (isAutoHostEnabled && isReady && !isBusy && (now - lastInteractionTime) >= 12000L) {
                lastInteractionTime = now
                askGemini("लाइव स्ट्रीम में 12 सेकंड से सन्नाटा है। दर्शकों या मनीष भाई से एक छोटी, मज़ेदार और बिल्कुल नई बात बोलो।")
            }
            handler.postDelayed(this, 1500L)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN"))
            isReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            tts?.setPitch(1.15f)
            tts?.setSpeechRate(1.03f)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isBusy = true
                    handler.post { onSpeakingStateChanged(true) }
                }

                override fun onDone(utteranceId: String?) {
                    isBusy = false
                    lastInteractionTime = System.currentTimeMillis()
                    handler.post { onSpeakingStateChanged(false) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isBusy = false
                    handler.post { onSpeakingStateChanged(false) }
                }
            })

            handler.postDelayed(silenceChecker, 8000L)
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

        if (text.contains("चुप") || text.contains("शांत")) {
            isAutoHostEnabled = false
            speak("ठीक है मनीष भाई, अब मैं शांत रहूँगी। जब जरूरत हो तो मेरा नाम लेकर बुला लेना!")
            return
        }

        askGemini("मनीष भाई ने तुमसे कहा: '$spokenText'। इसका छोटा (1 से 2 वाक्य में) और स्वाभाविक हिंदी में जवाब दो।")
    }

    private fun askGemini(prompt: String) {
        if (geminiApiKey.isBlank()) return
        isBusy = true
        val charName = if (activeCharacter == "vita") "विता जी" else "शीशा जी"
        val systemInstruction = "तुम $charName हो, मनीष भाई (DJ Kalika MK) की प्यारी और स्मार्ट भारतीय गेमिंग AI साथी। तुम PUBG और Free Fire लाइव स्ट्रीम पर मदद करती हो। हमेशा असली लड़की की तरह स्वाभाविक, दोस्ताना हिंदी में 1-2 छोटे वाक्यों में जवाब दो, कभी एक ही बात मत दोहराना।"

        executor.execute {
            try {
                val host = "generativelanguage." + "googleapis.com"
                val endpoint = "https://$host/v1beta/models/gemini-2.0-flash:generateContent?key=$geminiApiKey"
                val url = URL(endpoint)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 10000
                    readTimeout = 10000
                }

                val body = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", "$systemInstruction\n\n$prompt")
                                })
                            })
                        })
                    })
                }

                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                if (conn.responseCode == 200) {
                    val responseStr = conn.inputStream.bufferedReader().readText()
                    val json = JSONObject(responseStr)
                    val replyText = json.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                        .replace("*", "")
                        .trim()

                    handler.post {
                        isBusy = false
                        speak(replyText)
                    }
                } else {
                    handler.post {
                        isBusy = false
                        speak("नेटवर्क थोड़ा धीमा है मनीष भाई, एक बार फिर से बोलो!")
                    }
                }
            } catch (_: Exception) {
                handler.post {
                    isBusy = false
                }
            }
        }
    }

    fun speak(message: String) {
        if (!isReady) return
        lastInteractionTime = System.currentTimeMillis()
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "shisha_vita_utt")
    }

    fun shutdown() {
        handler.removeCallbacks(silenceChecker)
        executor.shutdownNow()
        tts?.stop()
        tts?.shutdown()
    }
}
