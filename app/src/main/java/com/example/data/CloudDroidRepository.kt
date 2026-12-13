package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudDroidRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing CloudDroid.")
    }

    fun observeDevices(userId: String): Flow<List<VirtualDevice>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/devices"
        emitAll(
            db.collection("users").document(userId).collection("devices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VirtualDevice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMacros(userId: String): Flow<List<ShellMacro>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/macros"
        emitAll(
            db.collection("users").document(userId).collection("macros")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShellMacro::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotes(userId: String): Flow<List<EmulatorNote>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EmulatorNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createDevice(device: VirtualDevice): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices"
        return try {
            val uid = requireUserId()
            val cleanName = device.name.trim().take(50)
            require(cleanName.isNotEmpty()) { "Device name cannot be empty." }
            val cleanUrl = device.remoteUrl.trim().take(500)
            val apiLevel = device.apiLevel.coerceIn(30L, 36L)
            val width = device.screenWidth.coerceIn(320L, 3200L)
            val height = device.screenHeight.coerceIn(480L, 3600L)
            val ram = device.ramGb.coerceIn(2L, 32L)
            val storage = device.storageGb.coerceIn(16L, 1024L)
            val androidVer = device.androidVersion.trim().ifBlank { "15" }.take(16)

            val docRef = db.collection("users").document(uid).collection("devices").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "modelPreset" to device.presetEnum.name,
                "apiLevel" to apiLevel,
                "androidVersion" to androidVer,
                "screenWidth" to width,
                "screenHeight" to height,
                "ramGb" to ram,
                "storageGb" to storage,
                "mode" to device.modeEnum.name,
                "remoteUrl" to cleanUrl,
                "wallpaperStyle" to device.wallpaperEnum.name,
                "darkMode" to device.darkMode,
                "lastState" to device.stateEnum.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDevice(device: VirtualDevice): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/${device.id}"
        return try {
            val uid = requireUserId()
            require(device.id.isNotBlank()) { "Device ID cannot be blank." }
            val cleanName = device.name.trim().take(50)
            require(cleanName.isNotEmpty()) { "Device name cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("devices").document(device.id)
            docPath = docRef.path
            val updates = mapOf(
                "name" to cleanName,
                "modelPreset" to device.presetEnum.name,
                "apiLevel" to device.apiLevel.coerceIn(30L, 36L),
                "androidVersion" to device.androidVersion.trim().ifBlank { "15" }.take(16),
                "screenWidth" to device.screenWidth.coerceIn(320L, 3200L),
                "screenHeight" to device.screenHeight.coerceIn(480L, 3600L),
                "ramGb" to device.ramGb.coerceIn(2L, 32L),
                "storageGb" to device.storageGb.coerceIn(16L, 1024L),
                "mode" to device.modeEnum.name,
                "remoteUrl" to device.remoteUrl.trim().take(500),
                "wallpaperStyle" to device.wallpaperEnum.name,
                "darkMode" to device.darkMode,
                "lastState" to device.stateEnum.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceState(
        deviceId: String,
        lastState: DeviceLifecycleState? = null,
        darkMode: Boolean? = null,
        wallpaperStyle: WallpaperStyle? = null,
        remoteUrl: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            require(deviceId.isNotBlank()) { "Device ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lastState != null) updates["lastState"] = lastState.name
            if (darkMode != null) updates["darkMode"] = darkMode
            if (wallpaperStyle != null) updates["wallpaperStyle"] = wallpaperStyle.name
            if (remoteUrl != null) updates["remoteUrl"] = remoteUrl.trim().take(500)
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            require(deviceId.isNotBlank()) { "Device ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMacro(macro: ShellMacro): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros"
        return try {
            val uid = requireUserId()
            val cleanTitle = macro.title.trim().take(60)
            val cleanCmd = macro.command.trim().take(300)
            require(cleanTitle.isNotEmpty()) { "Macro title cannot be empty." }
            require(cleanCmd.isNotEmpty()) { "Macro command cannot be empty." }

            val colRef = db.collection("users").document(uid).collection("macros")
            if (macro.id.isBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "command" to cleanCmd,
                        "category" to macro.categoryEnum.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = colRef.document(macro.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "command" to cleanCmd,
                        "category" to macro.categoryEnum.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (macro.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMacro(macroId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros/$macroId"
        return try {
            val uid = requireUserId()
            require(macroId.isNotBlank()) { "Macro ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("macros").document(macroId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNote(note: EmulatorNote): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = note.title.trim().take(80)
            val cleanContent = note.content.take(2000)
            val cleanDevice = note.deviceName.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Note title cannot be empty." }

            val colRef = db.collection("users").document(uid).collection("notes")
            if (note.id.isBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "deviceName" to cleanDevice,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = colRef.document(note.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "deviceName" to cleanDevice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (note.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
