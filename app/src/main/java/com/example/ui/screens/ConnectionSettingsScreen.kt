package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BoothSettings
import com.example.data.model.CameraConnectionState
import com.example.data.model.ConnectionMode
import com.example.data.model.PrintMethod
import com.example.data.model.UsbCameraDeviceInfo
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AlphaAmber
import com.example.ui.theme.AlphaAmberBright
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PreviewGold
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TallyRed

@Composable
fun ConnectionSettingsScreen(
    connectionState: CameraConnectionState,
    settings: BoothSettings,
    usbDevices: List<UsbCameraDeviceInfo>,
    diagnosticLogs: List<String>,
    onRefreshUsb: () -> Unit,
    onConnectUsb: (String?) -> Unit,
    onConnectWifi: (String, Int) -> Unit,
    onEnablePreviewMode: () -> Unit,
    onDisconnect: () -> Unit,
    onUpdateSettings: ((BoothSettings) -> BoothSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var wifiHostInput by remember(settings.sonyWifiHost) { mutableStateOf(settings.sonyWifiHost) }
    var wifiPortInput by remember(settings.sonyWifiPort) { mutableStateOf(settings.sonyWifiPort.toString()) }
    var printerIpInput by remember(settings.directPrinterIp) { mutableStateOf(settings.directPrinterIp) }
    var printerPortInput by remember(settings.directPrinterPort) { mutableStateOf(settings.directPrinterPort.toString()) }
    var showGuide by remember { mutableStateOf(connectionState is CameraConnectionState.Error) }
    var showLogs by remember(connectionState is CameraConnectionState.Error) {
        mutableStateOf(connectionState is CameraConnectionState.Error)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioSectionHeader(
                title = "Koneksi & Printer",
                subtitle = "Atur Sony A7 (USB/WiFi) dan cetak otomatis.",
                modifier = Modifier.weight(1f)
            )
            ConnectionStatusPill(state = connectionState)
        }

        // Disconnect quick bar when connected
        if (connectionState is CameraConnectionState.Connected) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (connectionState.mode == ConnectionMode.PREVIEW_STUDIO)
                    PreviewGold.copy(alpha = 0.14f) else LiveEmerald.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (connectionState.mode == ConnectionMode.PREVIEW_STUDIO)
                        PreviewGold.copy(alpha = 0.45f) else LiveEmerald.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = connectionState.deviceLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mode: ${connectionState.mode.label} • ${connectionState.exposure.resolutionLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onDisconnect,
                        border = BorderStroke(1.dp, TallyRed.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("settings_disconnect_button")
                    ) {
                        Icon(Icons.Filled.LinkOff, contentDescription = null, tint = TallyRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Putuskan", color = TallyRed)
                    }
                }
            }
        }

        // USB PTP Card
        SettingsCard(
            title = "Koneksi USB-C OTG (PTP / PC Remote)",
            subtitle = "Paling stabil & cepat untuk acara nonstop dengan Sony A7.",
            icon = Icons.Filled.Usb
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (usbDevices.isEmpty()) "Belum ada perangkat USB terdeteksi"
                    else "${usbDevices.size} perangkat USB terdeteksi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = onRefreshUsb,
                    modifier = Modifier.testTag("settings_refresh_usb_button")
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_usb),
                        tint = AlphaAmberBright
                    )
                }
            }

            usbDevices.forEach { dev ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (dev.isSony) AlphaAmber else StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${dev.manufacturerName} • ${dev.productName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryText
                            )
                            Text(
                                text = "VID:${dev.vendorId.toString(16).uppercase()} PID:${dev.productId.toString(16).uppercase()}" +
                                    if (dev.hasPermission) " • Diizinkan" else " • Perlu Izin",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dev.isSony) AlphaAmberBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = dev.interfaceClassLabel + if (dev.endpointSummary.isNotBlank()) " • ${dev.endpointSummary}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dev.isPtpImaging) LiveEmerald else TallyRed
                            )
                        }
                        FilledTonalButton(
                            onClick = { onConnectUsb(dev.deviceName) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AlphaAmber,
                                contentColor = IvoryText
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Sambung")
                        }
                    }
                }
            }

            Button(
                onClick = { onConnectUsb(null) },
                colors = ButtonDefaults.buttonColors(containerColor = AlphaAmber, contentColor = IvoryText),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_connect_usb_button")
            ) {
                Icon(Icons.Filled.Usb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hubungkan Sony A7 via USB", fontWeight = FontWeight.SemiBold)
            }
        }

        // WiFi Remote API Card
        SettingsCard(
            title = "Koneksi WiFi (Sony Camera Remote API)",
            subtitle = "Tanpa kabel melalui hotspot WiFi Direct bawaan Sony A7.",
            icon = Icons.Filled.Wifi
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = wifiHostInput,
                    onValueChange = { wifiHostInput = it },
                    label = { Text("Alamat IP Kamera") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AlphaAmber,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    ),
                    modifier = Modifier
                        .weight(1.7f)
                        .testTag("settings_wifi_host_input")
                )
                OutlinedTextField(
                    value = wifiPortInput,
                    onValueChange = { wifiPortInput = it.filter(Char::isDigit).take(5) },
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AlphaAmber,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    ),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("settings_wifi_port_input")
                )
            }

            Button(
                onClick = {
                    val port = wifiPortInput.toIntOrNull() ?: 8080
                    onConnectWifi(wifiHostInput, port)
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = IvoryText),
                border = BorderStroke(1.dp, StudioBorder),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_connect_wifi_button")
            ) {
                Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hubungkan Sony A7 via WiFi", fontWeight = FontWeight.SemiBold)
            }
        }

        // Preview Studio Mode Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, PreviewGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = PreviewGold)
                    Column {
                        Text("Mode Pratinjau Studio", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                        Text(
                            "Uji hitung mundur, bingkai cetak & printer sebelum kamera dipasang.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                val isPreview = (connectionState as? CameraConnectionState.Connected)?.mode == ConnectionMode.PREVIEW_STUDIO
                OutlinedButton(
                    onClick = { if (isPreview) onDisconnect() else onEnablePreviewMode() },
                    border = BorderStroke(1.dp, PreviewGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("settings_preview_toggle_button")
                ) {
                    Text(if (isPreview) "Matikan" else "Aktifkan", color = PreviewGold)
                }
            }
        }

        // Auto-Print Card
        SettingsCard(
            title = "Cetak Foto Otomatis",
            subtitle = "Cetak langsung ke printer foto setelah sesi selesai.",
            icon = Icons.Filled.Print
        ) {
            SwitchRow(
                label = "Aktifkan Cetak Otomatis",
                checked = settings.autoPrintEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoPrintEnabled = enabled) } }
            )

            HorizontalDivider(color = StudioBorder)

            StepperRow(
                label = "Jumlah salinan default",
                valueText = "${settings.defaultCopies} lembar",
                onDecrement = {
                    onUpdateSettings { it.copy(defaultCopies = (it.defaultCopies - 1).coerceAtLeast(1)) }
                },
                onIncrement = {
                    onUpdateSettings { it.copy(defaultCopies = (it.defaultCopies + 1).coerceAtMost(5)) }
                }
            )

            StepperRow(
                label = "Jeda sebelum cetak otomatis",
                valueText = "${settings.autoPrintDelaySeconds} dtk",
                onDecrement = {
                    onUpdateSettings { it.copy(autoPrintDelaySeconds = (it.autoPrintDelaySeconds - 1).coerceAtLeast(2)) }
                },
                onIncrement = {
                    onUpdateSettings { it.copy(autoPrintDelaySeconds = (it.autoPrintDelaySeconds + 1).coerceAtMost(15)) }
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Metode Pencetakan", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                PrintMethod.entries.forEach { method ->
                    val selected = settings.printMethod == method
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) AlphaAmber.copy(alpha = 0.14f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) AlphaAmber else StudioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateSettings { it.copy(printMethod = method) } }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = method.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) AlphaAmberBright else IvoryText
                            )
                            Text(
                                text = if (method == PrintMethod.ANDROID_PRINT)
                                    "Mendukung Canon Selphy, Epson, HP, Brother & Mopria via WiFi/USB."
                                else "Kirim JPEG langsung via TCP Socket (port 9100) tanpa dialog sistem.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = settings.printMethod == PrintMethod.DIRECT_TCP) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = printerIpInput,
                            onValueChange = { printerIpInput = it },
                            label = { Text("IP Printer Jaringan") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AlphaAmber,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier.weight(1.7f)
                        )
                        OutlinedTextField(
                            value = printerPortInput,
                            onValueChange = { printerPortInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AlphaAmber,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    directPrinterIp = printerIpInput.trim(),
                                    directPrinterPort = printerPortInput.toIntOrNull() ?: 9100
                                )
                            }
                        },
                        border = BorderStroke(1.dp, AlphaAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan IP Printer", color = AlphaAmberBright)
                    }
                }
            }

            HorizontalDivider(color = StudioBorder)

            StepperRow(
                label = "Jeda antar pose",
                valueText = "${settings.intervalSeconds} dtk",
                onDecrement = {
                    onUpdateSettings { it.copy(intervalSeconds = (it.intervalSeconds - 1).coerceAtLeast(1)) }
                },
                onIncrement = {
                    onUpdateSettings { it.copy(intervalSeconds = (it.intervalSeconds + 1).coerceAtMost(8)) }
                }
            )
            SwitchRow(
                label = "Simpan otomatis ke Galeri perangkat",
                checked = settings.saveToGallery,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(saveToGallery = enabled) } }
            )
            SwitchRow(
                label = "Suara bip hitung mundur",
                checked = settings.soundBeepEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(soundBeepEnabled = enabled) } }
            )
        }

        // Expandable Sony A7 Quick Guide
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showGuide = !showGuide },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Panduan Singkat Pengaturan Sony A7",
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText
                    )
                    Icon(
                        imageVector = if (showGuide) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = showGuide) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Via Kabel USB-C OTG (Direkomendasikan):",
                            style = MaterialTheme.typography.labelLarge,
                            color = AlphaAmberBright
                        )
                        Text(
                            "1. Pada kamera Sony A7: Menu → Network/Setup → USB Connection → pilih 'PC Remote'.\n" +
                                "2. Gunakan kabel data USB-C OTG berkualitas (bukan kabel cas saja).\n" +
                                "3. Tekan 'Hubungkan Sony A7 via USB' lalu setujui izin perangkat USB Android.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Via WiFi Direct (Sony Camera Remote API):",
                            style = MaterialTheme.typography.labelLarge,
                            color = AlphaAmberBright
                        )
                        Text(
                            "1. Pada Sony A7: Menu → Application / Network → 'Smart Remote Embedded' (A7/A7II) atau 'Control w/ Smartphone'.\n" +
                                "2. Hubungkan WiFi ponsel/tablet ini ke SSID kamera (DIRECT-xxxx:ILCE-7...).\n" +
                                "3. Alamat IP default biasanya 192.168.122.1 port 8080, lalu tekan Hubungkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Expandable diagnostic logs
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLogs = !showLogs },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(
                            "Log Diagnostik (${diagnosticLogs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText
                        )
                    }
                    Icon(
                        imageVector = if (showLogs) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = showLogs) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (diagnosticLogs.isEmpty()) {
                            Text(
                                "Belum ada aktivitas koneksi.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            diagnosticLogs.forEach { entry ->
                                Text(
                                    text = entry,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AlphaAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = AlphaAmberBright, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryText,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AlphaAmber)
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryText,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement) {
                Icon(Icons.Filled.Remove, contentDescription = "Kurangi", tint = IvoryText, modifier = Modifier.size(18.dp))
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = AlphaAmberBright,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onIncrement) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah", tint = IvoryText, modifier = Modifier.size(18.dp))
            }
        }
    }
}
