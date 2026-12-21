package com.zuri.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zuri.ai.actions.AndroidActionExecutor
import com.zuri.ai.ai.GeminiBackendClient
import com.zuri.ai.memory.EncryptedMemoryStore
import com.zuri.ai.ui.ZuriOrbCanvas
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var memoryStore: EncryptedMemoryStore
    private lateinit var actionExecutor: AndroidActionExecutor
    private lateinit var backendClient: GeminiBackendClient
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled cleanly on next mic tap */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        memoryStore = EncryptedMemoryStore(this)
        actionExecutor = AndroidActionExecutor(this)
        backendClient = GeminiBackendClient()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale("hi", "IN")
        }

        setContent {
            val scope = rememberCoroutineScope()
            var listening by remember { mutableStateOf(false) }
            var thinking by remember { mutableStateOf(false) }
            var reply by remember { mutableStateOf("Tap the microphone to talk to ZURI in Hindi, Hinglish, or English.") }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF06070D))
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(24.dp))
                        Text("ZURI AI", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("Your Personal Intelligence", color = Color(0xFF94A3B8), fontSize = 13.sp)
                    }

                    ZuriOrbCanvas(isListening = listening, isThinking = thinking)

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(reply, color = Color(0xFFE2E8F0), fontSize = 15.sp)
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = {
                                if (listening) {
                                    speechRecognizer?.stopListening()
                                    listening = false
                                    return@Button
                                }
                                if (!SpeechRecognizer.isRecognitionAvailable(this@MainActivity)) {
                                    reply = "इस डिवाइस पर Speech Recognition उपलब्ध नहीं है।"
                                    return@Button
                                }
                                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO)
                                    != PackageManager.PERMISSION_GRANTED
                                ) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    return@Button
                                }
                                startVoiceCapture(
                                    onState = { listening = it },
                                    onResult = { spoken ->
                                        thinking = true
                                        scope.launch {
                                            val result = backendClient.sendMessage(
                                                message = spoken,
                                                memories = memoryStore.loadMemories(),
                                                batterySummary = actionExecutor.getBatterySummary()
                                            )
                                            thinking = false
                                            result.onSuccess {
                                                reply = it.text
                                                tts?.speak(it.text, TextToSpeech.QUEUE_FLUSH, null, "zuri-tts")
                                            }.onFailure { err ->
                                                reply = err.message ?: "Request failed."
                                            }
                                        }
                                    }
                                )
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                            modifier = Modifier.size(76.dp)
                        ) {
                            Text(if (listening) "Stop" else "Mic", color = Color(0xFF06070D), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    private fun startVoiceCapture(onState: (Boolean) -> Unit, onResult: (String) -> Unit) {
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onState(true)
            override fun onEndOfSpeech() = onState(false)
            override fun onError(error: Int) {
                onState(false)
            }
            override fun onResults(results: Bundle?) {
                onState(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) onResult(text)
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        }
        speechRecognizer?.startListening(intent)
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
