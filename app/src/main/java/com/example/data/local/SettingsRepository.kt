package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.BoothSettings
import com.example.data.model.ConnectionMode
import com.example.data.model.PrintMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<BoothSettings> = _settings.asStateFlow()

    private fun readSettings(): BoothSettings {
        val modeName = prefs.getString(KEY_PREFERRED_MODE, ConnectionMode.WIFI_REMOTE.name)
        val printMethodName = prefs.getString(KEY_PRINT_METHOD, PrintMethod.ANDROID_PRINT.name)
        return BoothSettings(
            preferredMode = runCatching { ConnectionMode.valueOf(modeName ?: "") }
                .getOrDefault(ConnectionMode.WIFI_REMOTE),
            sonyWifiHost = prefs.getString(KEY_WIFI_HOST, "192.168.122.1") ?: "192.168.122.1",
            sonyWifiPort = prefs.getInt(KEY_WIFI_PORT, 8080),
            countdownSeconds = prefs.getInt(KEY_COUNTDOWN, 3).coerceIn(1, 10),
            intervalSeconds = prefs.getInt(KEY_INTERVAL, 2).coerceIn(1, 8),
            autoPrintEnabled = prefs.getBoolean(KEY_AUTO_PRINT, true),
            autoPrintDelaySeconds = prefs.getInt(KEY_AUTO_PRINT_DELAY, 5).coerceIn(2, 15),
            defaultCopies = prefs.getInt(KEY_DEFAULT_COPIES, 1).coerceIn(1, 5),
            printMethod = runCatching { PrintMethod.valueOf(printMethodName ?: "") }
                .getOrDefault(PrintMethod.ANDROID_PRINT),
            directPrinterIp = prefs.getString(KEY_PRINTER_IP, "192.168.1.50") ?: "192.168.1.50",
            directPrinterPort = prefs.getInt(KEY_PRINTER_PORT, 9100),
            mirrorLiveView = prefs.getBoolean(KEY_MIRROR_LIVE, true),
            showGridOverlay = prefs.getBoolean(KEY_SHOW_GRID, false),
            saveToGallery = prefs.getBoolean(KEY_SAVE_GALLERY, true),
            activeTemplateId = prefs.getString(KEY_ACTIVE_TEMPLATE, "tpl_strip_classic")
                ?: "tpl_strip_classic",
            eventTitle = prefs.getString(KEY_EVENT_TITLE, "MALAM PUNCAK 2026")
                ?: "MALAM PUNCAK 2026",
            eventSubtitle = prefs.getString(KEY_EVENT_SUBTITLE, "Studio Alpha • Jakarta")
                ?: "Studio Alpha • Jakarta",
            previewModeEnabled = prefs.getBoolean(KEY_PREVIEW_MODE, false),
            soundBeepEnabled = prefs.getBoolean(KEY_SOUND_BEEP, true)
        )
    }

    fun update(transform: (BoothSettings) -> BoothSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_PREFERRED_MODE, next.preferredMode.name)
            .putString(KEY_WIFI_HOST, next.sonyWifiHost.trim())
            .putInt(KEY_WIFI_PORT, next.sonyWifiPort.coerceIn(1, 65535))
            .putInt(KEY_COUNTDOWN, next.countdownSeconds.coerceIn(1, 10))
            .putInt(KEY_INTERVAL, next.intervalSeconds.coerceIn(1, 8))
            .putBoolean(KEY_AUTO_PRINT, next.autoPrintEnabled)
            .putInt(KEY_AUTO_PRINT_DELAY, next.autoPrintDelaySeconds.coerceIn(2, 15))
            .putInt(KEY_DEFAULT_COPIES, next.defaultCopies.coerceIn(1, 5))
            .putString(KEY_PRINT_METHOD, next.printMethod.name)
            .putString(KEY_PRINTER_IP, next.directPrinterIp.trim())
            .putInt(KEY_PRINTER_PORT, next.directPrinterPort.coerceIn(1, 65535))
            .putBoolean(KEY_MIRROR_LIVE, next.mirrorLiveView)
            .putBoolean(KEY_SHOW_GRID, next.showGridOverlay)
            .putBoolean(KEY_SAVE_GALLERY, next.saveToGallery)
            .putString(KEY_ACTIVE_TEMPLATE, next.activeTemplateId)
            .putString(KEY_EVENT_TITLE, next.eventTitle)
            .putString(KEY_EVENT_SUBTITLE, next.eventSubtitle)
            .putBoolean(KEY_PREVIEW_MODE, next.previewModeEnabled)
            .putBoolean(KEY_SOUND_BEEP, next.soundBeepEnabled)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "alphabooth_settings"
        const val KEY_PREFERRED_MODE = "preferred_mode"
        const val KEY_WIFI_HOST = "wifi_host"
        const val KEY_WIFI_PORT = "wifi_port"
        const val KEY_COUNTDOWN = "countdown_seconds"
        const val KEY_INTERVAL = "interval_seconds"
        const val KEY_AUTO_PRINT = "auto_print_enabled"
        const val KEY_AUTO_PRINT_DELAY = "auto_print_delay"
        const val KEY_DEFAULT_COPIES = "default_copies"
        const val KEY_PRINT_METHOD = "print_method"
        const val KEY_PRINTER_IP = "printer_ip"
        const val KEY_PRINTER_PORT = "printer_port"
        const val KEY_MIRROR_LIVE = "mirror_live"
        const val KEY_SHOW_GRID = "show_grid"
        const val KEY_SAVE_GALLERY = "save_gallery"
        const val KEY_ACTIVE_TEMPLATE = "active_template"
        const val KEY_EVENT_TITLE = "event_title"
        const val KEY_EVENT_SUBTITLE = "event_subtitle"
        const val KEY_PREVIEW_MODE = "preview_mode"
        const val KEY_SOUND_BEEP = "sound_beep"
    }
}
