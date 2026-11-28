package com.zakir786lrk.tilebox.data

import com.google.gson.annotations.SerializedName

/**
 * Represents an active or selectable Caffeine duration entry.
 * Positive values represent minutes; [INFINITE_DURATION] (-1) represents indefinite awake mode.
 */
data class CaffeinePresetEntry(
    @field:SerializedName("durationMinutes")
    val durationMinutes: Int,
    @field:SerializedName("isSelectedForCycle")
    val isSelectedForCycle: Boolean = true,
    @field:SerializedName("isPredefined")
    val isPredefined: Boolean = true
) {
    companion object {
        const val OFF_DURATION = 0
        const val INFINITE_DURATION = -1

        val DEFAULT_CYCLE_PRESETS: List<CaffeinePresetEntry> = listOf(
            CaffeinePresetEntry(durationMinutes = 1, isSelectedForCycle = true, isPredefined = true),
            CaffeinePresetEntry(durationMinutes = 5, isSelectedForCycle = true, isPredefined = true),
            CaffeinePresetEntry(durationMinutes = 10, isSelectedForCycle = true, isPredefined = true),
            CaffeinePresetEntry(durationMinutes = 30, isSelectedForCycle = true, isPredefined = true),
            CaffeinePresetEntry(durationMinutes = 60, isSelectedForCycle = false, isPredefined = true)
        )
    }
}

data class CaffeineRuntimeState(
    val isActive: Boolean = false,
    val durationMinutes: Int = CaffeinePresetEntry.OFF_DURATION,
    val endTimeElapsedMs: Long = 0L
)
