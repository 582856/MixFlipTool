package com.parallelc.mixfliptool

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlin.math.abs
import kotlin.math.roundToInt

/** Artwork selection and HSL adjustment used by the original mini player. */
internal object RhythmColors {
    fun from(palette: Palette): Int {
        val swatches = palette.swatches.sortedByDescending { it.population }
        val total = swatches.sumOf { it.population }
        val vibrant = palette.vibrantSwatch
        val dominant = palette.dominantSwatch
        val color = when {
            vibrant != null && vibrant.population.toFloat() / total >= .4f -> vibrant.rgb
            dominant == null -> 0
            dominant.population.toFloat() / total >= .9f || swatches.size <= 1 -> dominant.rgb
            else -> select(swatches, dominant)
        }
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        val lightness = hsl[2]
        val squared = abs(.5f - lightness) * 100f * abs(.5f - lightness) * 100f / 800f
        hsl[1] = when ((lightness * 100f).roundToInt()) {
            in 1..4 -> hsl[1] / (abs(1f - lightness) / lightness * .5f)
            in 5..14 -> hsl[1] / (squared - lightness)
            in 15..19 -> hsl[1] / squared
            in 20..70 -> hsl[1]
            in 71..95 -> hsl[1] / (squared * 2f)
            in 96..99 -> hsl[1] / (lightness / (1f - lightness) * .5f)
            else -> 0f
        }
        return if (hsl[1].toDouble() < .05 || hsl[1].toDouble() < .15 && lightness.toDouble() < .1 ||
            lightness.toDouble() < .05 || lightness.toDouble() > .98 ||
            hsl[1].toDouble() < .1 && lightness.toDouble() > .9) Color.WHITE
        else ColorUtils.HSLToColor(floatArrayOf(hsl[0], 1f, .5f))
    }

    private fun select(swatches: List<Palette.Swatch>, dominant: Palette.Swatch): Int {
        val second = swatches[1]
        val firstWeight = weight(swatches, dominant)
        val secondWeight = weight(swatches, second)
        if (swatches.size == 2) return when {
            colorful(dominant) && secondWeight <= firstWeight -> dominant.rgb
            colorful(second) && secondWeight >= firstWeight * .4f -> second.rgb
            else -> dominant.rgb
        }
        val third = swatches[2]
        val thirdWeight = weight(swatches, third)
        return when {
            colorful(dominant) && secondWeight <= firstWeight && thirdWeight <= firstWeight -> dominant.rgb
            colorful(second) && secondWeight >= firstWeight * .4f && secondWeight >= thirdWeight -> second.rgb
            colorful(third) && thirdWeight >= firstWeight * .4f -> third.rgb
            colorful(second) && secondWeight >= firstWeight * .4f -> second.rgb
            else -> listOf(dominant to firstWeight, second to secondWeight, third to thirdWeight)
                .filter { colorful(it.first) && dominant.population >= 8 }
                .sortedByDescending { it.second }.firstOrNull()?.first?.rgb ?: dominant.rgb
        }
    }

    private fun colorful(swatch: Palette.Swatch): Boolean {
        val hsl = swatch.hsl
        return hsl[2] in .1f.. .85f && hsl[1] > .05f || hsl[2] in .85f.. .9f && hsl[1] > .15f
    }

    private fun weight(swatches: List<Palette.Swatch>, target: Palette.Swatch): Int =
        swatches.filter { other ->
            val a = target.hsl
            val b = other.hsl
            near(a[0].roundToInt(), b[0].roundToInt(), 360, 10) &&
                near((a[1] * 100f).roundToInt(), (b[1] * 100f).roundToInt(), 100, 40) &&
                near((a[2] * 100f).roundToInt(), (b[2] * 100f).roundToInt(), 100, 30)
        }.sumOf { it.population }

    private fun near(a: Int, b: Int, range: Int, tolerance: Int): Boolean =
        abs(a - b) <= tolerance || abs(a - b) >= range - tolerance
}
