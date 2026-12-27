package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.data.TrackId
import com.example.data.TrackTheme
import kotlin.random.Random

/**
 * Procedurally creates high-contrast textures uploaded directly to OpenGL ES so the game
 * delivers crisp asphalt grain, racing curbs, illuminated windows, and soft particles with zero bloat.
 */
object ProceduralTextures {

    class TextureSet(
        val asphalt: Int,
        val curb: Int,
        val terrain: Int,
        val white: Int,
        val checker: Int,
        val skyscraper: Int,
        val particle: Int,
        val shadow: Int,
        val water: Int,
        val turntable: Int,
    )

    fun createAll(trackId: TrackId): TextureSet {
        return TextureSet(
            asphalt = uploadBitmap(makeAsphalt(trackId.theme), repeat = true),
            curb = uploadBitmap(makeCurb(trackId), repeat = true),
            terrain = uploadBitmap(makeTerrain(trackId.theme), repeat = true),
            white = uploadBitmap(makeSolid(Color.WHITE), repeat = true),
            checker = uploadBitmap(makeChecker(), repeat = true),
            skyscraper = uploadBitmap(makeSkyscraper(trackId.theme), repeat = true),
            particle = uploadBitmap(makeRadialGlow(), repeat = false),
            shadow = uploadBitmap(makeShadowOval(), repeat = false),
            water = uploadBitmap(makeWater(trackId.theme), repeat = true),
            turntable = uploadBitmap(makeTurntable(), repeat = false),
        )
    }

    private fun uploadBitmap(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun makeSolid(color: Int): Bitmap {
        val b = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        b.eraseColor(color)
        return b
    }

    private fun makeAsphalt(theme: TrackTheme): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val baseColor = when (theme) {
            TrackTheme.COASTAL_SUNSET -> Color.rgb(44, 48, 56)
            TrackTheme.ALPINE_CANYON -> Color.rgb(40, 44, 52)
            TrackTheme.NEON_CYBER -> Color.rgb(20, 24, 38)
        }
        c.drawColor(baseColor)

        val paint = Paint()
        val rng = Random(42)
        // Fine aggregate noise
        for (i in 0 until 6500) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            val d = rng.nextInt(-18, 22)
            val r = (Color.red(baseColor) + d).coerceIn(8, 255)
            val g = (Color.green(baseColor) + d).coerceIn(8, 255)
            val b = (Color.blue(baseColor) + d + (if (theme == TrackTheme.NEON_CYBER) 5 else 0)).coerceIn(8, 255)
            paint.color = Color.rgb(r, g, b)
            c.drawRect(x, y, x + 2.2f, y + 2.2f, paint)
        }

        // Subtle dark rubber racing tire grooves along lane centers
        paint.color = Color.argb(46, 0, 0, 0)
        for (gx in listOf(w * 0.22f, w * 0.34f, w * 0.66f, w * 0.78f)) {
            c.drawRect(gx - 8f, 0f, gx + 8f, h.toFloat(), paint)
        }

        // Subtle wet sheen streaks on Neon Cyber
        if (theme == TrackTheme.NEON_CYBER) {
            paint.color = Color.argb(30, 0, 210, 255)
            c.drawRect(w * 0.12f, 0f, w * 0.16f, h.toFloat(), paint)
            paint.color = Color.argb(26, 255, 40, 175)
            c.drawRect(w * 0.84f, 0f, w * 0.88f, h.toFloat(), paint)
        }

        // Outer solid edge lines
        paint.color = if (theme == TrackTheme.NEON_CYBER) {
            Color.rgb(0, 238, 255)
        } else {
            Color.rgb(235, 238, 244)
        }
        c.drawRect(8f, 0f, 15f, h.toFloat(), paint)
        c.drawRect(w - 15f, 0f, w - 8f, h.toFloat(), paint)

        // Subtle shoulder stripes
        paint.color = if (theme == TrackTheme.NEON_CYBER) Color.rgb(255, 28, 162) else Color.argb(70, 255, 255, 255)
        c.drawRect(2f, 0f, 5f, h.toFloat(), paint)
        c.drawRect(w - 5f, 0f, w - 2f, h.toFloat(), paint)

        // Crisp center dashed racing line
        paint.color = if (theme == TrackTheme.NEON_CYBER) {
            Color.argb(220, 0, 235, 255)
        } else {
            Color.argb(200, 246, 200, 56)
        }
        c.drawRect(w * 0.5f - 3.5f, 20f, w * 0.5f + 3.5f, 118f, paint)
        c.drawRect(w * 0.5f - 3.5f, 148f, w * 0.5f + 3.5f, 242f, paint)

        return bmp
    }

    private fun makeCurb(trackId: TrackId): Bitmap {
        val w = 64
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p1 = Color.rgb(
            (trackId.curbPrimaryR * 255).toInt(),
            (trackId.curbPrimaryG * 255).toInt(),
            (trackId.curbPrimaryB * 255).toInt(),
        )
        val p2 = Color.rgb(
            (trackId.curbAltR * 255).toInt(),
            (trackId.curbAltG * 255).toInt(),
            (trackId.curbAltB * 255).toInt(),
        )
        val paint = Paint()
        paint.color = p1
        c.drawRect(0f, 0f, w.toFloat(), h * 0.5f, paint)
        paint.color = p2
        c.drawRect(0f, h * 0.5f, w.toFloat(), h.toFloat(), paint)
        // Subtle bevel shading
        paint.color = Color.argb(45, 0, 0, 0)
        c.drawRect(0f, 0f, 8f, h.toFloat(), paint)
        return bmp
    }

    private fun makeTerrain(theme: TrackTheme): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val base = when (theme) {
            TrackTheme.COASTAL_SUNSET -> Color.rgb(72, 112, 62)
            TrackTheme.ALPINE_CANYON -> Color.rgb(52, 74, 58)
            TrackTheme.NEON_CYBER -> Color.rgb(16, 20, 34)
        }
        c.drawColor(base)
        val paint = Paint()
        val rng = Random(99)
        if (theme == TrackTheme.NEON_CYBER) {
            // Subtle glowing cyber grid floor
            paint.color = Color.argb(70, 0, 190, 255)
            paint.strokeWidth = 2f
            for (g in 0..s step 32) {
                c.drawLine(g.toFloat(), 0f, g.toFloat(), s.toFloat(), paint)
                c.drawLine(0f, g.toFloat(), s.toFloat(), g.toFloat(), paint)
            }
        } else {
            for (i in 0 until 2000) {
                val x = rng.nextFloat() * s
                val y = rng.nextFloat() * s
                val d = rng.nextInt(-18, 22)
                paint.color = Color.rgb(
                    (Color.red(base) + d).coerceIn(10, 255),
                    (Color.green(base) + d).coerceIn(10, 255),
                    (Color.blue(base) + d).coerceIn(10, 255),
                )
                c.drawRect(x, y, x + 3f, y + 3f, paint)
            }
        }
        return bmp
    }

    private fun makeChecker(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cells = 8
        val step = s / cells
        val paint = Paint()
        for (y in 0 until cells) {
            for (x in 0 until cells) {
                paint.color = if ((x + y) % 2 == 0) Color.WHITE else Color.rgb(18, 20, 26)
                c.drawRect(
                    (x * step).toFloat(),
                    (y * step).toFloat(),
                    ((x + 1) * step).toFloat(),
                    ((y + 1) * step).toFloat(),
                    paint,
                )
            }
        }
        return bmp
    }

    private fun makeSkyscraper(theme: TrackTheme): Bitmap {
        val w = 128
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val grad = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.rgb(22, 26, 46),
                Color.rgb(10, 14, 24),
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), grad)

        val rng = Random(7)
        val paint = Paint()
        val litPalette = if (theme == TrackTheme.NEON_CYBER) {
            intArrayOf(
                Color.rgb(0, 238, 255),
                Color.rgb(255, 42, 165),
                Color.rgb(168, 85, 255),
                Color.rgb(255, 224, 130),
            )
        } else {
            intArrayOf(Color.rgb(255, 220, 150), Color.rgb(200, 225, 255))
        }

        for (row in 2 until 28) {
            for (col in 1 until 10) {
                if (rng.nextFloat() < 0.42f) {
                    paint.color = litPalette[rng.nextInt(litPalette.size)]
                    val alpha = rng.nextInt(150, 255)
                    paint.alpha = alpha
                    val x0 = col * 12f
                    val y0 = row * 9f
                    c.drawRect(x0, y0, x0 + 7f, y0 + 5f, paint)
                }
            }
        }
        // Horizontal neon trim band near top
        if (theme == TrackTheme.NEON_CYBER) {
            paint.color = Color.rgb(0, 240, 255)
            c.drawRect(0f, 10f, w.toFloat(), 15f, paint)
            paint.color = Color.rgb(255, 30, 160)
            c.drawRect(0f, 130f, w.toFloat(), 134f, paint)
        }
        return bmp
    }

    private fun makeWater(theme: TrackTheme): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(
            if (theme == TrackTheme.COASTAL_SUNSET) Color.rgb(26, 86, 128) else Color.rgb(14, 24, 42)
        )
        val paint = Paint()
        val rng = Random(12)
        for (i in 0 until 200) {
            val x = rng.nextFloat() * s
            val y = rng.nextFloat() * s
            paint.color = Color.argb(
                40,
                if (theme == TrackTheme.COASTAL_SUNSET) 255 else 100,
                if (theme == TrackTheme.COASTAL_SUNSET) 200 else 180,
                255,
            )
            c.drawRect(x, y, x + 18f, y + 2.5f, paint)
        }
        return bmp
    }

    private fun makeRadialGlow(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                s * 0.5f, s * 0.5f, s * 0.5f,
                intArrayOf(Color.argb(255, 255, 255, 255), Color.argb(140, 255, 255, 255), Color.argb(0, 255, 255, 255)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.5f, p)
        return bmp
    }

    private fun makeShadowOval(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                s * 0.5f, s * 0.5f, s * 0.5f,
                intArrayOf(Color.argb(195, 0, 0, 0), Color.argb(120, 0, 0, 0), Color.argb(0, 0, 0, 0)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.5f, p)
        return bmp
    }

    private fun makeTurntable(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(16, 22, 34))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            s * 0.5f, s * 0.5f, s * 0.5f,
            intArrayOf(Color.rgb(42, 54, 78), Color.rgb(18, 24, 38), Color.rgb(8, 12, 20)),
            floatArrayOf(0f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.5f, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = Color.argb(210, 0, 228, 255)
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.44f, p)
        p.strokeWidth = 2f
        p.color = Color.argb(110, 255, 46, 76)
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.36f, p)
        return bmp
    }
}
