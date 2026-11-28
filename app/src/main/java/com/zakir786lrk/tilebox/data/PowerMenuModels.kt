package com.zakir786lrk.tilebox.data

import com.google.gson.annotations.SerializedName

enum class PowerMenuAction(
    val id: String,
    val requiresPrivilege: Boolean,
    val supportsAccessibility: Boolean,
    val isDestructive: Boolean
) {
    POWER_OFF(
        id = "power_off",
        requiresPrivilege = true,
        supportsAccessibility = false,
        isDestructive = true
    ),
    REBOOT(
        id = "reboot",
        requiresPrivilege = true,
        supportsAccessibility = false,
        isDestructive = true
    ),
    REBOOT_RECOVERY(
        id = "reboot_recovery",
        requiresPrivilege = true,
        supportsAccessibility = false,
        isDestructive = true
    ),
    REBOOT_BOOTLOADER(
        id = "reboot_bootloader",
        requiresPrivilege = true,
        supportsAccessibility = false,
        isDestructive = true
    ),
    RESTART_SYSTEMUI(
        id = "restart_systemui",
        requiresPrivilege = true,
        supportsAccessibility = false,
        isDestructive = true
    ),
    SAFE_MODE(
        id = "safe_mode",
        requiresPrivilege = true,
        supportsAccessibility = false,
        isDestructive = true
    ),
    LOCK_SCREEN(
        id = "lock_screen",
        requiresPrivilege = false,
        supportsAccessibility = true,
        isDestructive = false
    ),
    SCREENSHOT(
        id = "screenshot",
        requiresPrivilege = false,
        supportsAccessibility = true,
        isDestructive = false
    ),
    SYSTEM_POWER_DIALOG(
        id = "system_power_dialog",
        requiresPrivilege = false,
        supportsAccessibility = true,
        isDestructive = false
    );

    companion object {
        val DEFAULT_ENABLED_IDS: Set<String> = setOf(
            POWER_OFF.id,
            REBOOT.id,
            REBOOT_RECOVERY.id,
            REBOOT_BOOTLOADER.id,
            RESTART_SYSTEMUI.id,
            LOCK_SCREEN.id,
            SYSTEM_POWER_DIALOG.id
        )

        fun fromId(id: String?): PowerMenuAction? = entries.firstOrNull { it.id == id }
    }
}

enum class PowerMenuBackend(val persistedValue: String) {
    @SerializedName("auto")
    AUTO("auto"),
    @SerializedName("root")
    ROOT("root"),
    @SerializedName("shizuku")
    SHIZUKU("shizuku"),
    @SerializedName("accessibility")
    ACCESSIBILITY("accessibility");

    companion object {
        fun fromPersistedValue(value: String?): PowerMenuBackend =
            entries.firstOrNull { it.persistedValue == value } ?: AUTO
    }
}
