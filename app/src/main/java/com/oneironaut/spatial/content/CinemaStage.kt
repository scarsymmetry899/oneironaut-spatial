package com.oneironaut.spatial.content

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.oneironaut.spatial.platform.SpatialApplication
import com.oneironaut.spatial.ui.CinemaFocusScreen
import com.oneironaut.spatial.ui.CompanionNotesPanel
import com.oneironaut.spatial.ui.DreamTilePanel
import com.oneironaut.spatial.ui.HudBar
import com.oneironaut.spatial.ui.LogDreamPanel
import com.oneironaut.spatial.ui.MediaDock
import com.oneironaut.spatial.ui.StoryboardTray
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.SpatialViewAttachments
import com.pico.spatial.ui.foundation.content.panelSize
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CinemaStage() {
    val context = LocalContext.current
    val session = (context.applicationContext as SpatialApplication).session
    val state by session.state.collectAsState()
    val dreams = session.visibleDreams()
    val focused = session.focusedDream()
    val holders = remember { mutableMapOf<String, Entity>() }

    val hudSize = panelSize(980.dp, 168.dp)
    val tileSize = panelSize(360.dp, 268.dp)
    val cinemaSize = panelSize(860.dp, 520.dp)
    val dockSize = panelSize(760.dp, 132.dp)
    val traySize = panelSize(820.dp, 148.dp)
    val notesSize = panelSize(380.dp, 560.dp)
    val logSize = panelSize(460.dp, 620.dp)

    Box(Modifier.fillMaxSize()) {
        SpatialView(
            modifier = Modifier.fillMaxSize(),
            attachments = {
                AttachmentPanel(id = "hud", size = hudSize) {
                    PicoTheme {
                        HudBar(
                            state = state,
                            onMood = session::setMoodFilter,
                            onToggleSort = session::toggleSort,
                            onDimCinema = session::setDimCinema,
                            onLogDream = { session.setLogOpen(true) },
                        )
                    }
                }
                dreams.take(8).forEach { dream ->
                    AttachmentPanel(id = tileId(dream.id), size = tileSize) {
                        PicoTheme {
                            DreamTilePanel(dream = dream, onOpen = { session.focus(dream.id) })
                        }
                    }
                }
                if (focused != null) {
                    AttachmentPanel(id = "cinema", size = cinemaSize) {
                        PicoTheme {
                            CinemaFocusScreen(
                                dream = focused,
                                state = state,
                                onPlayPause = { session.setPlaying(!state.playing) },
                                onScrub = session::setPlayhead,
                                onClose = { session.focus(null) },
                            )
                        }
                    }
                    AttachmentPanel(id = "dock", size = dockSize) {
                        PicoTheme {
                            MediaDock(
                                dream = focused,
                                state = state,
                                onPlayPause = { session.setPlaying(!state.playing) },
                                onScrub = session::setPlayhead,
                            )
                        }
                    }
                    AttachmentPanel(id = "tray", size = traySize) {
                        PicoTheme {
                            StoryboardTray(
                                dream = focused,
                                selectedBeat = state.selectedBeat,
                                onSelect = session::selectBeat,
                            )
                        }
                    }
                    AttachmentPanel(id = "notes", size = notesSize) {
                        PicoTheme {
                            CompanionNotesPanel(dream = focused, onClose = { session.focus(null) })
                        }
                    }
                }
                if (state.logOpen) {
                    AttachmentPanel(id = "log", size = logSize) {
                        PicoTheme {
                            LogDreamPanel(
                                onSave = session::logDream,
                                onClose = { session.setLogOpen(false) },
                            )
                        }
                    }
                }
            },
            update = { content, attachments ->
                place(holders, content, attachments, "hud", 0f, 0.92f, -1.72f, 0f)
                val visible = dreams.take(8)
                visible.forEachIndexed { index, dream ->
                    val count = visible.size.coerceAtLeast(1)
                    val spread = 78f
                    val yaw = if (count == 1) 0f else -spread / 2f + spread * index / (count - 1).coerceAtLeast(1)
                    val rad = Math.toRadians(yaw.toDouble())
                    val radius = 2.35f
                    val x = (sin(rad) * radius).toFloat()
                    val z = (-cos(rad) * radius).toFloat()
                    val y = 1.46f + if (index % 2 == 0) 0.04f else -0.02f
                    val dimPush = if (state.dimCinema) 0.08f else 0f
                    place(holders, content, attachments, tileId(dream.id), x, y, z + dimPush, -yaw)
                }
                if (focused != null) {
                    place(holders, content, attachments, "cinema", 0f, 1.48f, -1.58f, 0f)
                    place(holders, content, attachments, "dock", 0f, 1.02f, -1.42f, 0f)
                    place(holders, content, attachments, "tray", 0f, 0.78f, -1.50f, 0f)
                    place(holders, content, attachments, "notes", 0.92f, 1.40f, -1.74f, -16f)
                }
                if (state.logOpen) {
                    place(holders, content, attachments, "log", -0.88f, 1.32f, -1.52f, 14f)
                }
            },
            initial = { content, attachments ->
                place(holders, content, attachments, "hud", 0f, 0.92f, -1.72f, 0f)
            },
        )
    }
}

private fun tileId(dreamId: String) = "tile-$dreamId"

private fun place(
    holders: MutableMap<String, Entity>,
    content: SpatialViewContent,
    attachments: SpatialViewAttachments,
    id: String,
    x: Float,
    y: Float,
    z: Float,
    yaw: Float,
) {
    val panel = attachments.entity(id) ?: return
    val holder =
        holders.getOrPut(id) {
            Entity().also { entity ->
                entity.addChild(panel)
                content.addEntity(entity)
            }
        }
    holder.components[TransformComponent::class.java]?.apply {
        position = Vector3(x, y, z)
        eulerAngles = EulerAngles(0f, yaw, 0f)
    }
}
