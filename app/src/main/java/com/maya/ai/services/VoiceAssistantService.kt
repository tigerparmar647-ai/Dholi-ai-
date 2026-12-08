package com.maya.ai.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.maya.ai.R
import com.maya.ai.ai.AIManager
import com.maya.ai.ai.voice.VoiceManager
import com.maya.ai.data.datastore.PreferencesManager
import com.maya.ai.presentation.main.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VoiceAssistantService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var voiceManager: VoiceManager
    private lateinit var preferencesManager: PreferencesManager

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "maya_voice_assistant"
        const val ACTION_START_LISTENING = "START_LISTENING"
        const val ACTION_STOP_LISTENING = "STOP_LISTENING"
        const val ACTION_SPEAK = "SPEAK"
        const val ACTION_TOGGLE_MAYA = "TOGGLE_MAYA"
        const val EXTRA_TEXT = "text"
    }

    override fun onCreate() {
        super.onCreate()
        preferencesManager = PreferencesManager(this)
        val aiManager = AIManager(this, preferencesManager)
        voiceManager = VoiceManager(this, aiManager, preferencesManager)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        scope.launch {
            val mayaActive = preferencesManager.mayaActive.first()
            if (mayaActive) {
                voiceManager.startWakeWordDetection()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_LISTENING -> {
                voiceManager.startListening()
            }
            ACTION_STOP_LISTENING -> {
                voiceManager.stopListening()
            }
            ACTION_SPEAK -> {
                val textToSpeak = intent.getStringExtra(EXTRA_TEXT)?.trim()
                if (!textToSpeak.isNullOrEmpty()) {
                    scope.launch {
                        val mayaActive = preferencesManager.mayaActive.first()
                        val ttsEnabled = preferencesManager.ttsEnabled.first()
                        if (mayaActive && ttsEnabled) {
                            voiceManager.speak(textToSpeak)
                        }
                    }
                }
            }
            ACTION_TOGGLE_MAYA -> {
                scope.launch {
                    val currentState = preferencesManager.mayaActive.first()
                    val nextState = !currentState
                    preferencesManager.setMayaActive(nextState)
                    if (nextState) {
                        voiceManager.startWakeWordDetection()
                    } else {
                        voiceManager.stopWakeWordDetection()
                    }
                    updateNotification()
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceManager.destroy()
        scope.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dholi Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Dholi AI voice assistant service"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, VoiceAssistantService::class.java).apply {
            action = ACTION_TOGGLE_MAYA
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Dholi AI")
            .setContentText("Voice assistant is running")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_launcher_foreground,
                "Toggle Dholi",
                togglePendingIntent
            )
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, createNotification())
    }
}
