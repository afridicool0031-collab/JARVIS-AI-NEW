
package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.Manifest
import android.widget.Toast
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var resultText: TextView

    private val requestCode = 100
    private val speechCode = 200

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 60, 32, 32)
        }

        val title = TextView(this).apply {
            text = "JARVIS AI ONLINE 🤖"
            textSize = 28f
        }

        resultText = TextView(this).apply {
            text = "Hello Sir. I am ready."
            textSize = 18f
        }

        val button = Button(this).apply {
            text = "🎙 TALK TO JARVIS"
            setOnClickListener {
                startVoiceRecognition()
            }
        }

        layout.addView(title)
        layout.addView(resultText)
        layout.addView(button)

        setContentView(layout)
    }

    private fun startVoiceRecognition() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                requestCode
            )
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US)
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")

        try {
            startActivityForResult(intent, speechCode)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Voice recognition unavailable",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun handleCommand(command: String) {
        val reply = when {
            command.contains("hello") || command.contains("hi") ->
                "Hello Sir. How can I help you?"

            command.contains("your name") ->
                "I am JARVIS, your personal AI assistant."

            command.contains("how are you") ->
                "I am doing great, Sir. Thank you."

            command.contains("time") ->
                "The time is " +
                SimpleDateFormat("hh:mm a", Locale.US).format(Date())

            command.contains("date") ->
                "Today is " +
                SimpleDateFormat("dd MMMM yyyy", Locale.US).format(Date())

            command.contains("who created you") ->
                "You are my creator, Sir."

            command.contains("thank you") ->
                "You are welcome, Sir."

            else ->
                "I heard you say $command. I am still learning, Sir."
        }

        resultText.text = "JARVIS: $reply"

        tts.speak(
            reply,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "jarvis"
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == this.requestCode &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startVoiceRecognition()
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == speechCode && resultCode == RESULT_OK) {
            val matches = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val spokenText = matches?.firstOrNull()
                ?: "I did not understand"

            resultText.text = "You: $spokenText"

            handleCommand(spokenText.lowercase(Locale.US))
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            tts.speak(
                "JARVIS online. At your service, Sir.",
                TextToSpeech.QUEUE_FLUSH,
                null,
                "welcome"
            )
        }
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}
