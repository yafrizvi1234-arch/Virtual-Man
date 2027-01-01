package com.example.agent

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Built-in Android SpeechRecognizer wrapper tuned for Bengali voice chat (bn-BD -> bn-IN fallback).
 * Works cleanly with runtime RECORD_AUDIO permission and reports friendly Bengali errors.
 */
class BengaliSttListener(
  private val context: Context,
  private val onFinalText: (String) -> Unit,
  private val onPartialText: (String) -> Unit,
  private val onErrorBn: (String) -> Unit,
) {

  private var recognizer: SpeechRecognizer? = null

  private val _isListening = MutableStateFlow(false)
  val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

  fun startListening() {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      onErrorBn("এই ফোনে বাংলা ভয়েস রিকগনিশন চালু নেই ভাই — Google app বা speech service আপডেট করে দেখো!")
      return
    }
    stopListening()

    runCatching {
      val sr = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
      sr.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
          _isListening.value = true
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
          _isListening.value = false
        }

        override fun onError(error: Int) {
          _isListening.value = false
          val msg = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH -> "কিছু শুনতে পেলাম না ভাই — আরেকবার জোরে বলো!"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "চুপ করে আছ কেন? কিছু বলো তো!"
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "নেট একটু ঝামেলা করছে, ভয়েস বোঝা গেল না।"
            SpeechRecognizer.ERROR_AUDIO -> "মাইকে সমস্যা হচ্ছে মনে হয়!"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন অনুমতি দাও আগে!"
            else -> "ভয়েসটা ঠিক বুঝতে পারলাম না, আরেকবার ট্রাই করো!"
          }
          onErrorBn(msg)
        }

        override fun onResults(results: Bundle?) {
          _isListening.value = false
          val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()?.trim().orEmpty()
          if (spoken.isNotEmpty()) {
            onFinalText(spoken)
          }
        }

        override fun onPartialResults(partialResults: Bundle?) {
          val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()?.trim().orEmpty()
          if (partial.isNotEmpty()) onPartialText(partial)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
      })

      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
        putExtra(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES, arrayListOf("bn-BD", "bn-IN", "en-US"))
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
      }
      recognizer = sr
      _isListening.value = true
      sr.startListening(intent)
    }.onFailure {
      _isListening.value = false
      onErrorBn("মাইক চালু করতে পারলাম না ভাই — একটু পরে আবার চেষ্টা করো!")
    }
  }

  fun stopListening() {
    _isListening.value = false
    runCatching {
      recognizer?.stopListening()
      recognizer?.destroy()
    }
    recognizer = null
  }

  fun destroy() {
    stopListening()
  }
}
