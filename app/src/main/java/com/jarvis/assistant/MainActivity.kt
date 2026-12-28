package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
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

        val bg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#00131A"), Color.BLACK, Color.parseColor("#002B36"))
        )

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER_HORIZONTAL
        layout.background = bg
        layout.setPadding(50, 80, 50, 50)

        val title = TextView(this)
        title.text = "J A R V I S"
        title.textSize = 42f
        title.setTextColor(Color.CYAN)
        title.gravity = Gravity.CENTER
        layout.addView(title)

        val circle = TextView(this)
        circle.text = "◉"
        circle.textSize = 180f
        circle.setTextColor(Color.CYAN)
        circle.gravity = Gravity.CENTER
        layout.addView(circle)

        statusText = TextView(this)
        statusText.text = "Starting..."
        statusText.textSize = 20f
        statusText.setTextColor(Color.WHITE)
        statusText.gravity = Gravity.CENTER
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
            speak("Jarvis online. Vanakkam sir.")
        }
    }

    private fun speak(text: String) {
        statusText.text = text
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    private fun startListening() {
        statusText.text = "Listening... pesu mapla"
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                handleCommand(matches?.firstOrNull()?.lowercase() ?: "")
            }
            override fun onError(error: Int) { statusText.text = "Puriyala, marupadiyum tap pannu" }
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
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        recognizer?.startListening(intent)
    }

    private fun handleCommand(command: String) {
        when {
            command.contains("vanakkam") || command.contains("hello") || command.contains("hi") ->
                speak("Vanakkam sir. Naan Jarvis. Enna venum?")
            command.contains("mani") || command.contains("time") ->
                speak("Ippo mani " + java.text.SimpleDateFormat("hh:mm a", Locale.US).format(java.util.Date()))
            command.contains("whatsapp") -> openApp("com.whatsapp", "WhatsApp thirakuren")
            command.contains("youtube") -> openApp("com.google.android.youtube", "YouTube thirakuren")
            command.contains("chrome") -> openApp("com.android.chrome", "Chrome thirakuren")
            command.contains("torch") && command.contains("off") -> setTorch(false)
            command.contains("torch") -> setTorch(true)
            command.isEmpty() -> speak("Puriyala sir")
            else -> speak("Neenga sonnadhu: $command")
        }
    }

    private fun setTorch(on: Boolean) {
        try {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            val id = manager.cameraIdList[0]
            manager.setTorchMode(id, on)
            speak(if (on) "Torch on panniten" else "Torch off panniten")
        } catch (e: Exception) {
            speak("Torch work aagala")
        }
    }

    private fun openApp(packageName: String, message: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            speak(message)
            startActivity(intent)
        } else speak("Andha app illa sir")
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}