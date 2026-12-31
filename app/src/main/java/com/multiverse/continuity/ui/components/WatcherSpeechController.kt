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
                    }

                    @Deprecated("Deprecated in Android SDK")
                    override fun onError(utteranceId: String?) {
                        if (activeUtteranceKey == utteranceId) {
                            activeUtteranceKey = null
                        }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (activeUtteranceKey == utteranceId) {
                            activeUtteranceKey = null
                        }
                    }
                })
            }
            tts = engineRef
        }
    }

    fun isSpeaking(key: String): Boolean = activeUtteranceKey == key

    fun toggleSpeak(key: String, title: String, markdownBody: String) {
        val engine = tts ?: return
        if (activeUtteranceKey == key) {
            stop()
            return
        }
        val cleanSpeech = sanitizeMarkdownForSpeech(title, markdownBody)
        if (cleanSpeech.isBlank()) return
        activeUtteranceKey = key
        val result = engine.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, key)
        if (result == TextToSpeech.ERROR) {
            activeUtteranceKey = null
        }
    }

    fun stop() {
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
