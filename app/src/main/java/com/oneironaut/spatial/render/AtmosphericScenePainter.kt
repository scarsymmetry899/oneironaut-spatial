package com.oneironaut.spatial.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.data.ScenePalette
import com.oneironaut.spatial.data.StoryboardBeat
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin
import kotlin.random.Random

object AtmosphericScenePainter {
    fun writeBeatFrame(dream: Dream, beat: StoryboardBeat, outputPath: String, width: Int = 1280, height: Int = 720): String {
        val bitmap = paint(dream, beat, width, height)
        val file = File(outputPath)
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bitmap.recycle()
        return outputPath
    }

    fun paint(dream: Dream, beat: StoryboardBeat, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = paletteFor(dream.palette)
        val sky = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                palette.skyTop, palette.skyBottom,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), sky)
        when (dream.palette) {
            ScenePalette.TWILIGHT -> paintTwilight(canvas, width, height, beat.index, palette)
            ScenePalette.RAIN -> paintRain(canvas, width, height, beat.index, palette)
            ScenePalette.CORRIDOR -> paintCorridor(canvas, width, height, beat.index, palette)
            ScenePalette.COASTLINE -> paintCoast(canvas, width, height, beat.index, palette)
            ScenePalette.INTERIOR -> paintInterior(canvas, width, height, beat.index, palette)
        }
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f,
                height / 2f,
                width * 0.72f,
                intArrayOf(0x00000000, 0x66000000),
                floatArrayOf(0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignette)
        return bitmap
    }

    private fun paintTwilight(canvas: Canvas, w: Int, h: Int, beat: Int, p: Palette) {
        val ground = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.ground }
        canvas.drawRect(0f, h * 0.62f, w.toFloat(), h.toFloat(), ground)
        val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.72f, h * 0.38f, w * 0.18f, p.accent, 0x00C9844A, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(w * 0.72f, h * 0.38f, w * 0.18f, sun)
        val tree = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.silhouette }
        val rng = Random(11 + beat)
        repeat(9) { i ->
            val x = w * (0.08f + i * 0.1f)
            val trunkH = h * (0.18f + rng.nextFloat() * 0.08f)
            canvas.drawRect(x, h * 0.62f - trunkH, x + 10f, h * 0.64f, tree)
            canvas.drawCircle(x + 5f, h * 0.62f - trunkH, 34f + beat * 2f, tree)
        }
        paintPath(canvas, w, h, p.path)
    }

    private fun paintRain(canvas: Canvas, w: Int, h: Int, beat: Int, p: Palette) {
        val wall = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.ground }
        canvas.drawRect(0f, h * 0.18f, w * 0.22f, h.toFloat(), wall)
        canvas.drawRect(w * 0.78f, h * 0.18f, w.toFloat(), h.toFloat(), wall)
        val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55D7E2EA }
        canvas.drawRect(w * 0.22f, h * 0.18f, w * 0.78f, h * 0.78f, glass)
        val rain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x88E8EEF2.toInt()
            strokeWidth = 2f
        }
        val rng = Random(21 + beat)
        repeat(70) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            canvas.drawLine(x, y, x - 8f, y + 28f, rain)
        }
        val floor = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.path }
        canvas.drawRect(0f, h * 0.78f, w.toFloat(), h.toFloat(), floor)
        val lamp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
        canvas.drawCircle(w * 0.5f, h * 0.28f, 10f + beat, lamp)
    }

    private fun paintCorridor(canvas: Canvas, w: Int, h: Int, beat: Int, p: Palette) {
        val left = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.32f, h * 0.28f)
            lineTo(w * 0.32f, h * 0.78f)
            lineTo(0f, h.toFloat())
            close()
        }
        val right = Path().apply {
            moveTo(w.toFloat(), 0f)
            lineTo(w * 0.68f, h * 0.28f)
            lineTo(w * 0.68f, h * 0.78f)
            lineTo(w.toFloat(), h.toFloat())
            close()
        }
        canvas.drawPath(left, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.ground })
        canvas.drawPath(right, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.silhouette })
        canvas.drawRect(w * 0.32f, h * 0.28f, w * 0.68f, h * 0.78f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.skyBottom })
        val carpet = Path().apply {
            moveTo(w * 0.18f, h.toFloat())
            lineTo(w * 0.42f, h * 0.78f)
            lineTo(w * 0.58f, h * 0.78f)
            lineTo(w * 0.82f, h.toFloat())
            close()
        }
        canvas.drawPath(carpet, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.path })
        val door = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
        canvas.drawRect(w * 0.08f, h * 0.34f, w * 0.2f, h * 0.72f, door)
        canvas.drawRect(w * 0.8f, h * 0.34f, w * 0.92f, h * 0.72f, door)
        val window = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9C7A2.toInt() }
        canvas.drawRect(w * 0.44f, h * 0.36f, w * 0.56f, h * 0.58f, window)
        if (beat >= 2) {
            canvas.drawRect(w * 0.46f, h * 0.5f, w * 0.54f, h * 0.58f, Paint().apply { color = 0xFF6E7A55.toInt() })
        }
    }

    private fun paintCoast(canvas: Canvas, w: Int, h: Int, beat: Int, p: Palette) {
        canvas.drawRect(0f, h * 0.52f, w.toFloat(), h * 0.7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        canvas.drawRect(0f, h * 0.7f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.ground })
        val foam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x66E8EEF0
            strokeWidth = 3f
        }
        var x = 0f
        while (x < w) {
            val y = h * 0.7f + sin((x / 40f) + beat) * 6f
            canvas.drawLine(x, y, x + 24f, y, foam)
            x += 28f
        }
        val boat = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.silhouette }
        val bx = w * (0.28f + beat * 0.04f)
        canvas.drawRoundRect(bx, h * 0.64f, bx + 120f, h * 0.7f, 12f, 12f, boat)
        canvas.drawRect(bx + 54f, h * 0.52f, bx + 60f, h * 0.64f, boat)
    }

    private fun paintInterior(canvas: Canvas, w: Int, h: Int, beat: Int, p: Palette) {
        canvas.drawRect(0f, h * 0.58f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.ground })
        canvas.drawRect(w * 0.12f, h * 0.18f, w * 0.42f, h * 0.52f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8FA4B0.toInt() })
        val lamp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.7f, h * 0.4f, 160f, p.accent, 0x00000000, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(w * 0.7f, h * 0.4f, 160f, lamp)
        canvas.drawRect(w * 0.58f, h * 0.5f, w * 0.86f, h * 0.58f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.path })
        if (beat > 0) {
            val rain = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66DDE6EA; strokeWidth = 2f }
            repeat(18) { i ->
                val x = w * 0.14f + i * 12f
                canvas.drawLine(x, h * 0.2f, x - 4f, h * 0.5f, rain)
            }
        }
    }

    private fun paintPath(canvas: Canvas, w: Int, h: Int, color: Int) {
        val path = Path().apply {
            moveTo(w * 0.42f, h.toFloat())
            lineTo(w * 0.48f, h * 0.62f)
            lineTo(w * 0.54f, h * 0.62f)
            lineTo(w * 0.7f, h.toFloat())
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun paletteFor(scene: ScenePalette): Palette =
        when (scene) {
            ScenePalette.TWILIGHT -> Palette(0xFF2C3344.toInt(), 0xFFC9844A.toInt(), 0xFF3E4634.toInt(), 0xFF1C2118.toInt(), 0xFF8A7355.toInt(), 0xFFE2B07A.toInt())
            ScenePalette.RAIN -> Palette(0xFF6E7C86.toInt(), 0xFF9AA7B0.toInt(), 0xFF4E585C.toInt(), 0xFF2F3638.toInt(), 0xFF6A6258.toInt(), 0xFFD8C39A.toInt())
            ScenePalette.CORRIDOR -> Palette(0xFF3A332C.toInt(), 0xFF5A4E42.toInt(), 0xFF2A241F.toInt(), 0xFF1A1613.toInt(), 0xFF6B3A3A.toInt(), 0xFFC4A46A.toInt())
            ScenePalette.COASTLINE -> Palette(0xFF4C5A68.toInt(), 0xFF8A97A3.toInt(), 0xFF3A4448.toInt(), 0xFF23292C.toInt(), 0xFF5C5348.toInt(), 0xFF6E8494.toInt())
            ScenePalette.INTERIOR -> Palette(0xFF2A2724.toInt(), 0xFF4A433C.toInt(), 0xFF3A332C.toInt(), 0xFF1C1916.toInt(), 0xFF6A5644.toInt(), 0xFFE0B56A.toInt())
        }

    private data class Palette(
        val skyTop: Int,
        val skyBottom: Int,
        val ground: Int,
        val silhouette: Int,
        val path: Int,
        val accent: Int,
    )
}
