package com.zakir786lrk.tilebox.utils

object Constants {
    const val PRIVATE_DNS_MODE = "private_dns_mode"
    const val PRIVATE_DNS_SPECIFIER = "private_dns_specifier" // Hostname for DNS_MODE_ON
    const val ADB_ENABLED = "adb_enabled" // USB Debugging (0 or 1)
    const val ADB_WIFI_ENABLED = "adb_wifi_enabled" // Wireless Debugging (0 or 1)
    const val DEVELOPMENT_SETTINGS_ENABLED =
        "development_settings_enabled" // Developer Options (0 or 1)

    const val DNS_MODE_OFF = "off"
    const val DNS_MODE_AUTO = "opportunistic"
    const val DNS_MODE_ON = "hostname"

    const val TILE_ONLY_DETECTION = "tile_only"
    const val BACKGROUND_DETECTION = "background"

    // Per-network DNS actions
    const val WIFI_DNS_ACTION_DEFAULT = "default"

    // Network type constants
    const val NETWORK_TYPE_WIFI = "wifi"
    const val NETWORK_TYPE_MOBILE = "mobile"
    const val NETWORK_TYPE_NONE = "none"

    // Shortcut actions
    const val ACTION_DNS_OFF = "com.zakir786lrk.tilebox.action.DNS_OFF"
    const val ACTION_DNS_AUTO = "com.zakir786lrk.tilebox.action.DNS_AUTO"
    const val ACTION_DNS_ADGUARD = "com.zakir786lrk.tilebox.action.DNS_ADGUARD"
    const val ACTION_DNS_CLOUDFLARE = "com.zakir786lrk.tilebox.action.DNS_CLOUDFLARE"
    const val ACTION_DNS_QUAD9 = "com.zakir786lrk.tilebox.action.DNS_QUAD9"
    const val ACTION_DNS_CUSTOM = "com.zakir786lrk.tilebox.action.DNS_CUSTOM"
    const val ACTION_USB_ON = "com.zakir786lrk.tilebox.action.USB_ON"
    const val ACTION_USB_OFF = "com.zakir786lrk.tilebox.action.USB_OFF"
    const val ACTION_CAFFEINE_OFF = "com.zakir786lrk.tilebox.action.CAFFEINE_OFF"
    const val ACTION_CAFFEINE_5M = "com.zakir786lrk.tilebox.action.CAFFEINE_5M"
    const val ACTION_CAFFEINE_10M = "com.zakir786lrk.tilebox.action.CAFFEINE_10M"
    const val ACTION_CAFFEINE_30M = "com.zakir786lrk.tilebox.action.CAFFEINE_30M"
    const val ACTION_CAFFEINE_INFINITE = "com.zakir786lrk.tilebox.action.CAFFEINE_INFINITE"
    const val ACTION_POWER_MENU = "com.zakir786lrk.tilebox.action.POWER_MENU"
    const val ACTION_LOCK_SCREEN = "com.zakir786lrk.tilebox.action.LOCK_SCREEN"

    // Shortcut intent extras
    const val EXTRA_DNS_ENTRY_ID = "extra_dns_entry_id"

    // Caffeine service actions & extras
    const val CAFFEINE_CHANNEL_ID = "caffeine_service_channel"
    const val CAFFEINE_NOTIFICATION_ID = 3001
    const val ACTION_CAFFEINE_START = "com.zakir786lrk.tilebox.service.CAFFEINE_START"
    const val ACTION_CAFFEINE_STOP = "com.zakir786lrk.tilebox.service.CAFFEINE_STOP"
    const val ACTION_CAFFEINE_EXTEND = "com.zakir786lrk.tilebox.service.CAFFEINE_EXTEND"
    const val EXTRA_CAFFEINE_DURATION_MINUTES = "extra_caffeine_duration_minutes"
    const val CAFFEINE_DURATION_OFF = 0
    const val CAFFEINE_DURATION_INFINITE = -1
    const val CAFFEINE_EXTEND_MINUTES = 5
}
