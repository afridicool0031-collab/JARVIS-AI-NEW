package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView
    private var recognizer: SpeechRecognizer? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.BLACK)
        layout.setPadding(50, 100, 50, 50)

        val title = TextView(this)
        title.text = "JARVIS AI"
        title.textSize = 40f
        title.setTextColor(Color.CYAN)
        layout.addView(title)

        statusText = TextView(this)
        statusText.text = "Starting..."
        statusText.textSize = 20f
        statusText.setTextColor(Color.WHITE)
        layout.addView(statusText)

        val button = Button(this)
        button.text = "TALK TO JARVIS"
        button.setOnClickListener { startListening() }
        layout.addView(button)

        setContentView(layout)

        tts = TextToSpeech(this, this)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            ttsReady = true
            speak("Jarvis online. How can I help you?")
            statusText.text = "JARVIS Online"
        }
    }

    private fun speak(text: String) {
        statusText.text = text
        if (ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
        }
    }

    private fun startListening() {
        statusText.text = "Listening..."
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val command = matches?.firstOrNull()?.lowercase() ?: ""
                handleCommand(command)
            }
            override fun onError(error: Int) {
                statusText.text = "I did not hear you. Tap again."
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        recognizer?.startListening(intent)
    }

    private fun handleCommand(command: String) {
        when {
            command.contains("hello") || command.contains("hi") -> speak("Hello sir. I am Jarvis.")
            command.contains("time") -> speak("The time is " + java.text.SimpleDateFormat("hh:mm a", Locale.US).format(java.util.Date()))
            command.contains("open whatsapp") -> openApp("com.whatsapp", "Opening WhatsApp")
            command.contains("open youtube") -> openApp("com.google.android.youtube", "Opening YouTube")
            command.contains("open chrome") -> openApp("com.android.chrome", "Opening Chrome")
            command.isEmpty() -> speak("I did not hear you")
            else -> speak("You said: $command")
        }
    }

    private fun openApp(packageName: String, message: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            speak(message)
            startActivity(intent)
        } else {
            speak("That app is not installed")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}