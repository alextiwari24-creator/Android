package com.example.emulator

import android.os.Build
import com.example.data.VirtualDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ShellResult(
    val output: String,
    val launchApp: VirtualApp? = null,
    val requestScreencap: Boolean = false,
    val clearConsole: Boolean = false
)

object VirtualShellExecutor {
    suspend fun execute(
        rawCommand: String,
        device: VirtualDevice,
        virtualSdDir: File
    ): ShellResult = withContext(Dispatchers.IO) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return@withContext ShellResult("")

        val parts = cmd.split(Regex("\\s+"))
        val bin = parts.first().lowercase(Locale.ROOT)
        val args = parts.drop(1)

        when (bin) {
            "clear", "cls" -> ShellResult("", clearConsole = true)
            "help", "?" -> ShellResult(
                buildString {
                    appendLine("CloudDroid Virtual ADB Shell (API ${device.apiLevel})")
                    appendLine("Built-in commands:")
                    appendLine("  help                  Show available commands")
                    appendLine("  getprop [key]         Read virtual/host system properties")
                    appendLine("  wm size               Show virtual display resolution")
                    appendLine("  pm list packages      List virtual Android apps")
                    appendLine("  am start <app>        Launch app (browser, files, notes, calc, settings)")
                    appendLine("  screencap             Capture PNG screenshot of virtual screen")
                    appendLine("  ls [path]             List virtual SD card directory")
                    appendLine("  cat <file>            Read a text file in virtual SD card")
                    appendLine("  uname -a | id | date  Run host/kernel diagnostic command")
                    appendLine("  df -h | env           Show storage & runtime environment")
                    appendLine("  clear                 Clear terminal buffer")
                }.trimEnd()
            )
            "wm" -> {
                when (args.firstOrNull()?.lowercase(Locale.ROOT)) {
                    "size" -> ShellResult("Physical size: ${device.screenWidth}x${device.screenHeight}")
                    "density" -> ShellResult("Physical density: ${if (device.presetEnum.isTablet) 320 else 440}")
                    else -> ShellResult("Usage: wm [size|density]")
                }
            }
            "pm" -> {
                if (args.take(2) == listOf("list", "packages")) {
                    ShellResult(
                        """
                        package:com.clouddroid.launcher
                        package:com.clouddroid.browser
                        package:com.clouddroid.terminal
                        package:com.clouddroid.files
                        package:com.clouddroid.notes
                        package:com.clouddroid.calculator
                        package:com.clouddroid.settings
                        """.trimIndent()
                    )
                } else {
                    ShellResult("Usage: pm list packages")
                }
            }
            "am" -> {
                if (args.firstOrNull() == "start" && args.size >= 2) {
                    val target = args[1].lowercase(Locale.ROOT)
                    val app = when {
                        target.contains("browser") || target.contains("web") -> VirtualApp.BROWSER
                        target.contains("file") -> VirtualApp.FILES
                        target.contains("note") -> VirtualApp.NOTES
                        target.contains("calc") -> VirtualApp.CALCULATOR
                        target.contains("setting") -> VirtualApp.SETTINGS
                        target.contains("home") || target.contains("launcher") -> VirtualApp.HOME
                        else -> null
                    }
                    if (app != null) {
                        ShellResult("Starting: Intent { act=android.intent.action.MAIN cmp=${app.packageName} }", launchApp = app)
                    } else {
                        ShellResult("Error: Activity class {$target} does not exist.")
                    }
                } else {
                    ShellResult("Usage: am start <browser|files|notes|calc|settings|home>")
                }
            }
            "screencap" -> ShellResult("Capturing virtual framebuffer...", requestScreencap = true)
            "echo" -> ShellResult(cmd.removePrefix("echo").trimStart())
            "whoami" -> ShellResult("shell@${device.name.lowercase(Locale.ROOT).replace(" ", "_")}")
            "pwd" -> ShellResult("/sdcard")
            "ls" -> {
                val sub = args.firstOrNull()?.removePrefix("/sdcard")?.trim('/') ?: ""
                val targetDir = File(virtualSdDir, sub).canonicalFile
                if (!targetDir.path.startsWith(virtualSdDir.canonicalPath) || !targetDir.exists()) {
                    ShellResult("ls: $sub: No such file or directory")
                } else {
                    val entries = targetDir.listFiles()?.sortedBy { it.name } ?: emptyList()
                    if (entries.isEmpty()) ShellResult("(empty)")
                    else ShellResult(entries.joinToString("\n") { f ->
                        val tag = if (f.isDirectory) "<DIR>" else "${f.length()} B"
                        "${f.name.padEnd(28)} $tag"
                    })
                }
            }
            "cat" -> {
                val rel = args.firstOrNull()?.removePrefix("/sdcard")?.trim('/')
                if (rel.isNullOrBlank()) {
                    ShellResult("Usage: cat <filename>")
                } else {
                    val file = File(virtualSdDir, rel).canonicalFile
                    if (!file.path.startsWith(virtualSdDir.canonicalPath) || !file.isFile) {
                        ShellResult("cat: $rel: No such file")
                    } else {
                        ShellResult(file.readText().take(4000))
                    }
                }
            }
            "getprop" -> {
                val props = mapOf(
                    "ro.product.model" to device.presetEnum.displayName,
                    "ro.build.version.release" to device.androidVersion,
                    "ro.build.version.sdk" to device.apiLevel.toString(),
                    "ro.product.cpu.abi" to (Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"),
                    "ro.clouddroid.mode" to device.mode,
                    "ro.clouddroid.ram_gb" to device.ramGb.toString(),
                    "persist.sys.theme" to if (device.darkMode) "dark" else "light"
                )
                val key = args.firstOrNull()
                if (key == null) {
                    ShellResult(props.entries.joinToString("\n") { "[${it.key}]: [${it.value}]" })
                } else {
                    ShellResult(props[key] ?: runSystemCommand(listOf("getprop", key)))
                }
            }
            "date" -> {
                val fmt = SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US)
                ShellResult(fmt.format(Date()))
            }
            "uname", "id", "uptime", "df", "env" -> ShellResult(runSystemCommand(parts))
            else -> ShellResult("sh: $bin: command not found (type 'help' for built-in commands)")
        }
    }

    private fun runSystemCommand(command: List<String>): String {
        return try {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            output.trim().ifEmpty { "(no output)" }.take(4000)
        } catch (e: Exception) {
            "Error executing ${command.first()}: ${e.localizedMessage ?: "unavailable"}"
        }
    }
}
