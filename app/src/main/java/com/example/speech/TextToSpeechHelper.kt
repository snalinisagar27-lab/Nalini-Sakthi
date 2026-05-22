package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class TextToSpeechHelper(context: Context, onInitSuccess: () -> Unit) {
    private var tts: TextToSpeech? = null
    var isInitialized = false
        private set

    init {
        try {
            val pm = context.packageManager
            val ttsIntent = Intent("android.intent.action.TTS_SERVICE")
            val resolveInfos = pm.queryIntentServices(ttsIntent, 0)
            if (resolveInfos.isNullOrEmpty()) {
                Log.w("TextToSpeechHelper", "No TTS engine service implemented/installed in the system package manager. Disabling TTS safely to prevent crashes.")
            } else {
                tts = TextToSpeech(context.applicationContext) { status ->
                    try {
                        if (status == TextToSpeech.SUCCESS) {
                            tts?.language = Locale.US
                            isInitialized = true
                            Handler(Looper.getMainLooper()).post {
                                onInitSuccess()
                            }
                        }
                    } catch (t: Throwable) {
                        Log.e("TextToSpeechHelper", "TTS listener processing failed: ${t.message}")
                    }
                }
            }
        } catch (e: Throwable) {
            Log.e("TextToSpeechHelper", "TTS initialization failed: ${e.message}")
        }
    }

    fun speak(text: String, onStart: () -> Unit = {}, onDone: () -> Unit = {}) {
        if (!isInitialized) return
        val mainHandler = Handler(Looper.getMainLooper())
        try {
            tts?.apply {
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { onStart() }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { onDone() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { onDone() }
                    }
                })
                speak(text, TextToSpeech.QUEUE_FLUSH, null, "INTERVIEW_TTS_ID")
            }
        } catch (e: Throwable) {
            Log.e("TextToSpeechHelper", "TTS speak failed: ${e.message}")
            mainHandler.post { onDone() }
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Throwable) {
            Log.e("TextToSpeechHelper", "TTS stop failed: ${e.message}")
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Throwable) {
            Log.e("TextToSpeechHelper", "TTS shutdown failed: ${e.message}")
        }
    }
}
