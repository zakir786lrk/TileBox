package com.zakir786lrk.tilebox.services

import com.zakir786lrk.tilebox.data.CaffeinePresetEntry

/**
 * Computes the Quick Settings tile cycle sequence and next target duration for Caffeine mode.
 */
object CaffeineCyclePolicy {

    fun buildCycle(
        toggleOff: Boolean,
        selectedTimedDurations: List<Int>,
        includeInfinite: Boolean
    ): List<Int> = buildList {
        if (toggleOff) {
            add(CaffeinePresetEntry.OFF_DURATION)
        }
        addAll(
            selectedTimedDurations
                .filter { it > 0 }
                .distinct()
                .sorted()
        )
        if (includeInfinite) {
            add(CaffeinePresetEntry.INFINITE_DURATION)
        }
    }

    fun nextDuration(
        isActive: Boolean,
        currentDurationMinutes: Int,
        cycle: List<Int>
    ): Int? {
        if (cycle.isEmpty()) return null

        val currentCode = if (isActive) {
            currentDurationMinutes
        } else {
            CaffeinePresetEntry.OFF_DURATION
        }

        val currentIndex = cycle.indexOf(currentCode)
        if (currentIndex != -1) {
            return cycle[(currentIndex + 1) % cycle.size]
        }

        return if (isActive) {
            if (cycle.contains(CaffeinePresetEntry.OFF_DURATION)) {
                CaffeinePresetEntry.OFF_DURATION
            } else {
                cycle.first()
            }
        } else {
            cycle.firstOrNull { it != CaffeinePresetEntry.OFF_DURATION } ?: cycle.first()
        }
    }
}
