package com.mamasjo.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var onRecognized: ((String) -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) startListening() }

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
                    onCommand = { handleCommand(it) }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("id", "ID")
    }

    private fun say(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mamasjo-utterance")
    }

    private fun requestMicAndListen(callback: (String) -> Unit) {
        onRecognized = callback
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED) startListening()
        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startListening() {
        val recognizer = speechRecognizer ?: run { say("Pengenalan suara tidak tersedia."); return }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Silakan ucapkan perintah")
        }
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                onRecognized?.invoke(phrase)
            }
            override fun onError(error: Int) { say("Maaf, suara belum tertangkap. Coba lagi.") }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale("id", "ID")).trim()
        val reply = when {
            command.contains("buka youtube") -> {
                launchPackage("com.google.android.youtube")
                "Membuka YouTube."
            }
            command.contains("buka whatsapp") -> {
                launchPackage("com.whatsapp")
                "Membuka WhatsApp."
            }
            command.contains("buka kamera") -> {
                runCatching { startActivity(Intent("android.media.action.IMAGE_CAPTURE")) }
                "Membuka kamera."
            }
            command.contains("jam berapa") -> "Sekarang pukul " +
                java.text.SimpleDateFormat("HH:mm", Locale("id", "ID")).format(java.util.Date())
            command.isBlank() -> "Saya belum menangkap perintah."
            else -> "Perintah diterima: $raw. Integrasi AI dan otomasi lanjutan belum diaktifkan."
        }
        say(reply)
    }

    private fun launchPackage(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch) else say("Aplikasi tidak ditemukan.")
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("MAMASJO JARVIS", style = MaterialTheme.typography.headlineMedium)
        Text("Asisten suara Android • Prototype 0.1.0")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(status)
                Button(onClick = { status = "Mendengarkan…"; onListen { heard -> command = heard; status = "Terdeteksi: $heard"; onCommand(heard) } }, modifier = Modifier.fillMaxWidth()) {
                    Text("🎙 Mulai perintah suara")
                }
            }
        }
        OutlinedTextField(value = command, onValueChange = { command = it },
            label = { Text("Ketik perintah") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onCommand(command); status = "Perintah diproses: $command" },
            modifier = Modifier.fillMaxWidth()) { Text("Jalankan") }
        Text("Contoh perintah")
        listOf("Buka YouTube", "Buka WhatsApp", "Buka kamera", "Jam berapa").forEach {
            OutlinedButton(onClick = { command = it; onCommand(it); status = "Perintah diproses: $it" },
                modifier = Modifier.fillMaxWidth()) { Text(it) }
        }
        Text("Fitur lanjutan: AI chat, MCP, otomasi lintas aplikasi, dan kontrol aksesibilitas akan ditambahkan bertahap dengan izin dan persetujuan pengguna.")
    }
}
