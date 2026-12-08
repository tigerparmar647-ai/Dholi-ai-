package com.maya.ai.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsMessage
import com.maya.ai.data.datastore.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            messages.forEach { smsMessage ->
                handleIncomingSms(context, smsMessage)
            }
        }
    }

    private fun handleIncomingSms(context: Context, smsMessage: SmsMessage) {
        val sender = smsMessage.displayOriginatingAddress ?: "Unknown"
        val content = smsMessage.messageBody ?: ""
        if (content.isBlank()) return

        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            val preferencesManager = PreferencesManager(context)
            val autoReadEnabled = preferencesManager.autoReadSms.first()
            val mayaActive = preferencesManager.mayaActive.first()

            if (autoReadEnabled && mayaActive) {
                val message = "$sender se SMS aaya hai: $content"
                val speakIntent = Intent(context.applicationContext, VoiceAssistantService::class.java).apply {
                    action = VoiceAssistantService.ACTION_SPEAK
                    putExtra(VoiceAssistantService.EXTRA_TEXT, message)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.applicationContext.startForegroundService(speakIntent)
                } else {
                    context.applicationContext.startService(speakIntent)
                }
            }
        }
    }
}
