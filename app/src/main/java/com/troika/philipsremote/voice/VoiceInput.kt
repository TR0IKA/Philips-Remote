package com.troika.philipsremote.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Распознавание речи на телефоне; распознанный текст затем отправляется на ТВ по Wi-Fi. */
class VoiceInput(
    private val ctx: Context,
    private val onText: (text: String, final: Boolean) -> Unit,
    private val onListening: (Boolean) -> Unit,
    private val onFailure: (Int) -> Unit,
) {
    private var rec: SpeechRecognizer? = null

    fun available() = SpeechRecognizer.isRecognitionAvailable(ctx)

    fun start(lang: String) {
        stop()
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { onListening(true) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rms: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { onListening(false) }
            override fun onError(error: Int) { onListening(false); onFailure(error) }
            override fun onResults(b: Bundle?) {
                onListening(false)
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { onText(it, true) }
            }
            override fun onPartialResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { onText(it, false) }
            }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        val tag = when (lang) { "ru" -> "ru-RU"; "en" -> "en-US"; else -> lang }
        r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        })
        rec = r
    }

    fun stop() {
        try { rec?.stopListening(); rec?.destroy() } catch (_: Exception) {}
        rec = null
        onListening(false)
    }
}
