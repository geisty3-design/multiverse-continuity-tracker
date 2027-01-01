package com.multiverse.continuity.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.domain.lore.WatcherReply
import java.util.Locale

enum class LiveVoicePhase(val label: String) {
    READY("Ready for Voice"),
    CAPTURING("Listening..."),
    SYNTHESIZING("Watcher Consulting Watched Canon..."),
    NARRATING("Narrating Spoiler-Safe Briefing")
}

@Composable
fun WatcherLiveVoiceSessionCard(
    narrator: WatcherSpeechNarrator,
    isWatcherBusy: Boolean,
    latestReply: WatcherReply?,
    replyTurnToken: Int,
    continuousLoopEnabled: Boolean,
    onToggleContinuousLoop: (Boolean) -> Unit,
    onSpokenQuestionCaptured: (String) -> Unit
) {
    var phase by remember { mutableStateOf(LiveVoicePhase.READY) }
    var lastHeardPrompt by remember { mutableStateOf("") }
    var lastSpokenTurnToken by remember { mutableIntStateOf(replyTurnToken) }
    var sessionArmed by remember { mutableStateOf(false) }

    val speechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            if (transcript.isNotEmpty()) {
                lastHeardPrompt = transcript
                phase = LiveVoicePhase.SYNTHESIZING
                onSpokenQuestionCaptured(transcript)
            } else {
                phase = LiveVoicePhase.READY
            }
        } else {
            phase = LiveVoicePhase.READY
            sessionArmed = false
        }
    }

    fun triggerVoiceCapture() {
        narrator.stop()
        sessionArmed = true
        phase = LiveVoicePhase.CAPTURING
        val promptIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Ask The Watcher about your watched Marvel continuity..."
            )
        }
        runCatching { speechIntentLauncher.launch(promptIntent) }
            .onFailure {
                phase = LiveVoicePhase.READY
                sessionArmed = false
            }
    }

    LaunchedEffect(replyTurnToken, latestReply, isWatcherBusy) {
        if (sessionArmed && !isWatcherBusy && latestReply != null && replyTurnToken > lastSpokenTurnToken) {
            lastSpokenTurnToken = replyTurnToken
            phase = LiveVoicePhase.NARRATING
            narrator.speakWithCompletion(
                key = "live_voice_turn_$replyTurnToken",
                title = latestReply.title,
                markdownBody = latestReply.answerMarkdown,
                onCompleted = {
                    if (sessionArmed && continuousLoopEnabled) {
                        triggerVoiceCapture()
                    } else {
                        phase = LiveVoicePhase.READY
                    }
                }
            )
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ask The Watcher Live (Voice Mode)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${phase.label} • Strictly bounded by your profile's watched state",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Auto-Turn",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Switch(
                        checked = continuousLoopEnabled,
                        onCheckedChange = onToggleContinuousLoop
                    )
                }
            }

            if (lastHeardPrompt.isNotBlank()) {
                Text(
                    text = "Heard: \"$lastHeardPrompt\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { triggerVoiceCapture() },
                    enabled = !isWatcherBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (narrator.activeUtteranceKey != null) "Interrupt & Speak" else "Speak to Watcher")
                }

                if (narrator.activeUtteranceKey != null || sessionArmed) {
                    FilledTonalButton(
                        onClick = {
                            sessionArmed = false
                            narrator.stop()
                            phase = LiveVoicePhase.READY
                        }
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("End Live")
                    }
                } else if (latestReply != null) {
                    FilledTonalButton(
                        onClick = {
                            narrator.toggleSpeak(
                                key = "live_replay_${latestReply.title.hashCode()}",
                                title = latestReply.title,
                                markdownBody = latestReply.answerMarkdown
                            )
                        }
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
