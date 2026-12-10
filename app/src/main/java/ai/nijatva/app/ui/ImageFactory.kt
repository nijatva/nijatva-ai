package ai.nijatva.app.ui

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import ai.nijatva.app.data.hashString

/**
 * Draws the same deterministic placeholder artwork that the browser prototype
 * produced as an inline SVG, but into an Android bitmap so it renders offline
 * and can be saved as a PNG.
 */
object ImageFactory {

    const val WIDTH = 800
    const val HEIGHT = 500

    private val cache = LinkedHashMap<String, Bitmap>()
    private const val MAX_CACHED = 32

    @Synchronized
    fun image(prompt: String): ImageBitmap = bitmap(prompt).asImageBitmap()

    @Synchronized
    fun bitmap(prompt: String): Bitmap {
        cache[prompt]?.let { return it }
        val created = draw(prompt, WIDTH, HEIGHT)
        if (cache.size >= MAX_CACHED) {
            val first = cache.keys.firstOrNull()
            if (first != null) cache.remove(first)
        }
        cache[prompt] = created
        return created
    }

    fun saveToUri(prompt: String, resolver: ContentResolver, uri: Uri): Boolean {
        return try {
            resolver.openOutputStream(uri)?.use { output ->
                bitmap(prompt).compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
        } catch (e: Exception) {
            false
        }
    }

    private fun draw(prompt: String, width: Int, height: Int): Bitmap {
        val hash = hashString(prompt)
        val hue = Math.floorMod(hash, 360)
        val hue2 = Math.floorMod(hue + 55, 360)
        val hue3 = Math.floorMod(hue + 200, 360)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background.
        val background = Paint(Paint.ANTI_ALIAS_FLAG)
        background.shader = LinearGradient(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            intArrayOf(hsl(hue, 0.55f, 0.12f), hsl(hue2, 0.6f, 0.2f), hsl(hue3, 0.55f, 0.14f)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

        // Blobs.
        val blobs = Paint(Paint.ANTI_ALIAS_FLAG)
        blobs.maskFilter = BlurMaskFilter(42f, BlurMaskFilter.Blur.NORMAL)
        blobs.alpha = 97 // about 0.38 opacity
        for (i in 0 until 5) {
            val seed = Math.floorMod(hash ushr (i * 3), 1000)
            val cx = 90f + Math.floorMod(seed, 620).toFloat()
            val cy = 80f + Math.floorMod(seed * 7, 320).toFloat()
            val r = 90f + Math.floorMod(seed, 170).toFloat()
            blobs.color = hsl(Math.floorMod(hue + i * 47, 360), 0.8f, 0.62f)
            canvas.drawCircle(cx, cy, r, blobs)
        }

        // Rings.
        val rings = Paint(Paint.ANTI_ALIAS_FLAG)
        rings.style = Paint.Style.STROKE
        rings.strokeWidth = 1.2f
        rings.alpha = 115
        rings.color = hsl(hue3, 0.9f, 0.8f)
        for (i in 0 until 4) {
            canvas.drawCircle(640f, 120f, 60f + i * 55f, rings)
        }

        // Caption strip.
        val caption = prompt.take(90).replace(Regex("[<>&\"]"), "")
        val textPaint = TextPaint()
        textPaint.isAntiAlias = true
        textPaint.textSize = 17f
        textPaint.color = Color.rgb(235, 238, 246)
        val ellipsized = TextUtils.ellipsize(caption, textPaint, width - 68f, TextUtils.TruncateAt.END)
        val textWidth = textPaint.measureText(ellipsized.toString())
        val strip = Paint(Paint.ANTI_ALIAS_FLAG)
        strip.color = Color.rgb(0, 0, 0)
        strip.alpha = 107 // about 0.42
        canvas.drawRoundRect(28f, 392f, 28f + textWidth + 34f, 448f, 14f, 14f, strip)
        canvas.drawText(ellipsized.toString(), 48f, 426f, textPaint)

        // Small "generated" mark.
        val mark = Paint(Paint.ANTI_ALIAS_FLAG)
        mark.color = Color.rgb(255, 255, 255)
        mark.alpha = 140
        mark.textSize = 12f
        canvas.drawText("NIJATVA · GENERATED", 48f, 58f, mark)

        return bitmap
    }

    private fun hsl(hue: Int, saturation: Float, lightness: Float): Int {
        val c = (1 - Math.abs(2 * lightness - 1)) * saturation
        val hp = Math.floorMod(hue, 360) / 60.0
        val x = (c * (1 - Math.abs(hp % 2 - 1))).toFloat()
        val m = lightness - c / 2
        val rgb = when (hp.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color.rgb(
            ((rgb.first + m) * 255).toInt(),
            ((rgb.second + m) * 255).toInt(),
            ((rgb.third + m) * 255).toInt(),
        )
    }
}
