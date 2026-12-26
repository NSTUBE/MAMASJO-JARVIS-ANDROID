package com.mamasjo.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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

class MainActivity : ComponentActivity() {
    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val micGranted = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (micGranted) startVoiceService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                JarvisScreen(
                    onStartBackground = ::requestPermissionsAndStart,
                    onStopBackground = ::stopVoiceService,
                    onAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onCommand = ::runForegroundCommand
                )
            }
        }
    }

    private fun requestPermissionsAndStart() {
        val required = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) required.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startVoiceService()
        } else {
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startVoiceService() {
        val intent = Intent(this, JarvisVoiceService::class.java).apply {
            action = JarvisVoiceService.ACTION_START
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopVoiceService() {
        val intent = Intent(this, JarvisVoiceService::class.java).apply {
            action = JarvisVoiceService.ACTION_STOP
        }
        startService(intent)
    }

    private fun runForegroundCommand(raw: String) {
        val command = raw.lowercase()
        val access = JarvisAccessibilityService.instance
        when {
            command == "kembali" -> access?.globalBack()
            command == "home" || command == "layar utama" -> access?.globalHome()
            command.contains("gulir bawah") -> access?.scrollDown()
            command.contains("gulir atas") -> access?.scrollUp()
            command.startsWith("ketik ") -> access?.typeText(raw.substringAfter("ketik "))
            command.contains("buka youtube") -> launchApp("com.google.android.youtube")
            command.contains("buka whatsapp") -> launchApp("com.whatsapp")
            command.contains("buka kamera") -> runCatching {
                startActivity(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
            }
        }
    }

    private fun launchApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch)
    }
}

@Composable
private fun JarvisScreen(
    onStartBackground: () -> Unit,
    onStopBackground: () -> Unit,
    onAccessibilitySettings: () -> Unit,
    onCommand: (String) -> Unit
) {
    var command by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Mode latar belakang belum dijalankan.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("MAMASJO JARVIS", style = MaterialTheme.typography.headlineMedium)
        Text("Background Voice Control • Prototype 0.2.0")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(status)
                Button(
                    onClick = {
                        onStartBackground()
                        status = "Meminta izin dan memulai layanan suara…"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("▶ Aktifkan suara latar belakang") }
                OutlinedButton(
                    onClick = {
                        onStopBackground()
                        status = "Permintaan menghentikan layanan dikirim."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("■ Hentikan mode suara") }
            }
        }

        Text("Kontrol layar — aktifkan aksesibilitas")
        Text(
            "Aktifkan MAMASJO JARVIS di Pengaturan > Aksesibilitas > Aplikasi terunduh. " +
                "Layanan ini diperlukan untuk perintah layar dan tidak aktif sebelum Anda mengizinkannya."
        )
        OutlinedButton(
            onClick = onAccessibilitySettings,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Buka pengaturan aksesibilitas") }

        Text("Perintah yang dikenali")
        listOf(
            "Buka YouTube / WhatsApp / kamera",
            "Kembali",
            "Ke Home",
            "Buka notifikasi",
            "Buka pengaturan cepat",
            "Gulir bawah / gulir atas",
            "Ketik [teks]"
        ).forEach { Text("• $it") }

        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            label = { Text("Uji perintah manual") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onCommand(command)
                status = "Perintah manual dikirim: $command"
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Jalankan perintah") }

        Text(
            "Catatan: layanan suara menggunakan mikrofon dan notifikasi permanen selama aktif. " +
                "Perintah ketuk koordinat, interaksi aplikasi yang kompleks, wake word tanpa batas, " +
                "dan kendali semua fungsi sistem belum didukung."
        )
    }
}
