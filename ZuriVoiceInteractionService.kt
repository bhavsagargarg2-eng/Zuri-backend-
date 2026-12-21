package com.zuri.ai.assistant

import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import com.zuri.ai.MainActivity
import java.util.Locale

class ZuriVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        // System marks ZURI ready when selected as the Default Digital Assistant.
        // Note: Always-on DSP hotword requires privileged OEM CAPTURE_AUDIO_HOTWORD permission.
    }
}

class ZuriVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return ZuriVoiceInteractionSession(this)
    }
}

class ZuriVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {
    private var tts: TextToSpeech? = null

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("hi", "IN")
            }
        }
    }

    override fun onHandleAssist(state: AssistState) {
        super.onHandleAssist(state)
        // Open ZURI AI assistant screen when user invokes default assistant gesture
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("extra_start_listening", true)
        }
        context.startActivity(intent)
        hide()
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
