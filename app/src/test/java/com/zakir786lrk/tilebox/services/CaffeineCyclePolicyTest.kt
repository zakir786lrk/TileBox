package com.zakir786lrk.tilebox.services

import com.zakir786lrk.tilebox.data.CaffeinePresetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaffeineCyclePolicyTest {

    @Test
    fun buildCycle_defaultOptions_producesExpectedSequence() {
        val cycle = CaffeineCyclePolicy.buildCycle(
            toggleOff = true,
            selectedTimedDurations = listOf(1, 5, 10, 30),
            includeInfinite = true
        )

        assertEquals(
            listOf(0, 1, 5, 10, 30, CaffeinePresetEntry.INFINITE_DURATION),
            cycle
        )
    }

    @Test
    fun nextDuration_loopsThroughFullCycleAndWrapsToOff() {
        val cycle = listOf(0, 1, 5, 10, 30, CaffeinePresetEntry.INFINITE_DURATION)

        assertEquals(1, CaffeineCyclePolicy.nextDuration(isActive = false, currentDurationMinutes = 0, cycle = cycle))
        assertEquals(5, CaffeineCyclePolicy.nextDuration(isActive = true, currentDurationMinutes = 1, cycle = cycle))
        assertEquals(10, CaffeineCyclePolicy.nextDuration(isActive = true, currentDurationMinutes = 5, cycle = cycle))
        assertEquals(30, CaffeineCyclePolicy.nextDuration(isActive = true, currentDurationMinutes = 10, cycle = cycle))
        assertEquals(
            CaffeinePresetEntry.INFINITE_DURATION,
            CaffeineCyclePolicy.nextDuration(isActive = true, currentDurationMinutes = 30, cycle = cycle)
        )
        assertEquals(
            0,
            CaffeineCyclePolicy.nextDuration(
                isActive = true,
                currentDurationMinutes = CaffeinePresetEntry.INFINITE_DURATION,
                cycle = cycle
            )
        )
    }

    @Test
    fun nextDuration_activeCustomDurationNotInCycle_turnsOffWhenOffIsEnabled() {
        val cycle = listOf(0, 5, 15)

        assertEquals(0, CaffeineCyclePolicy.nextDuration(isActive = true, currentDurationMinutes = 45, cycle = cycle))
    }

    @Test
    fun nextDuration_emptyCycle_returnsNull() {
        assertNull(CaffeineCyclePolicy.nextDuration(isActive = false, currentDurationMinutes = 0, cycle = emptyList()))
    }
}
