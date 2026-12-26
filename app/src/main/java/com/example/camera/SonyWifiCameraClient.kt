package com.example.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import com.example.data.model.CameraExposureInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Real Sony Camera Remote API client over WiFi (HTTP JSON-RPC + Liveview binary stream).
 * Default Sony A7 endpoint: http://192.168.122.1:8080/sony/camera
 */
class SonyWifiCameraClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val requestId = AtomicInteger(1)

    private val rpcClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .build()

    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // continuous stream
        .build()

    private val _liveFrame = MutableStateFlow<Bitmap?>(null)
    val liveFrame: StateFlow<Bitmap?> = _liveFrame.asStateFlow()

    private val _exposure = MutableStateFlow(CameraExposureInfo(modelName = "Sony A7 (WiFi)"))
    val exposure: StateFlow<CameraExposureInfo> = _exposure.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private var streamJob: Job? = null
    private var endpointUrl: String = "http://192.168.122.1:8080/sony/camera"

    suspend fun connect(
        host: String,
        port: Int,
        scope: CoroutineScope,
        onLog: (String) -> Unit
    ): Result<CameraExposureInfo> = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().ifEmpty { "192.168.122.1" }
        val cleanPort = port.coerceIn(1, 65535)
        endpointUrl = "http://$cleanHost:$cleanPort/sony/camera"
        onLog("Menghubungi Sony A7 di $endpointUrl ...")

        runCatching {
            // Try switching camera into shooting/record mode (required by Sony A7 / A7 II)
            runCatching { callRpc("startRecMode", JSONArray()) }

            // Query available APIs to validate this is a real Sony Camera Remote API endpoint
            val apiResp = callRpc("getAvailableApiList", JSONArray())
            val availableApis = mutableSetOf<String>()
            val resultArr = apiResp.optJSONArray("result")
            if (resultArr != null && resultArr.length() > 0) {
                val inner = resultArr.optJSONArray(0)
                if (inner != null) {
                    for (i in 0 until inner.length()) {
                        availableApis.add(inner.optString(i))
                    }
                }
            }
            onLog("API tersedia: ${availableApis.size} perintah Sony Remote.")

            // Request full original JPEG resolution (instead of default 2M thumbnail)
            if (availableApis.isEmpty() || availableApis.contains("setPostviewImageSize")) {
                runCatching {
                    callRpc("setPostviewImageSize", JSONArray().put("Original"))
                    onLog("Ukuran foto WiFi diset ke Original (resolusi penuh).")
                }
            }

            // Try reading initial camera exposure info via getEvent
            val initialInfo = fetchExposureInfo() ?: CameraExposureInfo(modelName = "Sony A7 (WiFi)")
            _exposure.value = initialInfo

            // Start live view stream if supported
            if (availableApis.isEmpty() || availableApis.contains("startLiveview")) {
                val liveResp = callRpc("startLiveview", JSONArray())
                val liveUrl = liveResp.optJSONArray("result")?.optString(0).orEmpty()
                if (liveUrl.isNotBlank()) {
                    onLog("Live View aktif: $liveUrl")
                    startLiveviewStream(liveUrl, scope, onLog)
                } else {
                    onLog("URL Live View kosong dari kamera.")
                }
            } else {
                onLog("Kamera terhubung tanpa API startLiveview.")
            }

            initialInfo
        }.onFailure { err ->
            onLog("Gagal WiFi: ${err.message ?: "Tidak dapat menjangkau kamera"}")
        }
    }

    private fun startLiveviewStream(
        liveUrl: String,
        scope: CoroutineScope,
        onLog: (String) -> Unit
    ) {
        streamJob?.cancel()
        streamJob = scope.launch(Dispatchers.IO) {
            _isStreaming.value = true
            var frameCount = 0
            var fpsWindowStart = SystemClock.elapsedRealtime()

            try {
                val request = Request.Builder().url(liveUrl).get().build()
                streamClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        onLog("Live View HTTP ${response.code}")
                        return@launch
                    }
                    val body = response.body ?: return@launch
                    val dis = DataInputStream(BufferedInputStream(body.byteStream(), 32 * 1024))

                    // Peek first two bytes to distinguish Sony Liveview binary framing vs plain MJPEG
                    val first = dis.read()
                    val second = dis.read()
                    if (first < 0 || second < 0) return@launch

                    val isSonyFrame = first == 0xFF && (second == 0x01 || second == 0x02 || second == 0x11)
                    if (isSonyFrame) {
                        parseSonyLiveviewLoop(
                            initialFirst = first,
                            initialSecond = second,
                            dis = dis,
                            onFrame = { bmp ->
                                frameCount++
                                _liveFrame.value = bmp
                                val now = SystemClock.elapsedRealtime()
                                if (now - fpsWindowStart >= 1000L) {
                                    val fps = (frameCount * 1000L / (now - fpsWindowStart)).toInt()
                                    _exposure.value = _exposure.value.copy(
                                        liveFps = fps,
                                        resolutionLabel = "${bmp.width}×${bmp.height}"
                                    )
                                    frameCount = 0
                                    fpsWindowStart = now
                                }
                            }
                        )
                    } else {
                        parseMjpegLoop(
                            initialBytes = byteArrayOf(first.toByte(), second.toByte()),
                            input = dis,
                            onFrame = { bmp ->
                                frameCount++
                                _liveFrame.value = bmp
                                val now = SystemClock.elapsedRealtime()
                                if (now - fpsWindowStart >= 1000L) {
                                    val fps = (frameCount * 1000L / (now - fpsWindowStart)).toInt()
                                    _exposure.value = _exposure.value.copy(
                                        liveFps = fps,
                                        resolutionLabel = "${bmp.width}×${bmp.height}"
                                    )
                                    frameCount = 0
                                    fpsWindowStart = now
                                }
                            }
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: EOFException) {
                onLog("Aliran Live View dihentikan oleh kamera.")
            } catch (e: Exception) {
                onLog("Live View terputus: ${e.message}")
            } finally {
                _isStreaming.value = false
            }
        }
    }

    /**
     * Parses Sony Camera Remote API Liveview stream packets:
     * 8-byte common header (0xFF, payloadType, seq[2], timestamp[4])
     * 128-byte payload header (startCode 0x24356879, jpegSize[3], paddingSize[1], ...)
     */
    private suspend fun parseSonyLiveviewLoop(
        initialFirst: Int,
        initialSecond: Int,
        dis: DataInputStream,
        onFrame: (Bitmap) -> Unit
    ) {
        val ctx = currentCoroutineContext()
        var first = initialFirst
        var second = initialSecond
        val payloadHeader = ByteArray(128)
        val commonRest = ByteArray(6)

        while (ctx.isActive) {
            if (first != 0xFF) {
                first = dis.read()
                if (first < 0) break
                second = dis.read()
                if (second < 0) break
                continue
            }
            val payloadType = second
            dis.readFully(commonRest)
            dis.readFully(payloadHeader)

            val isValidStartCode =
                (payloadHeader[0].toInt() and 0xFF) == 0x24 &&
                    (payloadHeader[1].toInt() and 0xFF) == 0x35 &&
                    (payloadHeader[2].toInt() and 0xFF) == 0x68 &&
                    (payloadHeader[3].toInt() and 0xFF) == 0x79

            val jpegSize =
                ((payloadHeader[4].toInt() and 0xFF) shl 16) or
                    ((payloadHeader[5].toInt() and 0xFF) shl 8) or
                    (payloadHeader[6].toInt() and 0xFF)
            val paddingSize = payloadHeader[7].toInt() and 0xFF

            if (!isValidStartCode || jpegSize <= 0 || jpegSize > 8 * 1024 * 1024) {
                first = dis.read()
                if (first < 0) break
                second = dis.read()
                if (second < 0) break
                continue
            }

            val data = ByteArray(jpegSize)
            dis.readFully(data)
            if (paddingSize > 0) {
                var remaining = paddingSize.toLong()
                while (remaining > 0) {
                    val skipped = dis.skip(remaining)
                    if (skipped <= 0) break
                    remaining -= skipped
                }
            }

            if (payloadType == 0x01) {
                val bmp = BitmapFactory.decodeByteArray(data, 0, data.size)
                if (bmp != null) onFrame(bmp)
            }

            first = dis.read()
            if (first < 0) break
            second = dis.read()
            if (second < 0) break
        }
    }

    private suspend fun parseMjpegLoop(
        initialBytes: ByteArray,
        input: DataInputStream,
        onFrame: (Bitmap) -> Unit
    ) {
        val ctx = currentCoroutineContext()
        val buffer = ByteArrayOutputStream(64 * 1024)
        var prev = initialBytes[0].toInt() and 0xFF
        var curr = initialBytes[1].toInt() and 0xFF
        var inFrame = (prev == 0xFF && curr == 0xD8)
        if (inFrame) {
            buffer.write(prev)
            buffer.write(curr)
        }

        while (ctx.isActive) {
            prev = curr
            val next = input.read()
            if (next < 0) break
            curr = next

            if (!inFrame) {
                if (prev == 0xFF && curr == 0xD8) {
                    buffer.reset()
                    buffer.write(0xFF)
                    buffer.write(0xD8)
                    inFrame = true
                }
            } else {
                buffer.write(curr)
                if (prev == 0xFF && curr == 0xD9) {
                    val bytes = buffer.toByteArray()
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) onFrame(bmp)
                    inFrame = false
                } else if (buffer.size() > 6 * 1024 * 1024) {
                    buffer.reset()
                    inFrame = false
                }
            }
        }
    }

    suspend fun capturePhotoBytes(onLog: (String) -> Unit): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                onLog("Memicu rana Sony A7 (WiFi actTakePicture)...")
                val resp = callRpc("actTakePicture", JSONArray())
                val outer = resp.optJSONArray("result")
                    ?: throw IllegalStateException("Respons foto kosong dari Sony A7.")
                val urls = outer.optJSONArray(0)
                    ?: throw IllegalStateException("URL hasil foto tidak ditemukan.")
                val postviewUrl = urls.optString(0)
                if (postviewUrl.isBlank()) {
                    throw IllegalStateException("Sony A7 tidak mengembalikan URL gambar.")
                }

                onLog("Mengunduh foto dari kamera...")
                val req = Request.Builder().url(postviewUrl).get().build()
                rpcClient.newCall(req).execute().use { dlResp ->
                    if (!dlResp.isSuccessful) {
                        throw IllegalStateException("Gagal mengunduh foto (HTTP ${dlResp.code}).")
                    }
                    val bytes = dlResp.body?.bytes()
                        ?: throw IllegalStateException("Data gambar kosong.")
                    onLog("Foto berhasil diunduh (${bytes.size / 1024} KB).")
                    bytes
                }
            }
        }

    suspend fun fetchExposureInfo(): CameraExposureInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val params = JSONArray().put(false)
            val resp = callRpc("getEvent", params, "1.0")
            val result = resp.optJSONArray("result") ?: return@runCatching null

            var iso = _exposure.value.iso
            var shutter = _exposure.value.shutterSpeed
            var aperture = _exposure.value.aperture

            for (i in 0 until result.length()) {
                val obj = result.optJSONObject(i) ?: continue
                when (obj.optString("type")) {
                    "isoSpeedRate" -> iso = obj.optString("currentIsoSpeedRate", iso)
                    "shutterSpeed" -> shutter = obj.optString("currentShutterSpeed", shutter)
                    "fNumber" -> {
                        val f = obj.optString("currentFNumber")
                        if (f.isNotBlank()) aperture = "f/$f"
                    }
                }
            }
            val updated = _exposure.value.copy(
                iso = iso.ifBlank { "AUTO" },
                shutterSpeed = shutter.ifBlank { "—" },
                aperture = aperture.ifBlank { "—" }
            )
            _exposure.value = updated
            updated
        }.getOrNull()
    }

    suspend fun disconnect(onLog: (String) -> Unit) = withContext(Dispatchers.IO) {
        streamJob?.cancel()
        streamJob = null
        _isStreaming.value = false
        runCatching { callRpc("stopLiveview", JSONArray()) }
        _liveFrame.value = null
        onLog("Koneksi WiFi Sony A7 diputus.")
    }

    private fun callRpc(
        method: String,
        params: JSONArray,
        version: String = "1.0"
    ): JSONObject {
        val payload = JSONObject()
            .put("method", method)
            .put("params", params)
            .put("id", requestId.getAndIncrement())
            .put("version", version)

        val request = Request.Builder()
            .url(endpointUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        rpcClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} saat memanggil $method")
            }
            val json = JSONObject(raw)
            val err = json.optJSONArray("error")
            if (err != null && err.length() >= 2) {
                throw IllegalStateException("Sony API Error ${err.optInt(0)}: ${err.optString(1)}")
            }
            return json
        }
    }
}
