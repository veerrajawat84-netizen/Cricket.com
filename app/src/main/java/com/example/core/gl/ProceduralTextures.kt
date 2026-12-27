package com.example.core.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.random.Random

/**
 * Generates mipmapped procedural GPU textures sized according to GraphicsSettings.textureQuality.
 */
object ProceduralTextures {

    fun createGrassTexture(size: Int): Int {
        val dim = size.coerceIn(256, 1024)
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stripeCount = 12
        val stripeW = dim.toFloat() / stripeCount
        val paint = Paint()
        for (i in 0 until stripeCount) {
            paint.color = if (i % 2 == 0) Color.rgb(34, 118, 46) else Color.rgb(42, 134, 52)
            canvas.drawRect(i * stripeW, 0f, (i + 1) * stripeW, dim.toFloat(), paint)
        }
        // Subtle organic turf grain
        val rnd = Random(42)
        for (i in 0 until (dim * 4)) {
            val x = rnd.nextFloat() * dim
            val y = rnd.nextFloat() * dim
            paint.color = if (rnd.nextBoolean()) Color.argb(28, 120, 220, 120) else Color.argb(26, 18, 60, 22)
            canvas.drawRect(x, y, x + 2.5f, y + 6f, paint)
        }
        return uploadTexture(bmp, repeat = true)
    }

    fun createPitchTexture(size: Int): Int {
        val dim = size.coerceIn(256, 1024)
        val bmp = Bitmap.createBitmap(dim / 2, dim, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()

        // Clay / rolled turf gradient
        val paint = Paint()
        paint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(Color.rgb(176, 152, 108), Color.rgb(206, 181, 134), Color.rgb(176, 152, 108)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Footmarks / wear patches near both ends
        val rnd = Random(99)
        for (i in 0 until 240) {
            val y = if (i % 2 == 0) h * (0.04f + rnd.nextFloat() * 0.22f) else h * (0.74f + rnd.nextFloat() * 0.22f)
            val x = w * (0.18f + rnd.nextFloat() * 0.64f)
            paint.color = Color.argb(42, 122, 100, 68)
            canvas.drawCircle(x, y, 3f + rnd.nextFloat() * 6f, paint)
        }

        // Crisp white popping & bowling creases
        paint.color = Color.argb(240, 248, 250, 252)
        paint.strokeWidth = w * 0.025f
        val topBowl = h * 0.06f
        val topPop = h * 0.13f
        val botBowl = h * 0.94f
        val botPop = h * 0.87f
        canvas.drawLine(w * 0.05f, topBowl, w * 0.95f, topBowl, paint)
        canvas.drawLine(0f, topPop, w, topPop, paint)
        canvas.drawLine(w * 0.05f, botBowl, w * 0.95f, botBowl, paint)
        canvas.drawLine(0f, botPop, w, botPop, paint)
        // Return creases
        canvas.drawLine(w * 0.1f, topBowl, w * 0.1f, topPop + h * 0.04f, paint)
        canvas.drawLine(w * 0.9f, topBowl, w * 0.9f, topPop + h * 0.04f, paint)
        canvas.drawLine(w * 0.1f, botBowl, w * 0.1f, botPop - h * 0.04f, paint)
        canvas.drawLine(w * 0.9f, botBowl, w * 0.9f, botPop - h * 0.04f, paint)

        return uploadTexture(bmp, repeat = false)
    }

    fun createCrowdStandTexture(size: Int): Int {
        val dim = size.coerceIn(256, 512)
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()
        canvas.drawColor(Color.rgb(20, 26, 40))
        val rnd = Random(7)
        val palette = intArrayOf(
            Color.rgb(29, 78, 216),
            Color.rgb(234, 179, 8),
            Color.rgb(220, 38, 38),
            Color.rgb(248, 250, 252),
            Color.rgb(34, 197, 94),
            Color.rgb(249, 115, 22),
            Color.rgb(56, 189, 248)
        )
        val rows = 20
        val cols = 42
        val cw = dim.toFloat() / cols
        val ch = dim.toFloat() / rows
        for (r in 0 until rows) {
            // concrete step aisle
            paint.color = Color.rgb(32, 41, 59)
            canvas.drawRect(0f, r * ch, dim.toFloat(), r * ch + ch * 0.25f, paint)
            for (c in 0 until cols) {
                if (rnd.nextFloat() < 0.88f) {
                    paint.color = palette[rnd.nextInt(palette.size)]
                    val cx = c * cw + cw * 0.5f
                    val cy = r * ch + ch * 0.6f
                    canvas.drawRect(cx - cw * 0.32f, cy - ch * 0.22f, cx + cw * 0.32f, cy + ch * 0.32f, paint)
                    paint.color = Color.rgb(218, 170, 130)
                    canvas.drawCircle(cx, cy - ch * 0.28f, cw * 0.22f, paint)
                }
            }
        }
        return uploadTexture(bmp, repeat = true)
    }

    fun createAdBoardTexture(): Int {
        val bmp = Bitmap.createBitmap(512, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 512f, 0f,
            intArrayOf(Color.rgb(10, 17, 31), Color.rgb(21, 128, 61), Color.rgb(245, 158, 11), Color.rgb(10, 17, 31)),
            null,
            Shader.TileMode.REPEAT
        )
        canvas.drawRect(0f, 0f, 512f, 64f, paint)
        paint.shader = null
        paint.color = Color.WHITE
        paint.textSize = 26f
        paint.isFakeBoldText = true
        canvas.drawText("STRIKE 3D  •  LIVE CRICKET  •  PRO", 26f, 41f, paint)
        return uploadTexture(bmp, repeat = true)
    }

    private fun uploadTexture(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }
}
