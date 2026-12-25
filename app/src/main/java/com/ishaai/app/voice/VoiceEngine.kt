package com.ishaai.app.voice

import android.content.*
import android.os.Bundle
import android.speech.*
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceEngine(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context) { ready = it == TextToSpeech.SUCCESS }

    fun listen(onText: (String) -> Unit, onError: (String) -> Unit) {
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return onError("Speech recognition is not available.")
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle) {
                    val text = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (text != null) onText(text) else onError("Nothing heard. Tap the mic again.")
                }
                override fun onError(error: Int) { onError("Couldn't hear you (code $error). Tap the mic again.") }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN"))
        }
    }

    fun speak(text: String) {
        if (!ready) return
        tts.language = Locale("hi", "IN")
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "99")
    }

    fun stop() { recognizer?.destroy(); recognizer = null; tts.stop() }
    fun release() { stop(); tts.shutdown() }
}
