package com.multiverse.continuity.ui.components

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Stable
class WatcherSpeechNarrator internal constructor(
    context: Context
) {
    var activeUtteranceKey by mutableStateOf<String?>(null)
        private set

    var isEngineReady by mutableStateOf(false)
        private set

    private var tts: TextToSpeech? = null
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var pendingDoneCallbacks = java.util.concurrent.ConcurrentHashMap<String, () -> Unit>()

    init {
        runCatching {
            var engineRef: TextToSpeech? = null
            engineRef = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    engineRef?.language = Locale.US
                    engineRef?.setSpeechRate(1.03f)
                    isEngineReady = true
                }
            }.also { engine ->
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        activeUtteranceKey = utteranceId
                    }

                    override fun onDone(utteranceId: String?) {
                        if (activeUtteranceKey == utteranceId) {
                            activeUtteranceKey = null
                        }
                        val cb = utteranceId?.let { pendingDoneCallbacks.remove(it) }
                        if (cb != null) {
                            mainHandler.post { cb.invoke() }
                        }
                    }

                    @Deprecated("Deprecated in Android SDK")
                    override fun onError(utteranceId: String?) {
                        if (activeUtteranceKey == utteranceId) {
                            activeUtteranceKey = null
                        }
                        utteranceId?.let { pendingDoneCallbacks.remove(it) }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (activeUtteranceKey == utteranceId) {
                            activeUtteranceKey = null
                        }
                        utteranceId?.let { pendingDoneCallbacks.remove(it) }
                    }
                })
            }
            tts = engineRef
        }
    }

    fun isSpeaking(key: String): Boolean = activeUtteranceKey == key

    fun toggleSpeak(key: String, title: String, markdownBody: String) {
        if (activeUtteranceKey == key) {
            stop()
            return
        }
        speakWithCompletion(key = key, title = title, markdownBody = markdownBody, onCompleted = null)
    }

    fun speakWithCompletion(
        key: String,
        title: String,
        markdownBody: String,
        onCompleted: (() -> Unit)? = null
    ) {
        val engine = tts
        val cleanSpeech = sanitizeMarkdownForSpeech(title, markdownBody)
        if (engine == null || cleanSpeech.isBlank()) {
            onCompleted?.invoke()
            return
        }
        pendingDoneCallbacks.clear()
        if (onCompleted != null) {
            pendingDoneCallbacks[key] = onCompleted
        }
        activeUtteranceKey = key
        val result = engine.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, key)
        if (result == TextToSpeech.ERROR) {
            activeUtteranceKey = null
            pendingDoneCallbacks.remove(key)
            onCompleted?.invoke()
        }
    }

    fun stop() {
        pendingDoneCallbacks.clear()
        runCatching { tts?.stop() }
        activeUtteranceKey = null
    }

    internal fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        activeUtteranceKey = null
    }

    companion object {
        fun sanitizeMarkdownForSpeech(title: String, markdownBody: String): String {
            val cleanedBody = markdownBody
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace(Regex("(?m)^\\s*[•\\-*]+\\s*"), "")
                .replace("→", " to ")
                .replace("✓", "")
                .trim()
            return if (title.isBlank()) cleanedBody else "$title. $cleanedBody"
        }
    }
}

@Composable
fun rememberWatcherSpeechNarrator(): WatcherSpeechNarrator {
    val context = LocalContext.current
    val narrator = remember(context) { WatcherSpeechNarrator(context) }
    DisposableEffect(narrator) {
        onDispose {
            narrator.shutdown()
        }
    }
    return narrator
}
