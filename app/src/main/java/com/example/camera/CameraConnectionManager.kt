package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.usb.UsbDevice
import com.example.R
import com.example.data.model.CameraConnectionState
import com.example.data.model.CameraExposureInfo
import com.example.data.model.ConnectionMode
import com.example.data.model.UsbCameraDeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CameraConnectionManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    val wifiClient = SonyWifiCameraClient()
    val usbController = SonyUsbPtpController(context)

    private val _connectionState =
        MutableStateFlow<CameraConnectionState>(CameraConnectionState.Disconnected)
    val connectionState: StateFlow<CameraConnectionState> = _connectionState.asStateFlow()

    private val _liveFrame = MutableStateFlow<Bitmap?>(null)
    val liveFrame: StateFlow<Bitmap?> = _liveFrame.asStateFlow()

    private val _diagnosticLogs = MutableStateFlow<List<String>>(emptyList())
    val diagnosticLogs: StateFlow<List<String>> = _diagnosticLogs.asStateFlow()

    val usbDevices: StateFlow<List<UsbCameraDeviceInfo>> = usbController.detectedDevices
    val physicalShutterEvents = usbController.physicalShutterEvents

    private var frameRelayJob: Job? = null
    private var exposureRelayJob: Job? = null
    private var previewCycleJob: Job? = null
    private var previewShotCounter = 0

    private val previewDrawables = listOf(
        R.drawable.img_preview_pose_1,
        R.drawable.img_preview_pose_2,
        R.drawable.img_preview_pose_3
    )

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale("id", "ID"))

    init {
        usbController.registerReceiver(
            onPermission = { device, granted ->
                if (granted) {
                    addLog("Izin USB diberikan untuk ${device.productName ?: "Kamera"}.")
                    scope.launch {
                        connectUsbInternal(device)
                    }
                } else {
                    addLog("Izin USB ditolak oleh pengguna.")
                    _connectionState.value = CameraConnectionState.Error(
                        ConnectionMode.USB_PTP,
                        "Izin akses USB ditolak. Tekan Hubungkan ulang dan izinkan akses."
                    )
                }
            },
            onDetached = { device ->
                addLog("Perangkat USB dicabut: ${device.productName ?: device.deviceName}")
                if ((_connectionState.value as? CameraConnectionState.Connected)?.mode == ConnectionMode.USB_PTP) {
                    scope.launch { disconnect() }
                }
            }
        )
    }

    fun cleanup() {
        usbController.unregisterReceiver()
        stopRelays()
    }

    fun addLog(message: String) {
        val stamp = timeFmt.format(Date())
        val updated = (listOf("[$stamp] $message") + _diagnosticLogs.value).take(40)
        _diagnosticLogs.value = updated
    }

    fun refreshUsbDevices(): List<UsbCameraDeviceInfo> {
        val list = usbController.scanDevices()
        addLog(
            if (list.isEmpty()) "Tidak ada perangkat USB OTG terdeteksi."
            else "Ditemukan ${list.size} perangkat USB."
        )
        return list
    }

    suspend fun connectWifi(host: String, port: Int) {
        stopRelays()
        wifiClient.disconnect {}
        usbController.disconnect {}

        _connectionState.value = CameraConnectionState.Connecting(
            ConnectionMode.WIFI_REMOTE,
            "Menghubungi Sony A7 ($host:$port)..."
        )
        val result = wifiClient.connect(host, port, scope) { addLog(it) }
        result.fold(
            onSuccess = { info ->
                _connectionState.value = CameraConnectionState.Connected(
                    mode = ConnectionMode.WIFI_REMOTE,
                    deviceLabel = info.modelName,
                    exposure = info,
                    isStreamingLiveView = wifiClient.isStreaming.value
                )
                startWifiRelays()
            },
            onFailure = { err ->
                _connectionState.value = CameraConnectionState.Error(
                    ConnectionMode.WIFI_REMOTE,
                    "Tidak dapat terhubung ke Sony A7 di $host:$port. Pastikan ponsel tersambung ke WiFi kamera (DIRECT-...) lalu coba lagi."
                )
                addLog("Detail: ${err.message}")
            }
        )
    }

    fun connectUsb(preferredDeviceName: String? = null) {
        val device = usbController.findBestCameraDevice(preferredDeviceName)
        if (device == null) {
            addLog("Kamera Sony A7 belum terdeteksi di port USB OTG.")
            _connectionState.value = CameraConnectionState.Error(
                ConnectionMode.USB_PTP,
                "Tidak ada kamera USB OTG terdeteksi. Pastikan kabel data USB-C tersambung dan mode USB kamera diset ke 'PC Remote'."
            )
            return
        }
        if (!usbController.hasPermission(device)) {
            _connectionState.value = CameraConnectionState.Connecting(
                ConnectionMode.USB_PTP,
                "Meminta izin USB untuk ${device.productName ?: "Kamera"}..."
            )
            addLog("Meminta izin akses USB...")
            usbController.requestPermission(device)
        } else {
            scope.launch { connectUsbInternal(device) }
        }
    }

    private suspend fun connectUsbInternal(device: UsbDevice) {
        stopRelays()
        wifiClient.disconnect {}

        _connectionState.value = CameraConnectionState.Connecting(
            ConnectionMode.USB_PTP,
            "Membuka sesi PTP ${device.productName ?: "Sony A7"}..."
        )
        val result = usbController.openAndConnect(device, scope) { addLog(it) }
        result.fold(
            onSuccess = { info ->
                _connectionState.value = CameraConnectionState.Connected(
                    mode = ConnectionMode.USB_PTP,
                    deviceLabel = info.modelName,
                    exposure = info,
                    isStreamingLiveView = usbController.isStreaming.value
                )
                startUsbRelays()
            },
            onFailure = { err ->
                _connectionState.value = CameraConnectionState.Error(
                    ConnectionMode.USB_PTP,
                    err.message ?: "Gagal membuka koneksi USB PTP ke Sony A7."
                )
            }
        )
    }

    fun activatePreviewStudioMode() {
        stopRelays()
        scope.launch {
            wifiClient.disconnect {}
            usbController.disconnect {}
        }
        addLog("Mode Pratinjau Studio diaktifkan untuk uji alur foto & cetak.")
        val previewInfo = CameraExposureInfo(
            iso = "400",
            shutterSpeed = "1/125",
            aperture = "f/2.8",
            modelName = "Studio Pratinjau",
            liveFps = 24,
            resolutionLabel = "1200×900"
        )
        _connectionState.value = CameraConnectionState.Connected(
            mode = ConnectionMode.PREVIEW_STUDIO,
            deviceLabel = "Mode Pratinjau Studio",
            exposure = previewInfo,
            isStreamingLiveView = true
        )
        previewCycleJob = scope.launch(Dispatchers.IO) {
            var idx = 0
            while (true) {
                val resId = previewDrawables[idx % previewDrawables.size]
                val bmp = BitmapFactory.decodeResource(context.resources, resId)
                if (bmp != null) {
                    _liveFrame.value = bmp
                }
                idx++
                delay(3200L)
            }
        }
    }

    fun retryLiveView() {
        val cur = _connectionState.value
        if (cur is CameraConnectionState.Connected && cur.mode == ConnectionMode.USB_PTP) {
            addLog("Mencoba memulai ulang Live View USB...")
            usbController.restartLiveView(scope) { addLog(it) }
        }
    }

    suspend fun disconnect() {
        stopRelays()
        wifiClient.disconnect { addLog(it) }
        usbController.disconnect { addLog(it) }
        _liveFrame.value = null
        _connectionState.value = CameraConnectionState.Disconnected
    }

    suspend fun capturePhotoBytes(): Result<ByteArray> {
        return when (val st = _connectionState.value) {
            is CameraConnectionState.Connected -> when (st.mode) {
                ConnectionMode.WIFI_REMOTE -> wifiClient.capturePhotoBytes { addLog(it) }
                ConnectionMode.USB_PTP -> usbController.capturePhotoBytes { addLog(it) }
                ConnectionMode.PREVIEW_STUDIO -> withContext(Dispatchers.IO) {
                    runCatching {
                        val resId = previewDrawables[previewShotCounter % previewDrawables.size]
                        previewShotCounter++
                        val bmp = BitmapFactory.decodeResource(context.resources, resId)
                            ?: throw IllegalStateException("Gagal memuat gambar pratinjau studio.")
                        val out = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        addLog("Jepretan pratinjau #${previewShotCounter} diambil.")
                        out.toByteArray()
                    }
                }
            }
            else -> Result.failure(
                IllegalStateException("Kamera belum terhubung. Hubungkan Sony A7 via USB/WiFi atau aktifkan Mode Pratinjau.")
            )
        }
    }

    suspend fun downloadPendingPhysicalPhoto(): Result<ByteArray> =
        usbController.downloadPendingPhysicalPhoto { addLog(it) }

    private fun startWifiRelays() {
        frameRelayJob = scope.launch {
            wifiClient.liveFrame.collect { bmp ->
                if (bmp != null) _liveFrame.value = bmp
            }
        }
        exposureRelayJob = scope.launch {
            wifiClient.exposure.collect { exp ->
                val cur = _connectionState.value
                if (cur is CameraConnectionState.Connected && cur.mode == ConnectionMode.WIFI_REMOTE) {
                    _connectionState.value = cur.copy(
                        exposure = exp,
                        isStreamingLiveView = wifiClient.isStreaming.value
                    )
                }
            }
        }
    }

    private fun startUsbRelays() {
        frameRelayJob = scope.launch {
            usbController.liveFrame.collect { bmp ->
                if (bmp != null) _liveFrame.value = bmp
            }
        }
        exposureRelayJob = scope.launch {
            usbController.exposure.collect { exp ->
                val cur = _connectionState.value
                if (cur is CameraConnectionState.Connected && cur.mode == ConnectionMode.USB_PTP) {
                    _connectionState.value = cur.copy(
                        exposure = exp,
                        isStreamingLiveView = usbController.isStreaming.value
                    )
                }
            }
        }
    }

    private fun stopRelays() {
        frameRelayJob?.cancel()
        exposureRelayJob?.cancel()
        previewCycleJob?.cancel()
        frameRelayJob = null
        exposureRelayJob = null
        previewCycleJob = null
    }
}
