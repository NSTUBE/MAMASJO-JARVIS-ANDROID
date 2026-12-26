package com.mamasjo.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import java.util.Locale

class JarvisVoiceService : Service(), TextToSpeech.OnInitListener {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var listening = false
    private var restarting = false

    companion object {
        const val ACTION_START = "com.mamasjo.jarvis.action.START_VOICE"
        const val ACTION_STOP = "com.mamasjo.jarvis.action.STOP_VOICE"
        private const val CHANNEL_ID = "mamasjo_voice_channel"
        private const val NOTIFICATION_ID = 2201
    }

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
        createNotificationChannel()
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onResults(results: Bundle?) {
                    val phrase = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (phrase.isNotBlank()) handleVoiceCommand(phrase)
                    scheduleRestart(900)
                }

                override fun onError(error: Int) {
                    scheduleRestart(1500)
                }
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopListening()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        listening = true
        startRecognition()
        return START_NOT_STICKY
    }

    private fun startRecognition() {
        if (!listening || restarting) return
        val speech = recognizer ?: run {
            speak("Pengenalan suara tidak tersedia.")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        runCatching { speech.startListening(intent) }
            .onFailure { scheduleRestart(2000) }
    }

    private fun scheduleRestart(delay: Long) {
        if (!listening || restarting) return
        restarting = true
        handler.postDelayed({
            restarting = false
            if (listening) startRecognition()
        }, delay)
    }

    private fun handleVoiceCommand(raw: String) {
        val command = raw.lowercase(Locale.forLanguageTag("id-ID")).trim()
        val accessibility = JarvisAccessibilityService.instance

        when {
            command.contains("jarvis berhenti") || command.contains("matikan mode suara") -> {
                speak("Mode suara latar belakang dihentikan.")
                handler.postDelayed({
                    stopListening()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }, 800)
            }
            command.contains("kembali") || command == "back" -> accessibility?.globalBack() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("ke home") || command.contains("layar utama") -> accessibility?.globalHome() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("notifikasi") -> accessibility?.openNotifications() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("pengaturan cepat") -> accessibility?.openQuickSettings() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("gulir bawah") || command.contains("scroll bawah") -> accessibility?.scrollDown() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("gulir atas") || command.contains("scroll atas") -> accessibility?.scrollUp() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("geser kiri") -> accessibility?.swipeLeft() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("geser kanan") -> accessibility?.swipeRight() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.contains("aplikasi terakhir") || command.contains("recent apps") -> accessibility?.openRecentApps() ?: speak("Aktifkan layanan aksesibilitas terlebih dahulu.")
            command.startsWith("ketuk ") || command.startsWith("klik ") -> {
                val label = raw.substringAfter(" ").trim()
                if (accessibility?.clickByText(label) == true) speak("Mengetuk $label.") else speak("Tombol atau teks $label tidak ditemukan.")
            }
            command.startsWith("ketik ") -> {
                val text = raw.substringAfter("ketik ", "")
                if (accessibility?.typeText(text) == true) speak("Teks dimasukkan.") else speak("Tidak ada kolom teks aktif atau aksesibilitas belum aktif.")
            }
            command.startsWith("buka ") -> {
                val app = command.removePrefix("buka ").trim()
                val packageName = when {
                    app.contains("youtube") -> "com.google.android.youtube"
                    app.contains("whatsapp") -> "com.whatsapp"
                    app.contains("pengaturan") || app.contains("setting") -> "com.android.settings"
                    app.contains("kamera") -> null
                    else -> null
                }
                val launch = if (app.contains("kamera")) {
                    Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } else packageName?.let { packageManager.getLaunchIntentForPackage(it)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                if (launch != null && runCatching { startActivity(launch) }.isSuccess) speak("Membuka $app.")
                else speak("Aplikasi tidak ditemukan atau tidak dapat dibuka.")
            }
            command.contains("jam berapa") -> {
                val time = java.text.SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(java.util.Date())
                speak("Sekarang pukul $time.")
            }
            else -> speak("Perintah belum dikenali.")
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mamasjo-background")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.forLanguageTag("id-ID")
    }

    private fun stopListening() {
        listening = false
        restarting = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "MAMASJO JARVIS Voice", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Menunjukkan mikrofon JARVIS sedang aktif." }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("MAMASJO JARVIS aktif")
            .setContentText("Mikrofon aktif untuk perintah suara. Ucapkan: Jarvis berhenti.")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

    override fun onDestroy() {
        stopListening()
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
