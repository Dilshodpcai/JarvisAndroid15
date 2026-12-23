package com.example.jarvis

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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var onRecognized: ((String) -> Unit)? = null
    private val permissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListeningInternal()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }
        setContent {
            JarvisScreen(
                onListen = { callback ->
                    onRecognized = callback
                    val granted = ContextCompat.checkSelfPermission(
                        this, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) startListeningInternal()
                    else permissionRequest.launch(Manifest.permission.RECORD_AUDIO)
                },
                onSpeak = { speak(it) },
                onCommand = { command -> handleCommand(command) }
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("ru", "RU")
            // Голос зависит от голосовых данных, установленных на устройстве.
            val male = tts?.voices?.firstOrNull {
                it.locale.language == "ru" &&
                (it.name.contains("male", true) || it.name.contains("man", true))
            }
            if (male != null) tts?.voice = male
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    private fun startListeningInternal() {
        val recognizer = speechRecognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Слушаю команду")
        }
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { onRecognized?.invoke("Не удалось распознать речь. Попробуйте ещё раз.") }
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                onRecognized?.invoke(phrase ?: "Я не расслышал команду.")
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    private fun handleCommand(raw: String): String {
        val command = raw.lowercase(Locale("ru", "RU"))
        val pm = packageManager
        return when {
            "открой youtube" in command || "открой ютуб" in command -> {
                launchPackage("com.google.android.youtube"); "Открываю YouTube."
            }
            "открой настройки" in command -> {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)); "Открываю настройки."
            }
            "открой браузер" in command || "открой интернет" in command -> {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com"))); "Открываю браузер."
            }
            "который час" in command || "сколько времени" in command -> {
                "Сейчас ${java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date())}."
            }
            "привет" in command -> "Здравствуйте. Я JARVIS. Чем могу помочь?"
            else -> "Локальная команда пока не настроена. Для сложных вопросов подключите AI API в AiClient.kt."
        }
    }

    private fun launchPackage(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch)
        else speak("Приложение не найдено.")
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
    onListen: (((String) -> Unit) -> Unit),
    onSpeak: (String) -> Unit,
    onCommand: (String) -> String
) {
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("СИСТЕМА ГОТОВА") }
    var messages by remember { mutableStateOf(listOf("JARVIS: Добрый день. Система готова к работе.")) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF55D9FF),
        background = Color(0xFF07111F),
        surface = Color(0xFF101F32)
    )) {
        Column(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF07111F), Color(0xFF102B46)))
            ).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("J.A.R.V.I.S.", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF70DFFF))
            Text(status, color = Color(0xFF9ABBD0), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier.size(174.dp).background(
                    Brush.radialGradient(listOf(Color(0xFF1A9CCB), Color(0xFF123A63), Color.Transparent)),
                    CircleShape
                ),
                contentAlignment = Alignment.Center
            ) {
                Text("J", color = Color.White, style = MaterialTheme.typography.displayLarge)
            }
            Spacer(Modifier.height(20.dp))
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().background(Color(0x66101F32), RoundedCornerShape(16.dp)).padding(12.dp)
            ) {
                items(messages) { line ->
                    Text(line, color = Color(0xFFE2F4FF), modifier = Modifier.padding(vertical = 7.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Введите команду") },
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onListen { heard ->
                            input = heard
                            val answer = onCommand(heard)
                            messages = messages + "ВЫ: $heard" + "JARVIS: $answer"
                            onSpeak(answer)
                            status = "КОМАНДА ОБРАБОТАНА"
                        }
                        status = "СЛУШАЮ..."
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("🎙 ГОВОРИТЬ") }
                Button(
                    onClick = {
                        if (input.isNotBlank()) {
                            val command = input
                            val answer = onCommand(command)
                            messages = messages + "ВЫ: $command" + "JARVIS: $answer"
                            onSpeak(answer)
                            input = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("ВЫПОЛНИТЬ") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Локальные команды работают без AI-сервера.", color = Color(0xFF9ABBD0), style = MaterialTheme.typography.labelSmall)
        }
    }
}
