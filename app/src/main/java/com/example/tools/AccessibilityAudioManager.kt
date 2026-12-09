package com.example.tools

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioPlaybackState(
  val isReady: Boolean = false,
  val isSpeaking: Boolean = false,
  val isPaused: Boolean = false,
  val activeTitle: String = "",
  val currentChunkIndex: Int = 0,
  val totalChunks: Int = 0,
  val speechRate: Float = 1.0f,
)

class AccessibilityAudioManager(context: Context) : TextToSpeech.OnInitListener {
  private val appContext = context.applicationContext
  @Volatile
  private var tts: TextToSpeech? = null
  @Volatile
  private var isInitializing = false
  @Volatile
  private var pendingTitleAndText: Pair<String, String>? = null
  @Volatile
  private var chunks: List<String> = emptyList()

  private val _state = MutableStateFlow(AudioPlaybackState())
  val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

  private fun ensureInitialized() {
    if (tts != null || isInitializing) return
    isInitializing = true
    runCatching {
      tts = TextToSpeech(appContext, this)
    }.onFailure {
      isInitializing = false
    }
  }

  override fun onInit(status: Int) {
    isInitializing = false
    val ok = status == TextToSpeech.SUCCESS
    if (ok) {
      tts?.language = Locale.US
      tts?.setOnUtteranceProgressListener(
        object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {
            _state.update { it.copy(isSpeaking = true, isPaused = false) }
          }

          override fun onDone(utteranceId: String?) {
            val currentChunks = chunks
            val cur = _state.value
            val nextIdx = cur.currentChunkIndex + 1
            if (nextIdx < currentChunks.size && !cur.isPaused) {
              speakChunkAt(nextIdx)
            } else {
              _state.update { it.copy(isSpeaking = false, isPaused = false) }
            }
          }

          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            _state.update { it.copy(isSpeaking = false) }
          }
        },
      )
    }
    _state.update { it.copy(isReady = ok) }
    if (ok) {
      val queued = pendingTitleAndText
      pendingTitleAndText = null
      if (queued != null) {
        speakDocument(queued.first, queued.second)
      }
    }
  }

  fun speakDocument(title: String, fullText: String) {
    val split = splitIntoChunks(fullText)
    if (split.isEmpty()) return
    if (!_state.value.isReady) {
      pendingTitleAndText = title to fullText
      ensureInitialized()
      return
    }
    chunks = split
    _state.update {
      it.copy(
        activeTitle = title,
        currentChunkIndex = 0,
        totalChunks = split.size,
        isPaused = false,
        isSpeaking = true,
      )
    }
    speakChunkAt(0)
  }

  fun pauseOrResume() {
    val curr = _state.value
    val currentChunks = chunks
    if (currentChunks.isEmpty()) return
    if (curr.isSpeaking && !curr.isPaused) {
      tts?.stop()
      _state.update { it.copy(isSpeaking = false, isPaused = true) }
    } else {
      _state.update { it.copy(isPaused = false, isSpeaking = true) }
      speakChunkAt(curr.currentChunkIndex.coerceIn(0, currentChunks.lastIndex))
    }
  }

  fun skipNext() {
    val currentChunks = chunks
    if (currentChunks.isEmpty()) return
    val next = (_state.value.currentChunkIndex + 1).coerceAtMost((currentChunks.size - 1).coerceAtLeast(0))
    speakChunkAt(next)
  }

  fun stop() {
    pendingTitleAndText = null
    chunks = emptyList()
    tts?.stop()
    _state.update {
      it.copy(
        isSpeaking = false,
        isPaused = false,
        activeTitle = "",
        currentChunkIndex = 0,
        totalChunks = 0,
      )
    }
  }

  fun setSpeechRate(rate: Float) {
    val clamped = rate.coerceIn(0.6f, 2.0f)
    tts?.setSpeechRate(clamped)
    _state.update { it.copy(speechRate = clamped) }
  }

  fun release() {
    pendingTitleAndText = null
    chunks = emptyList()
    runCatching {
      tts?.stop()
      tts?.shutdown()
    }
    tts = null
  }

  private fun speakChunkAt(index: Int) {
    val text = chunks.getOrNull(index) ?: return
    _state.update { it.copy(currentChunkIndex = index, isSpeaking = true) }
    tts?.setSpeechRate(_state.value.speechRate)
    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "veriscope-chunk-$index")
  }

  companion object {
    fun splitIntoChunks(raw: String): List<String> {
      return raw.split(Regex("(?<=[.!?])\\s+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    }
  }
}
