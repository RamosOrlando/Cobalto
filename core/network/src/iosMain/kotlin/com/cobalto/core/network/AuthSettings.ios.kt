package com.cobalto.core.network

import com.russhwolf.settings.Settings

actual fun createAuthSettings(): Settings = Settings()

actual fun clearAuthSettingsStorage() {
    runCatching { Settings().clear() }
}
