package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudDroidRepository
import com.example.data.DeviceLifecycleState
import com.example.data.EmulatorMode
import com.example.data.EmulatorNote
import com.example.data.MacroCategory
import com.example.data.ModelPreset
import com.example.data.ShellMacro
import com.example.data.StudioPreferences
import com.example.data.StudioPreferencesRepository
import com.example.data.VirtualDevice
import com.example.data.WallpaperStyle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CloudDroidViewModel(
    private val repository: CloudDroidRepository,
    private val prefsRepository: StudioPreferencesRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val studioPrefs: StateFlow<StudioPreferences> = prefsRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StudioPreferences()
        )

    val devicesState: StateFlow<UiState<List<VirtualDevice>>> =
        repository.observeDevices(currentUserId)
            .map<List<VirtualDevice>, UiState<List<VirtualDevice>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing devices", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load virtual devices"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val macrosState: StateFlow<UiState<List<ShellMacro>>> =
        repository.observeMacros(currentUserId)
            .map<List<ShellMacro>, UiState<List<ShellMacro>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing macros", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load macros"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val notesState: StateFlow<UiState<List<EmulatorNote>>> =
        repository.observeNotes(currentUserId)
            .map<List<EmulatorNote>, UiState<List<EmulatorNote>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing notes", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load notes"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun saveDevice(device: VirtualDevice, onCreatedId: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            if (device.id.isBlank()) {
                repository.createDevice(device)
                    .onSuccess { newId ->
                        _events.tryEmit("Provisioned ${device.name}")
                        onCreatedId?.invoke(newId)
                    }
                    .onFailure { _events.tryEmit(it.message ?: "Failed to provision device") }
            } else {
                repository.updateDevice(device)
                    .onSuccess { _events.tryEmit("Updated ${device.name}") }
                    .onFailure { _events.tryEmit(it.message ?: "Failed to update device") }
            }
        }
    }

    fun provisionQuickPreset(preset: ModelPreset, mode: EmulatorMode = EmulatorMode.LOCAL_SANDBOX) {
        val device = VirtualDevice(
            userId = currentUserId,
            name = if (mode == EmulatorMode.REMOTE_BRIDGE) "${preset.displayName} Bridge" else preset.displayName,
            modelPreset = preset.name,
            apiLevel = preset.defaultApiLevel.toLong(),
            androidVersion = preset.defaultVersion,
            screenWidth = preset.defaultWidth.toLong(),
            screenHeight = preset.defaultHeight.toLong(),
            ramGb = preset.defaultRamGb.toLong(),
            storageGb = preset.defaultStorageGb.toLong(),
            mode = mode.name,
            remoteUrl = "",
            wallpaperStyle = WallpaperStyle.AURORA.name,
            darkMode = true,
            lastState = DeviceLifecycleState.STOPPED.name
        )
        saveDevice(device)
    }

    fun updateDeviceRuntimeState(
        deviceId: String,
        lastState: DeviceLifecycleState? = null,
        darkMode: Boolean? = null,
        wallpaperStyle: WallpaperStyle? = null,
        remoteUrl: String? = null
    ) {
        viewModelScope.launch {
            repository.updateDeviceState(deviceId, lastState, darkMode, wallpaperStyle, remoteUrl)
                .onFailure { _events.tryEmit(it.message ?: "Failed to sync device state") }
        }
    }

    fun deleteDevice(device: VirtualDevice) {
        viewModelScope.launch {
            repository.deleteDevice(device.id)
                .onSuccess { _events.tryEmit("Removed ${device.name}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to remove device") }
        }
    }

    fun saveMacro(macro: ShellMacro) {
        viewModelScope.launch {
            repository.saveMacro(macro)
                .onSuccess { _events.tryEmit("Saved macro ${macro.title}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save macro") }
        }
    }

    fun deleteMacro(macro: ShellMacro) {
        viewModelScope.launch {
            repository.deleteMacro(macro.id)
                .onSuccess { _events.tryEmit("Deleted macro ${macro.title}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete macro") }
        }
    }

    fun loadStarterMacros() {
        viewModelScope.launch {
            val starters = listOf(
                ShellMacro(
                    userId = currentUserId,
                    title = "Android Version Props",
                    command = "getprop ro.build.version.release",
                    category = MacroCategory.SYSTEM.name
                ),
                ShellMacro(
                    userId = currentUserId,
                    title = "Kernel & Architecture",
                    command = "uname -a",
                    category = MacroCategory.SYSTEM.name
                ),
                ShellMacro(
                    userId = currentUserId,
                    title = "Virtual Display Size",
                    command = "wm size",
                    category = MacroCategory.DISPLAY.name
                ),
                ShellMacro(
                    userId = currentUserId,
                    title = "Installed Packages",
                    command = "pm list packages",
                    category = MacroCategory.PACKAGE.name
                ),
                ShellMacro(
                    userId = currentUserId,
                    title = "Storage Partition Usage",
                    command = "df -h",
                    category = MacroCategory.SYSTEM.name
                )
            )
            var count = 0
            starters.forEach { macro ->
                if (repository.saveMacro(macro).isSuccess) count++
            }
            _events.tryEmit("Added $count starter shell macros")
        }
    }

    fun saveNote(note: EmulatorNote) {
        viewModelScope.launch {
            repository.saveNote(note)
                .onSuccess { _events.tryEmit("Synced note \"${note.title}\"") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save note") }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete note") }
        }
    }

    fun setDarkStudioTheme(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDarkStudioTheme(enabled) }
    }

    fun setShowHardwareBezel(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowHardwareBezel(enabled) }
    }

    fun setShowGridOverlay(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setShowGridOverlay(enabled) }
    }

    private companion object {
        const val TAG = "CloudDroidVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
