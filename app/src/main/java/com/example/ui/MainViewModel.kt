package com.example.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AlphaBoothApp
import com.example.camera.CameraConnectionManager
import com.example.data.local.AlphaBoothDatabase
import com.example.data.local.SessionEntity
import com.example.data.local.TemplateEntity
import com.example.data.model.AppDestination
import com.example.data.model.BoothSettings
import com.example.data.model.CameraConnectionState
import com.example.data.model.CaptureFlowState
import com.example.data.model.ConnectionMode
import com.example.data.model.PrintMethod
import com.example.data.model.PrintStatus
import com.example.data.model.TemplateLayoutType
import com.example.data.model.UsbCameraDeviceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PrintRequestEvent(
    val sessionId: Long,
    val imageFile: File,
    val jobName: String,
    val layoutType: TemplateLayoutType,
    val copies: Int
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AlphaBoothApp
    private val boothRepo = app.boothRepository
    private val settingsRepo = app.settingsRepository
    private val compositor = app.compositor
    private val printManager = app.printManager

    val cameraManager = CameraConnectionManager(application, viewModelScope)

    val settings: StateFlow<BoothSettings> = settingsRepo.settings
    val connectionState: StateFlow<CameraConnectionState> = cameraManager.connectionState
    val liveFrame: StateFlow<Bitmap?> = cameraManager.liveFrame
    val usbDevices: StateFlow<List<UsbCameraDeviceInfo>> = cameraManager.usbDevices
    val diagnosticLogs: StateFlow<List<String>> = cameraManager.diagnosticLogs

    val templates: StateFlow<List<TemplateEntity>> = boothRepo.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AlphaBoothDatabase.defaultTemplates)

    val sessions: StateFlow<List<SessionEntity>> = boothRepo.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTemplate: StateFlow<TemplateEntity> = combine(templates, settings) { list, cfg ->
        list.firstOrNull { it.id == cfg.activeTemplateId }
            ?: list.firstOrNull()
            ?: AlphaBoothDatabase.defaultTemplates.first()
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AlphaBoothDatabase.defaultTemplates.first()
    )

    private val _currentDestination = MutableStateFlow(AppDestination.BOOTH)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _captureFlow = MutableStateFlow<CaptureFlowState>(CaptureFlowState.Idle)
    val captureFlow: StateFlow<CaptureFlowState> = _captureFlow.asStateFlow()

    private val _sessionRawPaths = MutableStateFlow<List<String>>(emptyList())
    val sessionRawPaths: StateFlow<List<String>> = _sessionRawPaths.asStateFlow()

    private val _flashAlpha = MutableStateFlow(0f)
    val flashAlpha: StateFlow<Float> = _flashAlpha.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _printEvents = MutableSharedFlow<PrintRequestEvent>(extraBufferCapacity = 4)
    val printEvents: SharedFlow<PrintRequestEvent> = _printEvents.asSharedFlow()

    private var sessionJob: Job? = null
    private var autoPrintJob: Job? = null
    private var toneGenerator: ToneGenerator? = null

    init {
        viewModelScope.launch {
            boothRepo.ensureDefaultTemplates()
        }
        viewModelScope.launch {
            cameraManager.physicalShutterEvents.collect {
                handlePhysicalShutterCapture()
            }
        }
        toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 75)
        }.getOrNull()
    }

    private fun handlePhysicalShutterCapture() {
        if (_captureFlow.value !is CaptureFlowState.Idle) return
        val conn = connectionState.value
        if (conn !is CameraConnectionState.Connected || conn.mode != ConnectionMode.USB_PTP) return

        val cfg = settings.value
        val template = activeTemplate.value
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        sessionJob?.cancel()
        autoPrintJob?.cancel()
        sessionJob = viewModelScope.launch {
            try {
                _captureFlow.value = CaptureFlowState.Capturing(1, 1)
                triggerFlashEffect()
                val bytes = cameraManager.downloadPendingPhysicalPhoto().getOrElse { err ->
                    emitMessage("Gagal ambil foto dari tombol shutter fisik: ${err.message}")
                    _captureFlow.value = CaptureFlowState.Idle
                    return@launch
                }
                val rawFile = compositor.saveRawPhoto(bytes, stamp, 1)
                _sessionRawPaths.value = listOf(rawFile.absolutePath)

                if (cfg.saveToGallery) {
                    compositor.exportToMediaStore(rawFile, "AlphaBooth_ORIGINAL_$stamp")
                }

                _captureFlow.value = CaptureFlowState.Composing
                val composedFile = compositor.composeAndSave(
                    rawPaths = listOf(rawFile.absolutePath),
                    template = template,
                    mirrorPhotos = false,
                    sessionStamp = stamp
                )
                val exported = if (cfg.saveToGallery) {
                    compositor.exportToMediaStore(composedFile, "AlphaBooth_$stamp")
                } else false

                val sessionId = boothRepo.saveSession(
                    SessionEntity(
                        eventTitle = template.footerTitle,
                        templateId = template.id,
                        templateName = template.name,
                        layoutType = template.layoutType,
                        composedPath = composedFile.absolutePath,
                        rawPathsJoined = rawFile.absolutePath,
                        connectionSource = "USB PTP (Shutter Fisik)",
                        printStatus = if (cfg.autoPrintEnabled) PrintStatus.QUEUED.name else PrintStatus.IDLE.name,
                        copiesPrinted = 0,
                        exportedToGallery = exported
                    )
                )
                _captureFlow.value = CaptureFlowState.Review(
                    sessionId = sessionId,
                    composedPath = composedFile.absolutePath,
                    rawPaths = listOf(rawFile.absolutePath),
                    autoPrintSecondsLeft = if (cfg.autoPrintEnabled) cfg.autoPrintDelaySeconds else null,
                    printStatus = if (cfg.autoPrintEnabled) PrintStatus.QUEUED else PrintStatus.IDLE
                )
                if (cfg.autoPrintEnabled) {
                    val layout = runCatching { TemplateLayoutType.valueOf(template.layoutType) }
                        .getOrDefault(TemplateLayoutType.STRIP_3)
                    startAutoPrintCountdown(sessionId, composedFile, layout, cfg.defaultCopies, cfg.autoPrintDelaySeconds)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emitMessage("Gagal memproses foto shutter fisik: ${e.message}")
                _captureFlow.value = CaptureFlowState.Idle
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
    }

    fun updateSettings(transform: (BoothSettings) -> BoothSettings) {
        settingsRepo.update(transform)
    }

    fun selectTemplate(template: TemplateEntity) {
        settingsRepo.update {
            it.copy(
                activeTemplateId = template.id,
                eventTitle = template.footerTitle,
                eventSubtitle = template.footerSubtitle
            )
        }
        emitMessage("Template aktif: ${template.name}")
    }

    fun saveTemplateCustomization(updated: TemplateEntity) {
        viewModelScope.launch {
            boothRepo.saveTemplate(updated)
            if (updated.id == settings.value.activeTemplateId) {
                settingsRepo.update {
                    it.copy(
                        eventTitle = updated.footerTitle,
                        eventSubtitle = updated.footerSubtitle
                    )
                }
            }
            emitMessage("Template '${updated.name}' disimpan.")
        }
    }

    fun refreshUsb() {
        cameraManager.refreshUsbDevices()
    }

    fun connectUsb(preferredDeviceName: String? = null) {
        settingsRepo.update { it.copy(preferredMode = ConnectionMode.USB_PTP, previewModeEnabled = false) }
        cameraManager.connectUsb(preferredDeviceName)
    }

    fun connectWifi(host: String = settings.value.sonyWifiHost, port: Int = settings.value.sonyWifiPort) {
        val cleanHost = host.trim().ifEmpty { "192.168.122.1" }
        val cleanPort = port.coerceIn(1, 65535)
        settingsRepo.update {
            it.copy(
                preferredMode = ConnectionMode.WIFI_REMOTE,
                sonyWifiHost = cleanHost,
                sonyWifiPort = cleanPort,
                previewModeEnabled = false
            )
        }
        viewModelScope.launch {
            cameraManager.connectWifi(cleanHost, cleanPort)
        }
    }

    fun enablePreviewStudioMode() {
        settingsRepo.update { it.copy(preferredMode = ConnectionMode.PREVIEW_STUDIO, previewModeEnabled = true) }
        cameraManager.activatePreviewStudioMode()
        emitMessage("Mode Pratinjau Studio aktif — siap uji alur foto & cetak.")
    }

    fun retryLiveView() {
        cameraManager.retryLiveView()
    }

    fun disconnectCamera() {
        cancelCaptureSession()
        settingsRepo.update { it.copy(previewModeEnabled = false) }
        viewModelScope.launch {
            cameraManager.disconnect()
            emitMessage("Koneksi kamera diputus.")
        }
    }

    fun startBoothSession() {
        if (_captureFlow.value !is CaptureFlowState.Idle) return

        val conn = connectionState.value
        if (conn !is CameraConnectionState.Connected) {
            emitMessage("Hubungkan Sony A7 (USB/WiFi) atau aktifkan Mode Pratinjau terlebih dahulu.")
            return
        }

        val cfg = settings.value
        val template = activeTemplate.value
        val layout = runCatching { TemplateLayoutType.valueOf(template.layoutType) }
            .getOrDefault(TemplateLayoutType.STRIP_3)
        val totalShots = layout.shotCount
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        sessionJob?.cancel()
        autoPrintJob?.cancel()
        _sessionRawPaths.value = emptyList()

        sessionJob = viewModelScope.launch {
            try {
                val capturedPaths = mutableListOf<String>()

                for (shot in 1..totalShots) {
                    // Countdown before shot
                    for (sec in cfg.countdownSeconds downTo 1) {
                        _captureFlow.value = CaptureFlowState.CountingDown(shot, totalShots, sec)
                        playBeep(durationMs = 110, tone = ToneGenerator.TONE_PROP_BEEP)
                        delay(1000L)
                    }

                    // Shutter capture + flash
                    _captureFlow.value = CaptureFlowState.Capturing(shot, totalShots)
                    playBeep(durationMs = 180, tone = ToneGenerator.TONE_PROP_BEEP2)
                    triggerFlashEffect()

                    val bytesResult = cameraManager.capturePhotoBytes()
                    val bytes = bytesResult.getOrElse { err ->
                        emitMessage("Gagal mengambil foto #$shot: ${err.message}")
                        _captureFlow.value = CaptureFlowState.Idle
                        _sessionRawPaths.value = emptyList()
                        return@launch
                    }

                    val rawFile = compositor.saveRawPhoto(bytes, stamp, shot)
                    capturedPaths.add(rawFile.absolutePath)
                    _sessionRawPaths.value = capturedPaths.toList()

                    if (shot < totalShots) {
                        _captureFlow.value = CaptureFlowState.BetweenShots(shot, totalShots)
                        delay(cfg.intervalSeconds * 1000L)
                    }
                }

                // Compose print layout
                _captureFlow.value = CaptureFlowState.Composing
                val composedFile = compositor.composeAndSave(
                    rawPaths = capturedPaths,
                    template = template,
                    mirrorPhotos = cfg.mirrorLiveView && conn.mode == ConnectionMode.PREVIEW_STUDIO,
                    sessionStamp = stamp
                )

                var exported = false
                if (cfg.saveToGallery) {
                    // Save untouched original full-resolution Sony A7 JPEGs too
                    capturedPaths.forEachIndexed { idx, rawPath ->
                        compositor.exportToMediaStore(
                            File(rawPath),
                            "AlphaBooth_ORIGINAL_${stamp}_${idx + 1}"
                        )
                    }
                    exported = compositor.exportToMediaStore(composedFile, "AlphaBooth_$stamp")
                }

                val sessionId = boothRepo.saveSession(
                    SessionEntity(
                        eventTitle = template.footerTitle,
                        templateId = template.id,
                        templateName = template.name,
                        layoutType = template.layoutType,
                        composedPath = composedFile.absolutePath,
                        rawPathsJoined = capturedPaths.joinToString("|"),
                        connectionSource = conn.mode.label,
                        printStatus = if (cfg.autoPrintEnabled) PrintStatus.QUEUED.name else PrintStatus.IDLE.name,
                        copiesPrinted = 0,
                        exportedToGallery = exported
                    )
                )

                val initialReview = CaptureFlowState.Review(
                    sessionId = sessionId,
                    composedPath = composedFile.absolutePath,
                    rawPaths = capturedPaths,
                    autoPrintSecondsLeft = if (cfg.autoPrintEnabled) cfg.autoPrintDelaySeconds else null,
                    printStatus = if (cfg.autoPrintEnabled) PrintStatus.QUEUED else PrintStatus.IDLE
                )
                _captureFlow.value = initialReview

                if (cfg.autoPrintEnabled) {
                    startAutoPrintCountdown(sessionId, composedFile, layout, cfg.defaultCopies, cfg.autoPrintDelaySeconds)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emitMessage("Kesalahan sesi: ${e.message}")
                _captureFlow.value = CaptureFlowState.Idle
            }
        }
    }

    private fun startAutoPrintCountdown(
        sessionId: Long,
        file: File,
        layout: TemplateLayoutType,
        copies: Int,
        delaySeconds: Int
    ) {
        autoPrintJob?.cancel()
        autoPrintJob = viewModelScope.launch {
            for (sec in delaySeconds downTo 1) {
                val cur = _captureFlow.value
                if (cur is CaptureFlowState.Review && cur.sessionId == sessionId) {
                    _captureFlow.value = cur.copy(autoPrintSecondsLeft = sec)
                }
                delay(1000L)
            }
            executePrintForSession(sessionId, file, layout, copies)
        }
    }

    fun cancelAutoPrint() {
        autoPrintJob?.cancel()
        autoPrintJob = null
        val cur = _captureFlow.value
        if (cur is CaptureFlowState.Review) {
            _captureFlow.value = cur.copy(
                autoPrintSecondsLeft = null,
                printStatus = PrintStatus.CANCELLED
            )
            viewModelScope.launch {
                boothRepo.updatePrintStatus(cur.sessionId, PrintStatus.CANCELLED, 0)
            }
        }
    }

    fun printReviewNow(copies: Int = settings.value.defaultCopies) {
        autoPrintJob?.cancel()
        val cur = _captureFlow.value as? CaptureFlowState.Review ?: return
        val layout = runCatching { TemplateLayoutType.valueOf(activeTemplate.value.layoutType) }
            .getOrDefault(TemplateLayoutType.STRIP_3)
        viewModelScope.launch {
            executePrintForSession(cur.sessionId, File(cur.composedPath), layout, copies)
        }
    }

    fun reprintSession(session: SessionEntity, copies: Int) {
        val layout = runCatching { TemplateLayoutType.valueOf(session.layoutType) }
            .getOrDefault(TemplateLayoutType.STRIP_3)
        viewModelScope.launch {
            executePrintForSession(session.id, File(session.composedPath), layout, copies)
        }
    }

    private suspend fun executePrintForSession(
        sessionId: Long,
        file: File,
        layout: TemplateLayoutType,
        copies: Int
    ) {
        val cfg = settings.value
        val safeCopies = copies.coerceIn(1, 5)
        updateReviewPrintState(sessionId, PrintStatus.PRINTING, null)
        boothRepo.updatePrintStatus(sessionId, PrintStatus.PRINTING, safeCopies)

        if (cfg.printMethod == PrintMethod.DIRECT_TCP) {
            val res = printManager.printViaDirectTcp(
                host = cfg.directPrinterIp,
                port = cfg.directPrinterPort,
                imageFile = file,
                copies = safeCopies
            )
            res.fold(
                onSuccess = {
                    boothRepo.updatePrintStatus(sessionId, PrintStatus.PRINTED, safeCopies)
                    updateReviewPrintState(sessionId, PrintStatus.PRINTED, null)
                    emitMessage("Berhasil dikirim ke printer jaringan (${safeCopies} lembar).")
                },
                onFailure = { err ->
                    boothRepo.updatePrintStatus(sessionId, PrintStatus.FAILED, 0)
                    updateReviewPrintState(sessionId, PrintStatus.FAILED, err.message)
                    emitMessage("Gagal cetak jaringan: ${err.message}")
                }
            )
        } else {
            // Dispatch Android native PrintManager event to Activity
            _printEvents.tryEmit(
                PrintRequestEvent(
                    sessionId = sessionId,
                    imageFile = file,
                    jobName = "AlphaBooth_$sessionId",
                    layoutType = layout,
                    copies = safeCopies
                )
            )
        }
    }

    fun dispatchAndroidPrint(activity: Activity, event: PrintRequestEvent) {
        val res = printManager.printWithAndroidService(
            activity = activity,
            imageFile = event.imageFile,
            jobName = event.jobName,
            layoutType = event.layoutType,
            copies = event.copies
        )
        viewModelScope.launch {
            res.fold(
                onSuccess = {
                    boothRepo.updatePrintStatus(event.sessionId, PrintStatus.PRINTED, event.copies)
                    updateReviewPrintState(event.sessionId, PrintStatus.PRINTED, null)
                    emitMessage("Dialog cetak Android dibuka (${event.copies} lembar).")
                },
                onFailure = { err ->
                    boothRepo.updatePrintStatus(event.sessionId, PrintStatus.FAILED, 0)
                    updateReviewPrintState(event.sessionId, PrintStatus.FAILED, err.message)
                    emitMessage("Gagal mencetak: ${err.message}")
                }
            )
        }
    }

    private fun updateReviewPrintState(sessionId: Long, status: PrintStatus, error: String?) {
        val cur = _captureFlow.value
        if (cur is CaptureFlowState.Review && cur.sessionId == sessionId) {
            _captureFlow.value = cur.copy(
                autoPrintSecondsLeft = null,
                printStatus = status,
                printErrorMessage = error
            )
        }
    }

    fun finishReviewToIdle() {
        autoPrintJob?.cancel()
        _captureFlow.value = CaptureFlowState.Idle
        _sessionRawPaths.value = emptyList()
    }

    fun cancelCaptureSession() {
        sessionJob?.cancel()
        autoPrintJob?.cancel()
        _captureFlow.value = CaptureFlowState.Idle
        _sessionRawPaths.value = emptyList()
    }

    fun shareFile(path: String, title: String) {
        compositor.shareComposedImage(File(path), title)
    }

    fun saveSessionToGallery(session: SessionEntity) {
        viewModelScope.launch {
            val ok = compositor.exportToMediaStore(
                File(session.composedPath),
                "AlphaBooth_${session.id}"
            )
            if (ok) {
                boothRepo.markExportedToGallery(session.id, true)
                emitMessage("Disimpan ke Galeri (Pictures/AlphaBooth).")
            } else {
                emitMessage("Gagal menyimpan foto ke Galeri.")
            }
        }
    }

    fun savePathToGallery(path: String, name: String) {
        viewModelScope.launch {
            val ok = compositor.exportToMediaStore(File(path), name)
            emitMessage(if (ok) "Disimpan ke Galeri perangkat." else "Gagal menyimpan ke Galeri.")
        }
    }

    fun deleteSession(session: SessionEntity) {
        viewModelScope.launch {
            boothRepo.deleteSession(session)
            emitMessage("Sesi dihapus.")
        }
    }

    private fun triggerFlashEffect() {
        viewModelScope.launch(Dispatchers.Main) {
            _flashAlpha.value = 0.92f
            delay(110L)
            _flashAlpha.value = 0f
        }
    }

    private fun playBeep(durationMs: Int, tone: Int) {
        if (!settings.value.soundBeepEnabled) return
        runCatching { toneGenerator?.startTone(tone, durationMs) }
    }

    private fun emitMessage(text: String) {
        _snackbarEvents.tryEmit(text)
    }

    override fun onCleared() {
        super.onCleared()
        cameraManager.cleanup()
        runCatching { toneGenerator?.release() }
    }
}
