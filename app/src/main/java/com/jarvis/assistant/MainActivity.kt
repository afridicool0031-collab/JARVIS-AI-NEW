package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.Manifest
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var resultText: TextView
    private lateinit var recognizer: SpeechRecognizer
    private var ttsReady = false
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            alpha = 0f
            try { setBackgroundResource(R.drawable.jarvis_bg) }
            catch (e: Exception) { setBackgroundColor(Color.BLACK) }
        }

        val title = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 42f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        resultText = TextView(this).apply {
            text = "Initializing systems..."
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        layout.addView(title)
        layout.addView(resultText)
        setContentView(layout)
        layout.animate().alpha(1f).setDuration(1500).start()

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
        }
    }

    private fun speak(text: String) {
        resultText.text = "JARVIS: $text"
        if (!ttsReady) return
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    private fun startListening() {
        if (listening || !ttsReady) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) return

        if (!::recognizer.isInitialized) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    listening = false
                    val text = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        resultText.text = "You: $text"
                        handleCommand(text.lowercase(Locale.US).trim())
                    } else restart()
                }
                override fun onError(error: Int) { listening = false; restart() }
                override fun onReadyForSpeech(p: Bundle?) {
                    resultText.text = "Listening, Sir..."
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(p: Bundle?) {}
                override fun onEvent(t: Int, p: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        listening = true
        recognizer.startListening(intent)
    }

    private fun restart() {
        Handler(Looper.getMainLooper()).postDelayed({ startListening() }, 600)
    }

    private fun openApp(pkg: String, name: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            speak("Opening $name, Sir.")
            Handler(Looper.getMainLooper()).postDelayed({
                startActivity(intent)
            }, 1200)
        } else speak("$name is not installed, Sir.")
    }

    private fun handleCommand(c: String) {
        when {
            c.contains("open whatsapp") -> openApp("com.whatsapp", "WhatsApp")
            c.contains("open youtube") -> openApp("com.google.android.youtube", "YouTube")
            c.contains("open instagram") -> openApp("com.instagram.android", "Instagram")
            c.contains("open chrome") -> openApp("com.android.chrome", "Chrome")
            c.contains("open camera") -> {
                speak("Opening camera, Sir.")
                startActivity(Intent("android.media.action.IMAGE_CAPTURE"))
            }
            c.contains("open settings") -> {
                speak("Opening settings, Sir.")
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
            }
            c.contains("flashlight on") || c.contains("torch on") -> {
                try {
                    val cm = getSystemService(CameraManager::class.java)
                    cm.setTorchMode(cm.cameraIdList[0], true)
                    speak("Flashlight on, Sir.")
                } catch (e: Exception) { speak("I cannot access the flashlight, Sir.") }
            }
            c.contains("flashlight off") || c.contains("torch off") -> {
                try {
                    val cm = getSystemService(CameraManager::class.java)
                    cm.setTorchMode(cm.cameraIdList[0], false)
                    speak("Flashlight off, Sir.")
                } catch (e: Exception) { speak("I cannot access the flashlight, Sir.") }
            }
            c.contains("battery") -> {
                val i = registerReceiver(null,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                speak("Battery is at $level percent, Sir.")
            }
            c.contains("time") -> speak("The time is " +
                SimpleDateFormat("hh:mm a", Locale.US).format(Date()) + ", Sir.")
            c.contains("date") || c.contains("today") -> speak("Today is " +
                SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.US).format(Date()) + ", Sir.")
            c.contains("hello") || c == "hi" || c.startsWith("hi ") ||
            c.contains("hey jarvis") ->
                speak("Hello Sir. JARVIS at your service.")
            c.contains("your name") ->
                speak("I am JARVIS. Just A Rather Very Intelligent System.")
            c.contains("how are you") ->
                speak("All systems functioning perfectly, Sir.")
            c.contains("who created you") ->
                speak("You created me, Sir.")
            c.contains("joke") ->
                speak("Why did the robot go on holiday? It needed to recharge, Sir.")
            c.contains("thank") -> speak("Always a pleasure, Sir.")
            c.contains("what can you do") ->
                speak("I can open apps, check battery, control flashlight, and tell time and date, Sir.")
            c.contains("stop") || c.contains("good night") ->
                speak("Understood, Sir. Standing by.")
            else -> speak("I heard $c. I am still learning that, Sir.")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            tts.setPitch(0.8f)
            tts.setSpeechRate(0.95f)
            ttsReady = true
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { runOnUiThread { restart() } }
                override fun onError(id: String?) { runOnUiThread { restart() } }
            })
            speak("JARVIS online. At your service, Sir.")
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) restart()
    }

    override fun onDestroy() {
        if (::recognizer.isInitialized) recognizer.destroy()
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}