package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

class SpeechRecognizerHelper(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val recognizerIntent: Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }

    private var onResultCallback: ((String) -> Unit)? = null
    private var onPartialResultCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null
    private var onSpeakingVolumeCallback: ((Float) -> Unit)? = null

    init {
        Log.d("SpeechRecognizerHelper", "Created helper. Deferred initialization.")
    }

    private fun checkOrInitRecognizer(onError: (String) -> Unit): Boolean {
        if (speechRecognizer != null) return true

        try {
            val appContext = context.applicationContext
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                onError("Voice recognition is not available or disabled on this device.")
                return false
            }

            // Verify a package exists to handle speech recognition to prevent crashing in hollow/stubbed micro-images (e.g. emulators)
            try {
                val pm = appContext.packageManager
                val services = pm.queryIntentServices(
                    Intent("android.speech.RecognitionService"),
                    0
                )
                if (services.isNullOrEmpty()) {
                    Log.w("SpeechRecognizerHelper", "No system package implements android.speech.RecognitionService. Blocking to prevent unrecoverable binder crashes.")
                    onError("Local voice recognition service is not installed on this device configuration. Please type your responses.")
                    return false
                }
            } catch (t: Throwable) {
                Log.e("SpeechRecognizerHelper", "Failed to query recognition services: ${t.message}")
            }

            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    val mainHandler = Handler(Looper.getMainLooper())
                    private var lastRmsdB = -1f
                    private var lastRmsUpdateTime = 0L

                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        if (rmsdB.isNaN() || rmsdB.isInfinite()) return
                        val currentTime = System.currentTimeMillis()
                        // Throttle rapid mic volume updates on UI to avoid message-queue flooding
                        if (currentTime - lastRmsUpdateTime > 60L && Math.abs(rmsdB - lastRmsdB) > 1.2f) {
                            lastRmsdB = rmsdB
                            lastRmsUpdateTime = currentTime
                            mainHandler.post {
                                onSpeakingVolumeCallback?.invoke(rmsdB)
                            }
                        }
                    }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Speech recognizer client error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permissions missing"
                            SpeechRecognizer.ERROR_NETWORK -> "Network issue"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timed out"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech found"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic system busy, retry"
                            SpeechRecognizer.ERROR_SERVER -> "Voice server issue"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timed out"
                            else -> "Mic issue ($error)"
                        }
                        mainHandler.post {
                            onErrorCallback?.invoke(message)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            val firstMatch = matches[0]
                            mainHandler.post {
                                onResultCallback?.invoke(firstMatch)
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            val firstMatch = matches[0]
                            mainHandler.post {
                                onPartialResultCallback?.invoke(firstMatch)
                            }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            return true
        } catch (e: Throwable) {
            Log.e("SpeechRecognizerHelper", "Failed to create speech recognizer safely: ${e.message}")
            onError("Voice recognition is not supported on this device setup.")
            return false
        }
    }

    fun startListening(
        onResult: (String) -> Unit,
        onPartialResult: (String) -> Unit = {},
        onError: (String) -> Unit = {},
        onVolumeChanged: (Float) -> Unit = {}
    ) {
        onResultCallback = onResult
        onPartialResultCallback = onPartialResult
        onErrorCallback = onError
        onSpeakingVolumeCallback = onVolumeChanged

        Handler(Looper.getMainLooper()).post {
            try {
                if (checkOrInitRecognizer(onError)) {
                    speechRecognizer?.startListening(recognizerIntent)
                }
            } catch (e: Throwable) {
                Log.e("SpeechRecognizerHelper", "Error in startListening: ${e.message}")
                onError("Could not start voice session: ${e.message}")
            }
        }
    }

    fun stopListening() {
        Handler(Looper.getMainLooper()).post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Throwable) {
                Log.e("SpeechRecognizerHelper", "Error in stopListening: ${e.message}")
            }
        }
    }

    fun destroy() {
        Handler(Looper.getMainLooper()).post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (e: Throwable) {
                Log.e("SpeechRecognizerHelper", "Error in destroy: ${e.message}")
            }
        }
    }
}
