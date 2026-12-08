package com.example.tamilvoiceassistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.provider.AlarmClock
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var recognizer: SpeechRecognizer
    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView
    private lateinit var chatText: TextView
    private lateinit var micButton: Button

    // true = வேக் வேர்டுக்காகக் காத்திருக்கிறது, false = கட்டளைக்காகக் காத்திருக்கிறது
    private var waitingForWakeWord = true
    private var listening = false

    private val wakeWords = listOf(
        "டேட் இஸ் ஹோம்", "டேட் இஸ் ஹோம", "dad is home", "dat is home"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.statusText)
        chatText = findViewById(R.id.chatText)
        micButton = findViewById(R.id.micButton)

        tts = TextToSpeech(this, this)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), 1
            )
        }

        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(listener)

        micButton.setOnClickListener {
            if (listening) stopListening() else startListening()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("ta", "IN")
        }
    }

    private fun startListening() {
        listening = true
        micButton.text = "நிறுத்து"
        statusText.text = if (waitingForWakeWord)
            "'டேட் இஸ் ஹோம்' என்று சொல்லுங்கள்..." else "சொல்லுங்கள், கேட்கிறேன்..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer.startListening(intent)
    }

    private fun stopListening() {
        listening = false
        micButton.text = "🎤 பேசுங்கள்"
        statusText.text = "நிறுத்தப்பட்டது"
        recognizer.stopListening()
    }

    private val listener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            val said = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull() ?: ""
            onSpeech(said)
        }
        override fun onError(error: Int) {
            // அமைதி அல்லது புரியாத சத்தம்: மீண்டும் கேட்கத் தொடங்கு
            if (listening) startListening()
        }
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun onSpeech(said: String) {
        val text = said.lowercase(Locale.ROOT).trim()

        if (waitingForWakeWord) {
            if (wakeWords.any { text.contains(it.lowercase(Locale.ROOT)) }) {
                waitingForWakeWord = false
                speak("சொல்லுங்கள்")
            }
            // வேக் வேர்டு இல்லையென்றால் எதுவும் செய்யாது
            if (listening) startListening()
            return
        }

        // கட்டளை நிலை
        chatText.append("நீங்கள்: $said\n")
        val reply = handleCommand(text)
        chatText.append("அசிஸ்டன்ட்: $reply\n\n")
        speak(reply)
        waitingForWakeWord = true
        if (listening) startListening()
    }

    // இங்கே உங்கள் கட்டளைகளைச் சேர்க்கலாம்
    private fun handleCommand(text: String): String {
        return when {
            text.contains("நேரம்") -> {
                val t = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                "இப்போது நேரம் $t"
            }
            text.contains("தேதி") -> {
                val d = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())
                "இன்றைய தேதி $d"
            }
            text.contains("யூடியூப்") -> {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")))
                "யூடியூப் திறக்கிறேன்"
            }
            text.contains("கூகிள்") -> {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")))
                "கூகிள் திறக்கிறேன்"
            }
            text.contains("அலாரம்") -> {
                startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
                "அலாரம் திரையைத் திறக்கிறேன்"
            }
            else -> "மன்னிக்கவும், அது எனக்குப் புரியவில்லை"
        }
    }

    private fun speak(msg: String) {
        tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "reply")
    }

    override fun onDestroy() {
        recognizer.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
