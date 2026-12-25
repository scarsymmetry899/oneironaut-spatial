package com.oneironaut.spatial.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.render.AtmosphericScenePainter
import kotlin.math.roundToInt

@Composable
fun KenBurnsViewport(
    dream: Dream,
    playing: Boolean,
    playhead: Float,
    modifier: Modifier = Modifier,
) {
    val frames =
        remember(dream.id, dream.framePaths, dream.beats, dream.stage) {
            val loaded =
                dream.framePaths.mapNotNull { path ->
                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                }
            if (loaded.isNotEmpty()) {
                loaded
            } else {
                dream.beats.ifEmpty {
                    listOf(
                        com.oneironaut.spatial.data.StoryboardBeat(0, dream.title, dream.transcript, dream.transcript),
                    )
                }.map { beat ->
                    AtmosphericScenePainter.paint(dream, beat, 960, 540).asImageBitmap()
                }
            }
        }
    val transition = rememberInfiniteTransition(label = "kenburns")
    val motion by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "kenburns-motion",
    )
    val t = if (playing) motion else playhead
    val beatCount = frames.size.coerceAtLeast(1)
    val scaled = (playhead.coerceIn(0f, 0.999f) * beatCount)
    val index = scaled.toInt().coerceIn(0, beatCount - 1)
    val next = (index + 1).coerceAtMost(beatCount - 1)
    val local = if (playing) t else scaled - index
    val crossfade = if (playing) ((t * beatCount) % 1f) else local
    val currentIndex = if (playing) ((t * (beatCount - 1).coerceAtLeast(1))).toInt().coerceIn(0, beatCount - 1) else index
    val upcoming = (currentIndex + 1).coerceAtMost(beatCount - 1)

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun drawFrame(frameIndex: Int, alpha: Float, zoomBias: Float) {
                val image = frames.getOrNull(frameIndex) ?: return
                val zoom = 1.08f + 0.08f * t + zoomBias
                val dx = (size.width * 0.04f * (t - 0.5f) * if (frameIndex % 2 == 0) 1f else -1f)
                val dy = (size.height * 0.03f * (0.5f - t))
                val dstW = (size.width * zoom).roundToInt()
                val dstH = (size.height * zoom).roundToInt()
                withTransform({
                    translate(left = dx - (dstW - size.width) / 2f, top = dy - (dstH - size.height) / 2f)
                }) {
                    drawImage(
                        image = image,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(dstW, dstH),
                        alpha = alpha,
                    )
                }
            }
            drawFrame(currentIndex, 1f, 0f)
            if (upcoming != currentIndex) {
                drawFrame(upcoming, crossfade.coerceIn(0f, 1f), 0.02f)
            }
        }
    }
}
