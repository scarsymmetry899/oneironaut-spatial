package com.oneironaut.spatial.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.session.CinemaUiState
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text

@Composable
fun CinemaFocusScreen(
    dream: Dream,
    state: CinemaUiState,
    onPlayPause: () -> Unit,
    onScrub: (Float) -> Unit,
    onClose: () -> Unit,
) {
    FrostedPanel(modifier = Modifier.fillMaxSize(), radius = 24.dp, deep = true) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    EditorialLabel("Focused cinema")
                    Text(dream.title, color = CinemaInk.ink, style = PicoTheme.typography.titleLarge)
                }
                Button(onClick = onClose) { Text("Close") }
            }
            CinemaBezel(modifier = Modifier.fillMaxWidth().weight(1f)) {
                KenBurnsViewport(
                    dream = dream,
                    playing = state.playing,
                    playhead = state.playhead,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun MediaDock(
    dream: Dream,
    state: CinemaUiState,
    onPlayPause: () -> Unit,
    onScrub: (Float) -> Unit,
) {
    FrostedPanel(modifier = Modifier.fillMaxSize(), radius = 20.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialLabel("Media dock")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onPlayPause) { Text(if (state.playing) "Pause" else "Play") }
                Slider(
                    value = state.playhead,
                    onValueChange = onScrub,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                dream.beats.getOrNull(state.selectedBeat)?.caption ?: dream.transcript,
                color = CinemaInk.inkSoft,
                style = PicoTheme.typography.bodySmall,
                maxLines = 2,
            )
        }
    }
}

@Composable
fun StoryboardTray(
    dream: Dream,
    selectedBeat: Int,
    onSelect: (Int) -> Unit,
) {
    FrostedPanel(modifier = Modifier.fillMaxSize(), radius = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorialLabel("Storyboard tray")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                dream.beats.forEachIndexed { index, beat ->
                    Column(
                        modifier =
                            Modifier
                                .width(132.dp)
                                .clickable { onSelect(index) },
                    ) {
                        CinemaBezel(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                            KenBurnsViewport(
                                dream = dream.copy(framePaths = dream.framePaths.drop(index).take(1).ifEmpty { dream.framePaths }),
                                playing = false,
                                playhead = 0f,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            beat.title,
                            color = if (index == selectedBeat) CinemaInk.ink else CinemaInk.inkSoft,
                            style = PicoTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompanionNotesPanel(dream: Dream, onClose: () -> Unit) {
    FrostedPanel(modifier = Modifier.fillMaxSize(), radius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                EditorialLabel("Companion notes")
                Button(onClick = onClose) { Text("Done") }
            }
            Text(dream.title, color = CinemaInk.ink, style = PicoTheme.typography.titleMedium)
            Text(formatDreamDate(dream.loggedAtEpochMs), color = CinemaInk.inkSoft, style = PicoTheme.typography.labelSmall)
            TactilePill(dream.mood.label, selected = true, onClick = {})
            Text("Emotional tone", color = CinemaInk.inkSoft, style = PicoTheme.typography.labelSmall)
            Text(dream.emotionalTone, color = CinemaInk.ink, style = PicoTheme.typography.bodyMedium)
            Text("Transcript", color = CinemaInk.inkSoft, style = PicoTheme.typography.labelSmall)
            Text(dream.transcript, color = CinemaInk.ink, style = PicoTheme.typography.bodyMedium)
            Text("Symbols", color = CinemaInk.inkSoft, style = PicoTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dream.symbols.take(4).forEach { symbol ->
                    TactilePill(symbol, selected = false, onClick = {})
                }
            }
        }
    }
}
