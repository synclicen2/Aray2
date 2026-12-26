package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class AppDestination(val route: String) {
    BOOTH("booth"),
    TEMPLATES("templates"),
    GALLERY("gallery"),
    SETTINGS("settings")
}

enum class ConnectionMode(val label: String) {
    USB_PTP("USB PTP"),
    WIFI_REMOTE("WiFi"),
    PREVIEW_STUDIO("Pratinjau")
}

enum class PrintMethod(val label: String) {
    ANDROID_PRINT("Layanan Cetak Android"),
    DIRECT_TCP("Printer Jaringan Langsung (RAW)")
}

enum class PrintStatus(val label: String) {
    IDLE("Siap"),
    QUEUED("Menunggu"),
    PRINTING("Mencetak"),
    PRINTED("Tercetak"),
    FAILED("Gagal"),
    CANCELLED("Dibatalkan")
}

enum class TemplateLayoutType(
    val displayName: String,
    val shotCount: Int,
    val paperLabel: String,
    val widthPx: Int,
    val heightPx: Int,
    val isStrip: Boolean
) {
    STRIP_3(
        displayName = "Strip Klasik 2×6",
        shotCount = 3,
        paperLabel = "2×6 inci",
        widthPx = 600,
        heightPx = 1800,
        isStrip = true
    ),
    GRID_4R(
        displayName = "Grid 4R 2×2",
        shotCount = 4,
        paperLabel = "4R (4×6\")",
        widthPx = 1200,
        heightPx = 1800,
        isStrip = false
    ),
    DUO_4R(
        displayName = "Duo Editorial 4R",
        shotCount = 2,
        paperLabel = "4R (4×6\")",
        widthPx = 1200,
        heightPx = 1800,
        isStrip = false
    ),
    SINGLE_4R(
        displayName = "Potret Tunggal 4R",
        shotCount = 1,
        paperLabel = "4R (4×6\")",
        widthPx = 1200,
        heightPx = 1800,
        isStrip = false
    )
}

enum class FrameThemePalette(
    val displayName: String,
    val backgroundHex: Long,
    val primaryTextHex: Long,
    val secondaryTextHex: Long,
    val accentHex: Long,
    val borderHex: Long
) {
    OBSIDIAN(
        displayName = "Obsidian Noir",
        backgroundHex = 0xFF111318,
        primaryTextHex = 0xFFF5F3EE,
        secondaryTextHex = 0xFF9CA5B7,
        accentHex = 0xFFF06423,
        borderHex = 0xFF2B3242
    ),
    IVORY(
        displayName = "Ivory Paper",
        backgroundHex = 0xFFF7F4EC,
        primaryTextHex = 0xFF141820,
        secondaryTextHex = 0xFF5D6575,
        accentHex = 0xFFD95820,
        borderHex = 0xFFDCD5C7
    ),
    AMBER(
        displayName = "Warm Amber",
        backgroundHex = 0xFFD95820,
        primaryTextHex = 0xFFFFFBF5,
        secondaryTextHex = 0xFFFFDEC9,
        accentHex = 0xFF141820,
        borderHex = 0xFFEA7640
    ),
    SAGE(
        displayName = "Sage Studio",
        backgroundHex = 0xFF23362E,
        primaryTextHex = 0xFFF3F5EE,
        secondaryTextHex = 0xFFAABEB4,
        accentHex = 0xFFE5B567,
        borderHex = 0xFF395247
    ),
    BLUSH(
        displayName = "Blush Velvet",
        backgroundHex = 0xFFEED8D2,
        primaryTextHex = 0xFF2D1E1D,
        secondaryTextHex = 0xFF6B504C,
        accentHex = 0xFFB84C3F,
        borderHex = 0xFFD8BCB4
    );

    val bgColor: Color get() = Color(backgroundHex)
    val primaryColor: Color get() = Color(primaryTextHex)
    val secondaryColor: Color get() = Color(secondaryTextHex)
    val accentColor: Color get() = Color(accentHex)
    val borderColor: Color get() = Color(borderHex)
}

data class CameraExposureInfo(
    val iso: String = "AUTO",
    val shutterSpeed: String = "—",
    val aperture: String = "—",
    val modelName: String = "Sony A7",
    val batteryPercent: Int? = null,
    val liveFps: Int = 0,
    val resolutionLabel: String = "—",
    val liveViewHint: String = ""
)

data class UsbCameraDeviceInfo(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturerName: String,
    val productName: String,
    val isSony: Boolean,
    val isPtpImaging: Boolean,
    val hasPermission: Boolean,
    val interfaceClass: Int = 0,
    val interfaceClassLabel: String = "Tidak diketahui",
    val endpointSummary: String = ""
)

sealed interface CameraConnectionState {
    data object Disconnected : CameraConnectionState
    data class Connecting(val mode: ConnectionMode, val message: String) : CameraConnectionState
    data class Connected(
        val mode: ConnectionMode,
        val deviceLabel: String,
        val exposure: CameraExposureInfo = CameraExposureInfo(),
        val isStreamingLiveView: Boolean = false
    ) : CameraConnectionState
    data class Error(val mode: ConnectionMode, val message: String) : CameraConnectionState
}

data class BoothSettings(
    val preferredMode: ConnectionMode = ConnectionMode.WIFI_REMOTE,
    val sonyWifiHost: String = "192.168.122.1",
    val sonyWifiPort: Int = 8080,
    val countdownSeconds: Int = 3,
    val intervalSeconds: Int = 2,
    val autoPrintEnabled: Boolean = true,
    val autoPrintDelaySeconds: Int = 5,
    val defaultCopies: Int = 1,
    val printMethod: PrintMethod = PrintMethod.ANDROID_PRINT,
    val directPrinterIp: String = "192.168.1.50",
    val directPrinterPort: Int = 9100,
    val mirrorLiveView: Boolean = true,
    val showGridOverlay: Boolean = false,
    val saveToGallery: Boolean = true,
    val activeTemplateId: String = "tpl_strip_classic",
    val eventTitle: String = "MALAM PUNCAK 2026",
    val eventSubtitle: String = "Studio Alpha • Jakarta",
    val previewModeEnabled: Boolean = false,
    val soundBeepEnabled: Boolean = true
)

sealed interface CaptureFlowState {
    data object Idle : CaptureFlowState
    data class CountingDown(
        val shotIndex: Int,
        val totalShots: Int,
        val secondsLeft: Int
    ) : CaptureFlowState
    data class Capturing(
        val shotIndex: Int,
        val totalShots: Int
    ) : CaptureFlowState
    data class BetweenShots(
        val completedCount: Int,
        val totalShots: Int
    ) : CaptureFlowState
    data object Composing : CaptureFlowState
    data class Review(
        val sessionId: Long,
        val composedPath: String,
        val rawPaths: List<String>,
        val autoPrintSecondsLeft: Int?,
        val printStatus: PrintStatus,
        val printErrorMessage: String? = null
    ) : CaptureFlowState
}
