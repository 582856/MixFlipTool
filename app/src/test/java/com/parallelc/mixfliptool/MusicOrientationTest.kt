package com.parallelc.mixfliptool

import org.junit.Assert.*
import org.junit.Test

class MusicOrientationTest {
    @Test fun rawGravityUsesTheSameCoverCoordinatesAcrossFoldsAndPanelPowerModes() {
        for ((values, expected) in listOf(
            floatArrayOf(9.700f, .016f, 179f) to 0,
            floatArrayOf(-.151f, 9.793f, 88f) to 0,
            floatArrayOf(-.145f, 9.799f, 41f) to 0,
            floatArrayOf(8.830f, -4.086f, 50f) to 180,
            floatArrayOf(-9.700f, -.016f, 179f) to 180
        )) {
            val state = MusicOrientation()
            val (y, z) = musicCoverGravity(values[0], values[1], values[2])
            assertFalse(state.update(0f, y, z, 0, 0L))
            state.update(0f, y, z, 0, 500L)
            assertEquals(expected, state.degrees)
            assertFalse(state.update(0f, y, z, 0, 1_000L))
        }
    }

    @Test fun measuredUprightCoverReadingsStayNormalWhenTheLowerHalfFolds() {
        val state = MusicOrientation()
        for ((index, values) in listOf(
            floatArrayOf(.021f, 9.002f, -3.699f),
            floatArrayOf(-.034f, 8.867f, -3.993f)
        ).withIndex()) {
            val now = index * 1_000L
            assertFalse(state.update(values[0], values[1], values[2], 0, now))
            assertFalse(state.update(values[0], values[1], values[2], 0, now + 500L))
            assertEquals(0, state.degrees)
        }
    }

    @Test fun swipesFollowTheVisibleDirectionInBothOrientations() {
        // Positive window X is a visible swipe left when the phone is inverted.
        assertEquals("next", musicSwipeCommand(-400f, false))
        assertEquals("previous", musicSwipeCommand(400f, false))
        assertEquals("previous", musicSwipeCommand(-400f, true))
        assertEquals("next", musicSwipeCommand(400f, true))
    }

    @Test fun theInvertedButtonsMatchTheirVisibleIcons() {
        assertEquals("previous", musicButtonCommand("previous", false))
        assertEquals("next", musicButtonCommand("next", false))
        assertEquals("previous", musicButtonCommand("next", true))
        assertEquals("next", musicButtonCommand("previous", true))
        assertEquals("playPause", musicButtonCommand("playPause", true))
    }

    @Test fun invertedLayoutMovesTheCoverAndControlsVerticallyWithoutResizing() {
        val coverOffset = musicVerticalOffset(211f, 791f, 1392f, 1f)
        assertEquals(601f, 211f + coverOffset, 0f)
        assertEquals(1181f, 791f + coverOffset, 0f)
        val controlsOffset = musicVerticalOffset(1156f, 1312f, 1392f, 1f)
        assertEquals(80f, 1156f + controlsOffset, 0f)
        assertEquals(236f, 1312f + controlsOffset, 0f)
        assertEquals(0f, musicVerticalOffset(211f, 791f, 1392f, 0f), 0f)
        assertEquals(coverOffset / 2f, musicVerticalOffset(211f, 791f, 1392f, .5f), 0f)
    }

    @Test fun switchesBetweenUprightAndInvertedAfterThePoseSettles() {
        val state = MusicOrientation()
        var started = 1_000L
        for ((x, y, degrees) in listOf(Triple(0f, -9.8f, 180), Triple(0f, 9.8f, 0))) {
            assertFalse(state.update(x, y, 0f, 0, started))
            assertFalse(state.update(x, y, 0f, 0, started + 399))
            assertTrue(state.update(x, y, 0f, 0, started + 400))
            assertEquals(degrees, state.degrees)
            started += 1_000
        }
    }

    @Test fun diagonalAndFlatReadingsCancelAPendingTurn() {
        val state = MusicOrientation()
        state.update(0f, -9.8f, 0f, 0, 0)
        state.update(6.9f, 6.9f, 0f, 0, 300)
        assertFalse(state.update(0f, -9.8f, 0f, 0, 500))
        state.update(0f, 0f, 9.8f, 0, 700)
        assertFalse(state.update(0f, -9.8f, 0f, 0, 1_000))
        assertEquals(0, state.degrees)
        assertTrue(state.update(0f, -9.8f, 0f, 0, 1_400))
    }

    @Test fun aSmallShakeCannotSwitchBackAcrossTheDiagonal() {
        val state = MusicOrientation()
        state.update(0f, -9.8f, 0f, 0, 0)
        state.update(0f, -9.8f, 0f, 0, 400)
        for (now in 500L..1_500L step 100L) {
            assertFalse(state.update(6.5f, -7.3f, 0f, 0, now))
        }
        assertEquals(180, state.degrees)
    }

    @Test fun accountsForTheWindowsExistingDisplayRotation() {
        val state = MusicOrientation()
        assertFalse(state.update(0f, -9.8f, 0f, 2, 0))
        assertFalse(state.update(0f, -9.8f, 0f, 2, 500))
        assertEquals(0, state.degrees)
        state.update(0f, 9.8f, 0f, 2, 600)
        assertTrue(state.update(0f, 9.8f, 0f, 2, 1_000))
        assertEquals(180, state.degrees)
    }

    @Test fun sidewaysPosesKeepThePreviousOrientation() {
        val state = MusicOrientation()
        for (x in listOf(9.8f, -9.8f)) {
            assertFalse(state.update(x, 0f, 0f, 0, 0))
            assertFalse(state.update(x, 0f, 0f, 0, 500))
            assertEquals(0, state.degrees)
        }
        state.update(0f, -9.8f, 0f, 0, 600)
        state.update(0f, -9.8f, 0f, 0, 1_000)
        assertFalse(state.update(9.8f, 0f, 0f, 0, 1_500))
        assertFalse(state.update(9.8f, 0f, 0f, 0, 2_000))
        assertEquals(180, state.degrees)
    }

    @Test fun ignoresInvalidValuesFreeFallAndStrongAcceleration() {
        val state = MusicOrientation()
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, 0f, 20f)) {
            state.update(x, 0f, 0f, 0, 0)
            assertFalse(state.update(x, 0f, 0f, 0, 500))
        }
        assertEquals(0, state.degrees)
    }

    @Test fun theMeasuredInvertedCoverPoseStaysStableWhenTheLowerHalfMoves() {
        val state = MusicOrientation()
        // Values read from the cover-half sensor at the user's half-folded listening position.
        state.update(.043f, -8.889f, -4.122f, 0, 0)
        assertTrue(state.update(.043f, -8.889f, -4.122f, 0, 400))
        assertEquals(180, state.degrees)
        assertFalse(state.update(.043f, -8.889f, -4.122f, 0, 800))
    }
}
