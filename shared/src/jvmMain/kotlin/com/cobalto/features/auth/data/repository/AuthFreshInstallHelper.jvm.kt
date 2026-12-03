package com.cobalto.features.auth.data.repository

import com.cobalto.core.network.clearAuthSettingsStorage
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes
import java.util.prefs.Preferences

actual suspend fun checkFreshInstallAndClearSessionIfNeeded(signOutAction: suspend () -> Unit) {
    try {
        val currentFingerprint = computeDesktopInstallFingerprint()
        val markerFile = getInstallMarkerFile()
        val savedFingerprint = if (markerFile.exists()) {
            runCatching { markerFile.readText().trim() }.getOrNull()
        } else {
            null
        }

        if (savedFingerprint != currentFingerprint) {
            // Fresh install (or reinstall after uninstall) detected on Desktop
            runCatching { signOutAction() }
            runCatching { clearAuthSettingsStorage() }
            runCatching {
                val legacyNode = Preferences.userNodeForPackage(AuthRepositoryImpl::class.java)
                legacyNode.clear()
                legacyNode.flush()
            }
            runCatching {
                markerFile.parentFile?.mkdirs()
                markerFile.writeText(currentFingerprint)
            }
        }
    } catch (_: Exception) {
        // Never block app startup on marker I/O failure
    }
}

private fun computeDesktopInstallFingerprint(): String {
    val jpackageAppPath = System.getProperty("jpackage.app-path")
    if (!jpackageAppPath.isNullOrBlank()) {
        val appFile = File(jpackageAppPath)
        if (appFile.exists()) {
            val attrs = runCatching {
                Files.readAttributes(appFile.toPath(), BasicFileAttributes::class.java)
            }.getOrNull()
            if (attrs != null) {
                val created = attrs.creationTime().toMillis()
                val modified = attrs.lastModifiedTime().toMillis()
                val key = attrs.fileKey()?.toString().orEmpty()
                return "installed:${appFile.absolutePath}:$created:$modified:$key"
            }
            return "installed:${appFile.absolutePath}:${appFile.lastModified()}"
        }
    }
    // Dev mode (running from Gradle/IDE without jpackage): stable per workspace directory
    val userDir = System.getProperty("user.dir").orEmpty()
    return "dev:$userDir"
}

private fun getInstallMarkerFile(): File {
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    val userHome = System.getProperty("user.home") ?: "."
    val appDataDir = when {
        osName.contains("win") -> {
            val localAppData = System.getenv("LOCALAPPDATA")
            if (!localAppData.isNullOrBlank()) File(localAppData, "Cobalto")
            else File(userHome, "AppData/Local/Cobalto")
        }
        osName.contains("mac") -> {
            File(userHome, "Library/Application Support/Cobalto")
        }
        else -> {
            val xdgDataHome = System.getenv("XDG_DATA_HOME")
            if (!xdgDataHome.isNullOrBlank()) File(xdgDataHome, "cobalto")
            else File(userHome, ".local/share/cobalto")
        }
    }
    return File(appDataDir, ".install_fingerprint")
}
