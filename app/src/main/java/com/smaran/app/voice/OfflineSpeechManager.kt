package com.smaran.app.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SpeechState {
    data object Idle : SpeechState
    data class Listening(val partialText: String = "") : SpeechState
    data class Error(
        val message: String,
        val isLanguageUnavailable: Boolean = false,
    ) : SpeechState
}

class OfflineSpeechManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var onResultCallback: ((String) -> Unit)? = null

    private val _state = MutableStateFlow<SpeechState>(SpeechState.Idle)
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private val recognitionListener = createListener()

    private fun runOnMainThread(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun getOrCreateRecognizer(): SpeechRecognizer {
        speechRecognizer?.let { return it }

        val appContext = context.applicationContext
        val newRecognizer = if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        newRecognizer.setRecognitionListener(recognitionListener)
        speechRecognizer = newRecognizer
        return newRecognizer
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun createRecognizerIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_TAG)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LANGUAGE_TAG)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
    }

    fun startListening(onResult: (String) -> Unit) {
        runOnMainThread {
            onResultCallback = onResult

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = SpeechState.Error("Speech recognition is not available on this device.")
                return@runOnMainThread
            }

            // Reuse single SpeechRecognizer: cancel any ongoing session before starting
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }

            val recognizer = getOrCreateRecognizer()
            val intent = createRecognizerIntent()

            _state.value = SpeechState.Listening(partialText = "")
            try {
                recognizer.startListening(intent)
            } catch (e: Exception) {
                _state.value = SpeechState.Error(e.message ?: "Failed to start speech recognition.")
            }
        }
    }

    fun downloadLanguageModel() {
        runOnMainThread {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                _state.value = SpeechState.Error(
                    message = "Model download is not supported on this Android version.",
                    isLanguageUnavailable = false,
                )
                return@runOnMainThread
            }

            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }

            val recognizer = getOrCreateRecognizer()
            val intent = createRecognizerIntent()

            _state.value = SpeechState.Listening(partialText = "Requesting $LANGUAGE_TAG model download...")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val executor = ContextCompat.getMainExecutor(context)
                recognizer.triggerModelDownload(
                    intent,
                    executor,
                    object : ModelDownloadListener {
                        override fun onProgress(completedPercent: Int) {
                            _state.value = SpeechState.Listening(
                                partialText = "Downloading language pack: $completedPercent%...",
                            )
                        }

                        override fun onSuccess() {
                            _state.value = SpeechState.Idle
                            onResultCallback?.let { callback ->
                                startListening(callback)
                            }
                        }

                        override fun onScheduled() {
                            _state.value = SpeechState.Listening(
                                partialText = "Download scheduled. Tap Retry once ready.",
                            )
                        }

                        override fun onError(error: Int) {
                            _state.value = SpeechState.Error(
                                message = "Failed to download language pack (Code $error).",
                                isLanguageUnavailable = true,
                            )
                        }
                    },
                )
            } else {
                recognizer.triggerModelDownload(intent)
                _state.value = SpeechState.Listening(
                    partialText = "Download triggered. Tap Retry once downloaded.",
                )
            }
        }
    }

    fun stopListening() {
        runOnMainThread {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
        }
    }

    fun cancel() {
        runOnMainThread {
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _state.value = SpeechState.Idle
        }
    }

    fun destroy() {
        runOnMainThread {
            destroyRecognizer()
            _state.value = SpeechState.Idle
        }
    }

    private fun createListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = SpeechState.Listening(partialText = "")
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                // Only destroy and recreate on ERROR_SERVER_DISCONNECTED (11)
                if (error == ERROR_SERVER_DISCONNECTED) {
                    Log.d(TAG, "ERROR_SERVER_DISCONNECTED (11) received. Destroying recognizer.")
                    destroyRecognizer()
                } else {
                    try {
                        speechRecognizer?.cancel()
                    } catch (_: Exception) {
                    }
                }

                val isLanguageUnavailable = (error == ERROR_LANGUAGE_UNAVAILABLE)

                val message = when (error) {
                    ERROR_LANGUAGE_UNAVAILABLE ->
                        "Offline English (India) pack not downloaded."
                    ERROR_LANGUAGE_NOT_SUPPORTED ->
                        "English (India) is not supported for offline speech recognition on this device."
                    ERROR_SERVER_DISCONNECTED ->
                        "Speech service disconnected. Please try again."
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_CLIENT -> "Speech recognition client error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network error during speech recognition."
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please try again."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please try again."
                    SpeechRecognizer.ERROR_SERVER -> "Server error."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Please speak closer to the mic."
                    else -> "Speech recognition error ($error)."
                }
                _state.value = SpeechState.Error(
                    message = message,
                    isLanguageUnavailable = isLanguageUnavailable,
                )
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val recognizedText = matches?.firstOrNull()?.trim().orEmpty()
                if (recognizedText.isNotEmpty()) {
                    onResultCallback?.invoke(recognizedText)
                }
                _state.value = SpeechState.Idle
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partialMatches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partialText = partialMatches?.firstOrNull()?.trim().orEmpty()
                if (partialText.isNotEmpty()) {
                    _state.value = SpeechState.Listening(partialText = partialText)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    companion object {
        const val LANGUAGE_TAG = "en-IN"
        private const val TAG = "SmaranSTT"
        private const val ERROR_SERVER_DISCONNECTED = 11
        private const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
        private const val ERROR_LANGUAGE_UNAVAILABLE = 13
    }
}
