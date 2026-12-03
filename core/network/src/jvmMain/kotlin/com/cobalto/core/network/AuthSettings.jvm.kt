package com.cobalto.core.network

import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import java.util.prefs.Preferences

private const val AUTH_PREFS_NODE = "com/cobalto/auth"

actual fun createAuthSettings(): Settings {
    val node = Preferences.userRoot().node(AUTH_PREFS_NODE)
    return PreferencesSettings(node)
}

actual fun clearAuthSettingsStorage() {
    runCatching {
        val node = Preferences.userRoot().node(AUTH_PREFS_NODE)
        node.clear()
        node.flush()
    }
    // Also clean up any legacy session keys previously written to userRoot() by default Settings()
    runCatching {
        val root = Preferences.userRoot()
        root.remove("session")
        root.remove("code_verifier")
        root.flush()
    }
}
