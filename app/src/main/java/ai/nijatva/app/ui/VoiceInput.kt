package ai.nijatva.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import ai.nijatva.app.data.Language
import ai.nijatva.app.data.Strings
import ai.nijatva.app.data.StringsEn

/**
 * Small wrapper around the platform SpeechRecognizer.
 *
 * Availability and quality vary by device: a device needs a speech recognition
 * service (usually Google) installed, and Hindi needs the Hindi language pack.
 * The errors are reported as localized messages so the composer can show them.
 */
class VoiceInput(
    private val context: Context,
    private val onText: (String) -> Unit,
    private val onListening: (Boolean) -> Unit,
    private val onErrorMessage: (String) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null
    private var language: Language = Language.ENGLISH
    private var strings: Strings = StringsEn

    /** Whether a recognition session is running. */
    var listening: Boolean = false
        private set

    /** Whether this device can recognise speech at all. */
    val available: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (e: Exception) {
            false
        }

    /** A previously stopped session is replaced by the new one. */
    fun start(language: Language, strings: Strings) {
        stop()
        this.language = language
        this.strings = strings

        if (!available) {
            onErrorMessage(strings.voiceUnsupported)
            return
        }

        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == Language.HINDI) "hi-IN" else "en-IN")
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, strings.listening)

            val created = SpeechRecognizer.createSpeechRecognizer(context)
            created.setRecognitionListener(listener)
            created.startListening(intent)
            recognizer = created
            listening = true
            onListening(true)
        } catch (e: Exception) {
            onErrorMessage(strings.voiceUnsupported)
            listening = false
            onListening(false)
        }
    }

    fun stop() {
        val active = recognizer ?: return
        listening = false
        try { active.stopListening() } catch (e: Exception) { /* already stopped */ }
        try { active.cancel() } catch (e: Exception) { /* already cancelled */ }
        try { active.destroy() } catch (e: Exception) { /* destroyed */ }
        if (recognizer === active) recognizer = null
        onListening(false)
    }

    private fun resultsText(bundle: Bundle?): String {
        val list = try {
            bundle?.getCharSequenceArrayList(RecognizerIntent.EXTRA_RESULTS)
        } catch (e: Exception) {
            null
        }
        if (list == null || list.isEmpty()) return ""
        return list[0].toString().trim()
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            listening = true
            onListening(true)
        }

        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            listening = false
            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                onErrorMessage(strings.voiceDenied)
            } else {
                onErrorMessage(strings.voiceNoStart)
            }
            onListening(false)
        }

        override fun onResults(results: Bundle?) {
            val text = resultsText(results)
            if (text.isNotEmpty()) onText(text)
            stop()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = resultsText(partialResults)
            if (text.isNotEmpty()) onText(text)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
