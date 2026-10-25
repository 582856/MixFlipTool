package com.parallelc.mixfliptool

import org.junit.Assert.assertEquals
import org.junit.Test

class OuterDisplayPowerPolicyTest {
    @Test fun anInteractiveInnerScreenKeepsStaticOuterContentOutOfSuspend() {
        assertEquals(3, OuterDisplayPowerHooks.idleDozeState(false, 1))
        assertEquals(3, OuterDisplayPowerHooks.idleDozeState(false, 2))
        assertEquals(4, OuterDisplayPowerHooks.idleDozeState(false, 0))
        assertEquals(4, OuterDisplayPowerHooks.idleDozeState(false, 3))
    }

    @Test fun streamingOuterContentSurvivesInnerLockAndUnlockWithoutPowerModeChanges() {
        for (wakefulness in listOf(1, 0, 3, 1, 0)) {
            assertEquals(3, OuterDisplayPowerHooks.idleDozeState(true, wakefulness))
        }
        assertEquals(4, OuterDisplayPowerHooks.idleDozeState(false, 0))
    }

}
