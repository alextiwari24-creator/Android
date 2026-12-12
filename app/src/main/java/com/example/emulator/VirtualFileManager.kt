package com.example.emulator

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VirtualFileEntry(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long
)

object VirtualFileManager {
    fun getDeviceSdRoot(context: Context, deviceId: String): File {
        val safeId = deviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }
        val root = File(context.filesDir, "virtual_sd/$safeId")
        if (!root.exists()) {
            root.mkdirs()
            File(root, "Documents").mkdirs()
            File(root, "Downloads").mkdirs()
            File(root, "Pictures/Screenshots").mkdirs()
            File(root, "Documents/readme.txt").writeText(
                "Welcome to CloudDroid Virtual Storage.\nFiles saved here persist locally for this virtual device.\n"
            )
        }
        return root
    }

    fun listEntries(dir: File): List<VirtualFileEntry> {
        val files = dir.listFiles() ?: return emptyList()
        return files
            .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
            .map { file ->
                VirtualFileEntry(
                    file = file,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModified = file.lastModified()
                )
            }
    }

    fun saveScreenshot(context: Context, deviceId: String, bitmap: Bitmap): File {
        val root = getDeviceSdRoot(context, deviceId)
        val screenshotsDir = File(root, "Pictures/Screenshots").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(screenshotsDir, "Screenshot_$stamp.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        return outFile
    }
}
