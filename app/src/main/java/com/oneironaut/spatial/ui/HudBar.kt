package com.oneironaut.spatial.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.oneironaut.spatial.data.DreamMood
import com.oneironaut.spatial.session.CinemaUiState
import com.oneironaut.spatial.session.WallSort
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

@Composable
fun HudBar(
    state: CinemaUiState,
    onMood: (DreamMood?) -> Unit,
    onToggleSort: () -> Unit,
    onDimCinema: (Boolean) -> Unit,
    onLogDream: () -> Unit,
) {
    FrostedPanel(radius = 24.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    EditorialLabel("Oneironaut Spatial")
                    Text("Dream cinema wall", color = CinemaInk.ink, style = PicoTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    SegmentedSwitch(
                        left = "Passthrough",
                        right = "Dim Cinema",
                        rightSelected = state.dimCinema,
                        onChange = onDimCinema,
                    )
                    Button(onClick = onLogDream) { Text("+ Log Dream") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TactilePill("All", selected = state.moodFilter == null, onClick = { onMood(null) })
                DreamMood.entries.forEach { mood ->
                    TactilePill(mood.label, selected = state.moodFilter == mood, onClick = { onMood(mood) })
                }
                TactilePill(
                    label = if (state.sort == WallSort.RECENT) "Recent" else "By mood",
                    selected = true,
                    onClick = onToggleSort,
                )
            }
        }
    }
}
