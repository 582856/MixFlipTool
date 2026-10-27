package com.parallelc.mixfliptool

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.view.animation.AnticipateOvershootInterpolator
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs
import kotlin.random.Random

/** Standalone port of CloudMusic 9.6.10's MiAnimViewRender; no player Application or resources are used. */
internal class OriginalRhythmView(context: Context) : View(context), AutoCloseable {
    /** Supplies display density without starting the player's Application singleton. */
    private val density = resources.displayMetrics.density
    private val colorPaint = Paint()
    private val whitePaint = Paint().apply { color = Color.WHITE }
    private val alphas = intArrayOf(38, 51, 77, 102, 128, 153, 166, 179, 191, 204, 217, 230, 255)
    private val heights = floatArrayOf(6f, 6f, 7f, 9f, 10f, 13f, 16f, 20f, 26f, 34f, 42f, 52f, 64f)
    private val tops = floatArrayOf(0f, 6f, 11f, 15f, 19f, 22f, 24f, 25.5f, 27f, 27.55f,
        28.5f, 29f, 29f, 29f, 28.5f, 27.55f, 27f, 25.5f, 24f, 22f, 19f, 15f, 11f, 6f, 0f)
    private var level = 0
    private var recoil = 0
    private var lastTarget = 0L
    var rhythmColor = Color.WHITE
    private var cancelling = false
    private val rise = ValueAnimator().apply { interpolator = AnticipateOvershootInterpolator() }
    private val fall = ValueAnimator().apply { interpolator = DecelerateInterpolator() }

    init {
        for (animator in listOf(rise, fall)) animator.addUpdateListener {
            level = (it.animatedValue as Int).coerceIn(0, 12)
            invalidate()
        }
        rise.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (!cancelling) fall.start()
            }
        })
    }

    fun target(value: Int, time: Long) {
        val previous = lastTarget
        lastTarget = time
        if (previous == 0L) return
        val target = value.coerceIn(0, 12)
        close()
        rise.setIntValues(recoil, target)
        val nextRecoil = Random.nextInt(target + 1)
        fall.setIntValues(target, nextRecoil)
        recoil = nextRecoil
        rise.duration = ((time - previous) / 2L).coerceAtLeast(0L)
        fall.duration = rise.duration
        rise.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (index in 0..24) {
            val distance = abs(index - 12)
            val active = distance <= level
            colorPaint.color = if (active) rhythmColor else Color.WHITE
            colorPaint.alpha = if (active) alphas[distance] else 30
            val left = index * (2f * density + 2f * density)
            val top = tops[index] * density
            val right = left + 2f * density
            val bottom = top + heights[distance] * density
            val radius = 2f * density
            if (active) canvas.drawRoundRect(left, top, right, bottom, radius, radius, whitePaint)
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, colorPaint)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        close()
    }

    override fun close() {
        // Cancelling the rise also invokes onAnimationEnd; do not restart the fall while detaching.
        cancelling = true
        rise.cancel()
        fall.cancel()
        cancelling = false
    }
}
