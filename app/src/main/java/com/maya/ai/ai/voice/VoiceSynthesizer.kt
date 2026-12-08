package com.maya.ai.ai.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class VoiceSynthesizer(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val eventChannel = Channel<TTSEvent>(Channel.BUFFERED)

    val events: Flow<TTSEvent> = eventChannel.receiveAsFlow()

    fun initialize(onInitialized: (Boolean) -> Unit) {
        tts = TextToSpeech(context) { status ->
            isInitialized = status == TextToSpeech.SUCCESS
            if (isInitialized) {
                tts?.language = Locale("hi", "IN")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        eventChannel.trySend(TTSEvent.Started(utteranceId ?: ""))
                    }

                    override fun onDone(utteranceId: String?) {
                        eventChannel.trySend(TTSEvent.Completed(utteranceId ?: ""))
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        eventChannel.trySend(TTSEvent.Error(utteranceId ?: "", "TTS Error"))
                    }
                })
            }
            onInitialized(isInitialized)
        }
    }

    fun speak(
        text: String,
        language: String = "hi-IN",
        speed: Float = 1.0f,
        utteranceId: String = "maya_${System.currentTimeMillis()}"
    ) {
        if (!isInitialized || tts == null) {
            eventChannel.trySend(TTSEvent.Error(utteranceId, "TTS not initialized"))
            return
        }

        val locale = when (language.lowercase(Locale.ROOT)) {
            "hi", "hi-in", "hinglish" -> Locale("hi", "IN")
            "bn", "bn-bd", "bn-in" -> Locale("bn", "IN")
            "en-gb" -> Locale.UK
            "en", "en-us" -> Locale.US
            else -> Locale("hi", "IN")
        }

        tts?.apply {
            val result = setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                eventChannel.trySend(TTSEvent.Error(utteranceId, "Language not supported: $language"))
                return
            }
            setSpeechRate(speed)
            speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        eventChannel.close()
    }

    fun isSpeaking(): Boolean {
        return tts?.isSpeaking ?: false
    }

    fun getAvailableLanguages(): Set<Locale>? {
        return tts?.availableLanguages
    }

    sealed class TTSEvent {
        data class Started(val utteranceId: String) : TTSEvent()
        data class Completed(val utteranceId: String) : TTSEvent()
        data class Error(val utteranceId: String, val message: String) : TTSEvent()
    }

    /**
     * Audio player supporting both encoded audio bytes (e.g., MP3 from Cartesia)
     * and raw 16-bit PCM audio streams.
     */
    class AudioPlayer(private val appContext: Context) {
        private var audioTrack: AudioTrack? = null
        private var mediaPlayer: MediaPlayer? = null
        private var tempAudioFile: File? = null

        fun playEncodedAudio(audioData: ByteArray, onCompletion: (() -> Unit)? = null) {
            stop()
            try {
                val tempFile = File.createTempFile("maya_tts_", ".mp3", appContext.cacheDir)
                FileOutputStream(tempFile).use { it.write(audioData) }
                tempAudioFile = tempFile

                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(tempFile.absolutePath)
                    setOnCompletionListener {
                        stop()
                        onCompletion?.invoke()
                    }
                    setOnErrorListener { _, _, _ ->
                        stop()
                        onCompletion?.invoke()
                        true
                    }
                    prepare()
                    start()
                }
            } catch (_: Exception) {
                stop()
                onCompletion?.invoke()
            }
        }

        fun playPcm16(pcmData: ByteArray, sampleRate: Int = 24000) {
            stopPcm()
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufferSize <= 0) return

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBufferSize, pcmData.size))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack = track
            track.write(pcmData, 0, pcmData.size)
            track.play()
        }

        private fun stopPcm() {
            try {
                audioTrack?.stop()
                audioTrack?.release()
            } catch (_: Exception) {
            } finally {
                audioTrack = null
            }
        }

        fun stop() {
            stopPcm()
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {
            } finally {
                mediaPlayer = null
                tempAudioFile?.delete()
                tempAudioFile = null
            }
        }

        fun isPlaying(): Boolean {
            val mpPlaying = try {
                mediaPlayer?.isPlaying == true
            } catch (_: Exception) {
                false
            }
            val atPlaying = audioTrack?.playState == AudioTrack.PLAYSTATE_PLAYING
            return mpPlaying || atPlaying
        }
    }
}
