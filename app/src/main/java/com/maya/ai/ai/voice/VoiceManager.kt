package com.maya.ai.ai.voice

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

sealed class TTSEvent {
    data object Ready : TTSEvent()
    data class Speaking(val text: String) : TTSEvent()
    data object Completed : TTSEvent()
    data class Error(val message: String) : TTSEvent()
}

class AudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun playFromUrlOrPath(source: String, onCompletion: (() -> Unit)? = null) {
        stop()
        try {
            val player = MediaPlayer().apply {
                setDataSource(source)
                setOnPreparedListener { mp ->
                    mp.start()
                }
                setOnCompletionListener { mp ->
                    mp.release()
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    onCompletion?.invoke()
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    onCompletion?.invoke()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            onCompletion?.invoke()
        }
    }

    fun stop() {
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) {
                    mp.stop()
                }
            } catch (_: Exception) {
            } finally {
                mp.release()
            }
        }
        mediaPlayer = null
    }

    fun release() {
        stop()
    }
}

class VoiceManager(
    private val context: Context,
    private val aiManager: Any? = null,
    private val preferencesManager: Any? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioPlayer = AudioPlayer()

    private val _ttsEvents = MutableStateFlow<TTSEvent?>(null)
    val ttsEvents: StateFlow<TTSEvent?> = _ttsEvents.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isWakeWordActive = MutableStateFlow(false)
    val isWakeWordActive: StateFlow<Boolean> = _isWakeWordActive.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val langResult = tts?.setLanguage(Locale("hi", "IN"))
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.US
                    }
                    isTtsInitialized = true
                    _ttsEvents.value = TTSEvent.Ready
                } else {
                    isTtsInitialized = false
                    _ttsEvents.value = TTSEvent.Error("TTS initialization failed with status: $status")
                }
            }
        } catch (e: Exception) {
            isTtsInitialized = false
            _ttsEvents.value = TTSEvent.Error(e.message ?: "Unable to initialize TTS")
        }
    }

    fun startWakeWordDetection() {
        _isWakeWordActive.value = true
    }

    fun stopWakeWordDetection() {
        _isWakeWordActive.value = false
    }

    fun startListening() {
        _isListening.value = true
    }

    fun stopListening() {
        _isListening.value = false
    }

    fun speak(text: String, utteranceId: String = "dholi_utterance") {
        if (text.isBlank()) return
        scope.launch {
            if (!isTtsInitialized || tts == null) {
                _ttsEvents.value = TTSEvent.Error("TTS is not ready yet")
                return@launch
            }
            _isSpeaking.value = true
            _ttsEvents.value = TTSEvent.Speaking(text)
            val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                _isSpeaking.value = false
                _ttsEvents.value = TTSEvent.Error("Failed to speak text")
            } else {
                _isSpeaking.value = false
                _ttsEvents.value = TTSEvent.Completed
            }
        }
    }

    fun playAudio(source: String) {
        scope.launch {
            _isSpeaking.value = true
            audioPlayer.playFromUrlOrPath(source) {
                _isSpeaking.value = false
                _ttsEvents.value = TTSEvent.Completed
            }
        }
    }

    fun stopAll() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        audioPlayer.stop()
        _isListening.value = false
        _isSpeaking.value = false
    }

    fun release() {
        stopAll()
        stopWakeWordDetection()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        audioPlayer.release()
        scope.cancel()
    }

    fun destroy() {
        release()
    }
}
