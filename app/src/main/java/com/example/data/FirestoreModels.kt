package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ModelPreset(
    val displayName: String,
    val defaultWidth: Int,
    val defaultHeight: Int,
    val defaultRamGb: Int,
    val defaultStorageGb: Int,
    val defaultApiLevel: Int,
    val defaultVersion: String,
    val isTablet: Boolean = false
) {
    PIXEL_9_PRO("Pixel 9 Pro", 1080, 2400, 12, 256, 35, "15"),
    GALAXY_S24_ULTRA("Galaxy S24 Ultra", 1440, 3120, 12, 512, 34, "14"),
    TABLET_PRO("Pixel Tablet Pro", 1600, 2560, 8, 128, 35, "15", isTablet = true),
    FOLD_STUDIO("Fold Studio", 1812, 2176, 16, 512, 35, "15", isTablet = true),
    CUSTOM("Custom Device", 1080, 1920, 8, 128, 35, "15");

    companion object {
        fun safeValueOf(raw: String): ModelPreset =
            entries.firstOrNull { it.name == raw } ?: PIXEL_9_PRO
    }
}

enum class EmulatorMode(val label: String) {
    LOCAL_SANDBOX("Local Sandbox"),
    REMOTE_BRIDGE("Remote Bridge");

    companion object {
        fun safeValueOf(raw: String): EmulatorMode =
            entries.firstOrNull { it.name == raw } ?: LOCAL_SANDBOX
    }
}

enum class WallpaperStyle(val label: String) {
    AURORA("Aurora"),
    OBSIDIAN("Obsidian"),
    EMERALD_GRID("Emerald Grid"),
    CYBER_BLUE("Cyber Blue");

    companion object {
        fun safeValueOf(raw: String): WallpaperStyle =
            entries.firstOrNull { it.name == raw } ?: AURORA
    }
}

enum class DeviceLifecycleState {
    STOPPED,
    RUNNING,
    PAUSED;

    companion object {
        fun safeValueOf(raw: String): DeviceLifecycleState =
            entries.firstOrNull { it.name == raw } ?: STOPPED
    }
}

enum class MacroCategory(val label: String) {
    SYSTEM("System"),
    NETWORK("Network"),
    PACKAGE("Packages"),
    DISPLAY("Display"),
    CUSTOM("Custom");

    companion object {
        fun safeValueOf(raw: String): MacroCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

@Keep
@IgnoreExtraProperties
data class VirtualDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val modelPreset: String = ModelPreset.PIXEL_9_PRO.name,
    val apiLevel: Long = 35L,
    val androidVersion: String = "15",
    val screenWidth: Long = 1080L,
    val screenHeight: Long = 2400L,
    val ramGb: Long = 12L,
    val storageGb: Long = 256L,
    val mode: String = EmulatorMode.LOCAL_SANDBOX.name,
    val remoteUrl: String = "",
    val wallpaperStyle: String = WallpaperStyle.AURORA.name,
    val darkMode: Boolean = true,
    val lastState: String = DeviceLifecycleState.STOPPED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val presetEnum: ModelPreset get() = ModelPreset.safeValueOf(modelPreset)
    val modeEnum: EmulatorMode get() = EmulatorMode.safeValueOf(mode)
    val wallpaperEnum: WallpaperStyle get() = WallpaperStyle.safeValueOf(wallpaperStyle)
    val stateEnum: DeviceLifecycleState get() = DeviceLifecycleState.safeValueOf(lastState)
}

@Keep
@IgnoreExtraProperties
data class ShellMacro(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val command: String = "",
    val category: String = MacroCategory.SYSTEM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: MacroCategory get() = MacroCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class EmulatorNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val deviceName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
