package com.mamasjo.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var onRecognized: ((String) -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening()
        } else {
            say("Izin mikrofon diperlukan untuk menggunakan perintah suara.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }

        setContent {
            MaterialTheme {
                JarvisScreen(
                    onListen = { callback -> requestMicAndListen(callback) },
                    onCommand = ::handleCommand
                )
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.forLanguageTag("id-ID")
        }
    }

    private fun say(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mamasjo-utterance")
    }

    private fun requestMicAndListen(callback: (String) -> Unit) {
        onRecognized = callback
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            say("Pengenalan suara tidak tersedia pada perangkat ini.")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Silakan ucapkan perintah")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val phrase = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                onRecognized?.invoke(phrase)
            }

            override fun onError(error: Int) {
                say("Maaf, suara belum tertangkap. Silakan coba lagi.")
            }

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        runCatching { recognizer.startListening(intent) }
            .onFailure { say("Tidak dapat memulai pengenalan suara. Coba lagi.") }
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.forLanguageTag("id-ID")).trim()

        val reply = when {
            command.contains("buka youtube") -> {
                if (launchPackage("com.google.android.youtube")) {
                    "Membuka YouTube."
                } else {
                    "YouTube tidak ditemukan di perangkat ini."
                }
            }

            command.contains("buka whatsapp") -> {
                if (launchPackage("com.whatsapp")) {
                    "Membuka WhatsApp."
                } else {
                    "WhatsApp tidak ditemukan di perangkat ini."
                }
            }

            command.contains("buka kamera") -> {
                val opened = runCatching {
                    startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                }.isSuccess
                if (opened) "Membuka kamera." else "Aplikasi kamera tidak tersedia."
            }

            command.contains("jam berapa") -> {
                "Sekarang pukul " + SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
                    .format(Date())
            }

            command.isBlank() -> "Saya belum menangkap perintah."

            else -> "Perintah diterima: $raw. Integrasi AI dan otomasi lanjutan belum diaktifkan."
        }

        say(reply)
    }

    private fun launchPackage(packageName: String): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return runCatching { startActivity(launchIntent) }.isSuccess
    }

    override fun onDestroy() {
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}

@Composable
private fun JarvisScreen(
    onListen: ((String) -> Unit) -> Unit,
    onCommand: (String) -> Unit
) {
    var command by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Siap menerima perintah suara.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("MAMASJO JARVIS", style = MaterialTheme.typography.headlineMedium)
        Text("Asisten suara Android • Prototype 0.1.1")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(status)
                Button(
                    onClick = {
                        status = "Mendengarkan…"
                        onListen { heard ->
                            command = heard
                            status = if (heard.isBlank()) {
                                "Perintah belum tertangkap."
                            } else {
                                "Terdeteksi: $heard"
                            }
                            onCommand(heard)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🎙 Mulai perintah suara")
                }
            }
        }

        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            label = { Text("Ketik perintah") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                onCommand(command)
                status = "Perintah diproses: $command"
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Jalankan")
        }

        Text("Contoh perintah")
        listOf("Buka YouTube", "Buka WhatsApp", "Buka kamera", "Jam berapa").forEach { example ->
            OutlinedButton(
                onClick = {
                    command = example
                    onCommand(example)
                    status = "Perintah diproses: $example"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(example)
            }
        }

        Text(
            "Fitur lanjutan: AI chat, MCP, otomasi lintas aplikasi, dan kontrol aksesibilitas " +
                "belum aktif. Aplikasi hanya menjalankan perintah yang tersedia dan diizinkan Android."
        )
    }
}
