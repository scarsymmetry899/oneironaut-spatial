package com.oneironaut.spatial.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.oneironaut.spatial.voice.AutoTitle
import com.oneironaut.spatial.voice.DreamSpeechController
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextArea
import com.pico.spatial.ui.design.TextField

@Composable
fun LogDreamPanel(
    onSave: (title: String, transcript: String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val speech = remember { DreamSpeechController(context) }
    val speechState by speech.state.collectAsState()
    var title by remember { mutableStateOf("") }
    var transcript by remember { mutableStateOf("") }
    var autoTitle by remember { mutableStateOf(true) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) speech.start()
        }

    DisposableEffect(Unit) {
        onDispose { speech.release() }
    }

    LaunchedEffect(speechState.partial, speechState.finalText) {
        val spoken = speechState.finalText.ifBlank { speechState.partial }
        if (spoken.isNotBlank()) {
            transcript = spoken
            if (autoTitle || title.isBlank()) {
                title = AutoTitle.fromTranscript(spoken)
            }
        }
    }

    FrostedPanel(modifier = Modifier.fillMaxSize(), radius = 24.dp, deep = true) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    EditorialLabel("Log dream")
                    Text("Text or voice", color = CinemaInk.ink, style = PicoTheme.typography.titleMedium)
                }
                Button(onClick = onClose) { Text("Close") }
            }
            TextField(
                value = title,
                onValueChange = {
                    title = it
                    autoTitle = false
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Title") },
            )
            TextArea(
                value = transcript,
                onValueChange = { transcript = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                placeholder = { Text("Describe the dream in plain language") },
                minLines = 5,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TactileMicButton(
                    listening = speechState.listening,
                    onClick = {
                        if (speechState.listening) {
                            speech.stop()
                        } else {
                            val granted =
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED
                            if (granted) speech.start() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(speechState.status, color = CinemaInk.ink, style = PicoTheme.typography.labelMedium)
                    AcousticLevelBars(level = speechState.rms, active = speechState.listening)
                    val live = speechState.partial.ifBlank { speechState.error.orEmpty() }
                    if (live.isNotBlank()) {
                        Text(live, color = CinemaInk.inkSoft, style = PicoTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            }
            Button(
                onClick = { onSave(title, transcript) },
                enabled = transcript.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save dream")
            }
        }
    }
}

@Composable
private fun TactileMicButton(listening: Boolean, onClick: () -> Unit) {
    Box(
        modifier =
            Modifier
                .size(64.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(if (listening) CinemaInk.brass else CinemaInk.frostDeep)
                .border(1.dp, CinemaInk.rim, CircleShape)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (listening) "Stop" else "Mic", color = if (listening) CinemaInk.frost else CinemaInk.ink)
    }
}
