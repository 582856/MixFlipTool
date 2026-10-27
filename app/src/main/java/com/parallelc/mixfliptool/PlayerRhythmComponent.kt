package com.parallelc.mixfliptool

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Handler
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import android.view.View
import androidx.palette.graphics.Palette
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil

class PlayerRhythmComponent(context: Context) : AutoCloseable {
    private val renderer = OriginalRhythmView(context)
    val view: View = renderer
    private val handler = Handler(context.mainLooper)
    private var nativeSkipped = 0
    private var lastNativeTime = 0L
    private var lastFallback = 0L
    private var lastBitmap: Bitmap? = null
    private var lastTop = false
    val density = context.resources.displayMetrics.density
    val width = (98f * density + .5f).toInt()
    val height = (64f * density + .5f).toInt()

    init {
        // MiAnimViewRender uses a random recoil below the audio-driven target.
        // Preserve the original 98 x 64 dp geometry and white-under-color alpha layering.
        Log.i("MixFlipRhythm", "renderer=${view.javaClass.name}; standalone=true; size=${width}x$height")
    }

    fun update(state: JSONObject) {
        if (state.optString("rhythmSource") == "native_fft") {
            if (!state.has("fft")) return
            val bytes = Base64.decode(state.getString("fft"), Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            val values = FloatArray(buffer.remaining())
            buffer.get(values)
            if (view.visibility != View.VISIBLE || values.isEmpty()) return
            val captureRate = state.optInt("captureRate")
            if (captureRate <= 0) return
            val interval = 1000f / captureRate
            if (320f > interval) {
                val gap = 320f - interval
                if (gap > interval) {
                    val previous = nativeSkipped++
                    if (previous > 0) {
                        if (nativeSkipped >= ceil(320f / interval).toInt()) nativeSkipped = 0
                        return
                    }
                } else if (++nativeSkipped > (interval / gap).toInt()) {
                    nativeSkipped = 0
                    return
                }
            }
            val target = originalRhythmFftLevel(values)
            val now = SystemClock.uptimeMillis()
            val time = if (now - lastNativeTime < interval) lastNativeTime + interval.toLong() else now
            lastNativeTime = time
            handler.postAtTime({ renderer.target(target, time) }, time)
        } else {
            val now = SystemClock.uptimeMillis()
            // The original player delivers targets about every 320 ms; its two animators draw between them.
            if (now - lastFallback >= 320L) {
                lastFallback = now
                val target = ceil(state.optDouble("level", 0.0).coerceIn(0.0, 1.0) * 12).toInt()
                renderer.target(target, now)
            }
        }
    }

    fun updateArtwork(bitmap: Bitmap?, cameraOnTop: Boolean) {
        if (lastBitmap === bitmap && lastTop == cameraOnTop) return
        lastBitmap = bitmap
        lastTop = cameraOnTop
        val color = if (bitmap == null) Color.WHITE else runCatching {
            val y = (bitmap.height * if (cameraOnTop) .8f else .02f).toInt()
            val cropHeight = (bitmap.height * .18f).toInt().coerceAtLeast(1)
            val crop = Bitmap.createBitmap(bitmap, 0, y, bitmap.width, cropHeight.coerceAtMost(bitmap.height - y))
            val palette = try {
                Palette.from(crop).clearFilters().maximumColorCount(16).generate()
            } finally { crop.recycle() }
            RhythmColors.from(palette)
        }.getOrElse {
            Log.w("MixFlipRhythm", "Original palette unavailable", it)
            Color.WHITE
        }
        renderer.rhythmColor = color
        view.invalidate()
    }

    override fun close() {
        handler.removeCallbacksAndMessages(null)
        renderer.close()
    }
}

internal fun originalRhythmFftLevel(values: FloatArray): Int {
    val stride = (values.size / 2 / 1024).coerceAtLeast(1)
    var maximum = -15f
    for (index in 0 until minOf(1024, values.size)) {
        val amplitude = values[index * stride] * values.size * 2f
        val level = kotlin.math.abs(((20 * kotlin.math.log10(amplitude.toDouble()) / 60).coerceIn(-1.0, 1.0) * 12).toFloat())
        if (level > maximum) maximum = level
    }
    return ceil(maximum.toDouble()).toInt().coerceIn(0, 12)
}
