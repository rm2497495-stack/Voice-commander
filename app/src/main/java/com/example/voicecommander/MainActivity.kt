package com.example.voicecommander

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var resultText: TextView
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startVoiceInput()
            } else {
                statusText.text = "माइक की परमिशन नहीं मिली"
            }
        }

    private val speechLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val spoken = matches?.firstOrNull().orEmpty()
                handleCommand(spoken)
            } else {
                statusText.text = "आवाज़ नहीं सुनी गई, फिर कोशिश करें"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale("hi", "IN")
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "VoiceCommander तैयार है"
            textSize = 22f
        }

        val listenButton = Button(this).apply {
            text = "बोलो (Mic)"
            setOnClickListener { checkMicAndListen() }
        }

        resultText = TextView(this).apply {
            text = "यहाँ आपकी बात और जवाब दिखेगा"
            textSize = 18f
            setPadding(0, 32, 0, 0)
        }

        layout.addView(statusText)
        layout.addView(listenButton)
        layout.addView(resultText)
        setContentView(layout)
    }

    private fun checkMicAndListen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "इस फ़ोन में Speech Recognition उपलब्ध नहीं है"
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceInput()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startVoiceInput() {
        statusText.text = "सुन रहा हूँ..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "कमांड बोलें...")
        }
        speechLauncher.launch(intent)
    }

    private fun handleCommand(spoken: String) {
        val clean = spoken.trim()
        val reply = when {
            clean.isEmpty() -> "कुछ सुनाई नहीं दिया"
            clean.contains("टाइम", true) || clean.contains("समय", true) -> {
                val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                "अभी $now हुआ है"
            }
            clean.contains("हेलो", true) || clean.contains("नमस्ते", true) -> {
                "नमस्ते, मैं तैयार हूँ"
            }
            else -> "आपने कहा: $clean"
        }
        statusText.text = "जवाब:"
        resultText.text = reply
        if (ttsReady) {
            tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "vc_reply")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
