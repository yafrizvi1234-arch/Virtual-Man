package com.example.agent

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Bengali Text-to-Speech controller using Android's built-in TextToSpeech engine.
 * Also drives the animated face's mouth movement cleanly even when no Bengali voice pack is installed.
 */
class BengaliTtsSpeaker(context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var tts: TextToSpeech? = null
  private var isReady = false
  private var hasBengaliVoice = false
  private var fallbackAnimJob: Job? = null

  private val _isSpeaking = MutableStateFlow(false)
  val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

  init {
    runCatching {
      tts = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val engine = tts ?: return@TextToSpeech
          val bdResult = engine.setLanguage(Locale("bn", "BD"))
          val langOk = if (bdResult == TextToSpeech.LANG_MISSING_DATA || bdResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val inResult = engine.setLanguage(Locale("bn", "IN"))
            inResult != TextToSpeech.LANG_MISSING_DATA && inResult != TextToSpeech.LANG_NOT_SUPPORTED
          } else {
            true
          }
          hasBengaliVoice = langOk
          engine.setSpeechRate(0.98f)
          engine.setPitch(1.04f)
          engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
              _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
              _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
              _isSpeaking.value = false
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
              _isSpeaking.value = false
            }
          })
          isReady = true
        }
      }
    }
  }

  fun speak(text: String, ttsEnabled: Boolean) {
    val clean = text.trim()
    if (clean.isEmpty()) return

    fallbackAnimJob?.cancel()
    if (ttsEnabled && isReady && hasBengaliVoice) {
      val engine = tts
      val utteranceId = "vm_utt_${System.currentTimeMillis()}"
      val queued = engine?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
      if (queued == TextToSpeech.SUCCESS) {
        _isSpeaking.value = true
        // Safety fallback timeout in case device TTS engine never fires onDone
        fallbackAnimJob = scope.launch {
          delay((clean.length * 95L).coerceIn(1800L, 9000L))
          _isSpeaking.value = false
        }
        return
      }
    }

    // Even when TTS is muted or Bengali voice data isn't installed, briefly animate mouth naturally
    fallbackAnimJob = scope.launch {
      _isSpeaking.value = true
      delay((clean.length * 55L).coerceIn(1200L, 3800L))
      _isSpeaking.value = false
    }
  }

  fun stop() {
    fallbackAnimJob?.cancel()
    runCatching { tts?.stop() }
    _isSpeaking.value = false
  }

  fun shutdown() {
    stop()
    runCatching { tts?.shutdown() }
    tts = null
    scope.cancel()
  }
}
