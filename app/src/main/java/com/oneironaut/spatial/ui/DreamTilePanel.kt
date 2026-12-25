package com.oneironaut.spatial.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.oneironaut.spatial.data.Dream
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DreamTilePanel(
    dream: Dream,
    onOpen: () -> Unit,
) {
    FrostedPanel(modifier = Modifier.fillMaxSize().clickable(onClick = onOpen), radius = 20.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(dream.title, color = CinemaInk.ink, style = PicoTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        formatDreamDate(dream.loggedAtEpochMs),
                        color = CinemaInk.inkSoft,
                        style = PicoTheme.typography.labelSmall,
                    )
                }
                TactilePill(label = dream.mood.label, selected = true, onClick = onOpen)
            }
            CinemaBezel(modifier = Modifier.fillMaxWidth().height(148.dp)) {
                KenBurnsViewport(
                    dream = dream,
                    playing = true,
                    playhead = 0.2f,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (dream.stage.isProcessing) {
                EmbeddedProgressBar(progress = dream.stage.progress, label = dream.stage.label)
            } else {
                Text(
                    dream.emotionalTone.ifBlank { "Ready to watch" },
                    color = CinemaInk.inkSoft,
                    style = PicoTheme.typography.bodySmall,
                    maxLines = 1,
                )
            }
        }
    }
}

fun formatDreamDate(epochMs: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(epochMs))
