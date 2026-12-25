package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 60, 32, 32)
        }

        val title = TextView(this).apply {
            text = "JARVIS AI ONLINE"
            textSize = 28f
        }

        val button = Button(this).apply {
            text = "TALK TO JARVIS"
            setOnClickListener {
                tts.speak(
                    "Hello sir. JARVIS is online.",
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "jarvis"
                )
            }
        }

        layout.addView(title)
        layout.addView(button)
        setContentView(layout)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
        }
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}
