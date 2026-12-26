package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PrintDisabled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TemplateEntity
import com.example.data.model.BoothSettings
import com.example.data.model.CameraConnectionState
import com.example.data.model.CaptureFlowState
import com.example.data.model.ConnectionMode
import com.example.data.model.PrintStatus
import com.example.data.model.TemplateLayoutType
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.PrintStatusBadge
import com.example.ui.components.TelemetryChip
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
import java.io.File

@Composable
fun BoothScreen(
    connectionState: CameraConnectionState,
    liveFrame: Bitmap?,
    settings: BoothSettings,
    activeTemplate: TemplateEntity,
    captureFlow: CaptureFlowState,
    sessionRawPaths: List<String>,
    flashAlpha: Float,
    isExpanded: Boolean,
    onStartSession: () -> Unit,
    onCancelSession: () -> Unit,
    onConnectUsb: () -> Unit,
    onConnectWifi: () -> Unit,
    onEnablePreviewMode: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleAutoPrint: () -> Unit,
    onChangeCountdown: (Int) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetryLiveView: () -> Unit,
    onPrintNow: () -> Unit,
    onCancelAutoPrint: () -> Unit,
    onSaveReview: (String) -> Unit,
    onShareReview: (String, String) -> Unit,
    onFinishReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layout = runCatching { TemplateLayoutType.valueOf(activeTemplate.layoutType) }
        .getOrDefault(TemplateLayoutType.STRIP_3)

    val animatedFlash by animateFloatAsState(
        targetValue = flashAlpha,
        animationSpec = tween(durationMillis = if (flashAlpha > 0f) 60 else 280),
        label = "shutter_flash"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (isExpanded && connectionState is CameraConnectionState.Connected) {
            // Tablet / Landscape Kiosk Split: Live View left, Tactile Controls right
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    LiveViewCanvas(
                        liveFrame = liveFrame,
                        connectionState = connectionState,
                        settings = settings,
                        activeTemplate = activeTemplate,
                        captureFlow = captureFlow,
                        onRetryLiveView = onRetryLiveView,
                        onOpenSettings = onOpenSettings
                    )
                    TopOverlayHud(
                        connectionState = connectionState,
                        settings = settings,
                        activeTemplate = activeTemplate,
                        onToggleGrid = onToggleGrid,
                        onToggleMirror = onToggleMirror,
                        onToggleAutoPrint = onToggleAutoPrint,
                        onOpenTemplates = onOpenTemplates
                    )
                }

                Surface(
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight(),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        SessionSlotProgress(
                            totalShots = layout.shotCount,
                            capturedPaths = sessionRawPaths,
                            isVertical = true
                        )
                        ShutterControlCluster(
                            captureFlow = captureFlow,
                            countdownSeconds = settings.countdownSeconds,
                            onChangeCountdown = onChangeCountdown,
                            onStartSession = onStartSession,
                            onCancelSession = onCancelSession,
                            templateName = activeTemplate.name,
                            onOpenTemplates = onOpenTemplates
                        )
                    }
                }
            }
        } else {
            // Handheld Portrait Layout (or full-width disconnected hero)
            Box(modifier = Modifier.fillMaxSize()) {
                when (connectionState) {
                    is CameraConnectionState.Connected -> {
                        LiveViewCanvas(
                            liveFrame = liveFrame,
                            connectionState = connectionState,
                            settings = settings,
                            activeTemplate = activeTemplate,
                            captureFlow = captureFlow,
                            onRetryLiveView = onRetryLiveView,
                            onOpenSettings = onOpenSettings
                        )
                        TopOverlayHud(
                            connectionState = connectionState,
                            settings = settings,
                            activeTemplate = activeTemplate,
                            onToggleGrid = onToggleGrid,
                            onToggleMirror = onToggleMirror,
                            onToggleAutoPrint = onToggleAutoPrint,
                            onOpenTemplates = onOpenTemplates
                        )
                        // Bottom shutter dock
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            ObsidianBg.copy(alpha = 0.86f),
                                            ObsidianBg.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (sessionRawPaths.isNotEmpty() || captureFlow !is CaptureFlowState.Idle) {
                                SessionSlotProgress(
                                    totalShots = layout.shotCount,
                                    capturedPaths = sessionRawPaths,
                                    isVertical = false
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Template switcher button
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenTemplates)
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("booth_template_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(StudioSurfaceElevated.copy(alpha = 0.92f))
                                            .border(1.dp, StudioBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Style,
                                            contentDescription = "Pilih template",
                                            tint = IvoryText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${layout.shotCount} Foto",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Primary shutter button
                                ShutterButton(
                                    isBusy = captureFlow !is CaptureFlowState.Idle,
                                    onClick = {
                                        if (captureFlow is CaptureFlowState.Idle) onStartSession()
                                        else onCancelSession()
                                    }
                                )

                                // Countdown toggle pill
                                val nextSec = when (settings.countdownSeconds) {
                                    3 -> 5
                                    5 -> 10
                                    else -> 3
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onChangeCountdown(nextSec) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("booth_timer_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(StudioSurfaceElevated.copy(alpha = 0.92f))
                                            .border(1.dp, StudioBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${settings.countdownSeconds}s",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AlphaAmberBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Timer",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        DisconnectedHeroView(
                            connectionState = connectionState,
                            activeTemplate = activeTemplate,
                            onConnectUsb = onConnectUsb,
                            onConnectWifi = onConnectWifi,
                            onEnablePreviewMode = onEnablePreviewMode,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }
            }
        }

        // Countdown & capturing overlays
        AnimatedVisibility(
            visible = captureFlow is CaptureFlowState.CountingDown ||
                captureFlow is CaptureFlowState.Capturing ||
                captureFlow is CaptureFlowState.BetweenShots ||
                captureFlow is CaptureFlowState.Composing,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(180))
        ) {
            CountdownOverlay(
                state = captureFlow,
                onCancel = onCancelSession
            )
        }

        // Review & Auto-Print overlay
        AnimatedVisibility(
            visible = captureFlow is CaptureFlowState.Review,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            if (captureFlow is CaptureFlowState.Review) {
                ReviewAndPrintOverlay(
                    review = captureFlow,
                    copies = settings.defaultCopies,
                    templateName = activeTemplate.name,
                    onPrintNow = onPrintNow,
                    onCancelAutoPrint = onCancelAutoPrint,
                    onSaveGallery = { onSaveReview(captureFlow.composedPath) },
                    onShare = { onShareReview(captureFlow.composedPath, activeTemplate.footerTitle) },
                    onFinish = onFinishReview
                )
            }
        }

        // Shutter white flash pulse
        if (animatedFlash > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(animatedFlash)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun LiveViewCanvas(
    liveFrame: Bitmap?,
    connectionState: CameraConnectionState.Connected,
    settings: BoothSettings,
    activeTemplate: TemplateEntity,
    captureFlow: CaptureFlowState,
    onRetryLiveView: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090C)),
        contentAlignment = Alignment.Center
    ) {
        if (liveFrame != null) {
            Image(
                bitmap = liveFrame.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_live_view),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (settings.mirrorLiveView) -1f else 1f
                    }
            )
        } else {
            // Connected but waiting for first live view frame — show real diagnostic hint & retry action
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                CircularProgressIndicator(
                    color = AlphaAmber,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Menunggu aliran Live View dari ${connectionState.deviceLabel}...",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    textAlign = TextAlign.Center
                )
                val hintText = connectionState.exposure.liveViewHint.ifBlank {
                    "Pastikan layar kamera Sony A7 menyala, mode dial di Foto (M/A/S/P), dan USB Connection = 'PC Remote'."
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (connectionState.mode == ConnectionMode.USB_PTP) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onRetryLiveView,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AlphaAmber,
                                contentColor = IvoryText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("retry_liveview_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Coba Ulang")
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            border = BorderStroke(1.dp, StudioBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("open_usb_log_button")
                        ) {
                            Text("Cek Log USB", color = IvoryText)
                        }
                    }
                }
            }
        }

        // Subtle vignette edge darkening for cinematic contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.42f)
                        )
                    )
                )
        )

        // Rule-of-thirds composition grid + Sony Alpha corner viewfinder brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (settings.showGridOverlay) {
                val gridColor = Color.White.copy(alpha = 0.28f)
                drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
                drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1.5f)
                drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
                drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1.5f)
            }

            // Corner viewfinder focus brackets
            val pad = 28.dp.toPx()
            val len = 26.dp.toPx()
            val bracketColor = if (captureFlow is CaptureFlowState.Capturing) AlphaAmber else IvoryText.copy(alpha = 0.55f)
            val stroke = 2.5.dp.toPx()
            // Top-left
            drawLine(bracketColor, Offset(pad, pad), Offset(pad + len, pad), stroke)
            drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + len), stroke)
            // Top-right
            drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad - len, pad), stroke)
            drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke)
            // Bottom-left
            drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke)
            drawLine(bracketColor, Offset(pad, h - pad), Offset(pad, h - pad - len), stroke)
            // Bottom-right
            drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), stroke)
            drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), stroke)
        }

        // Preview mode subtle bottom-left watermark pill so it is never confused with real camera feed
        if (connectionState.mode == ConnectionMode.PREVIEW_STUDIO) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 240.dp)
                    .alpha(0.9f),
                shape = RoundedCornerShape(50.dp),
                color = Color.Black.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, PreviewGold.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "GAMBAR PRATINJAU • BUKAN FEED KAMERA",
                    style = MaterialTheme.typography.labelSmall,
                    color = PreviewGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun TopOverlayHud(
    connectionState: CameraConnectionState.Connected,
    settings: BoothSettings,
    activeTemplate: TemplateEntity,
    onToggleGrid: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleAutoPrint: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConnectionStatusPill(state = connectionState)

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleGrid,
                            modifier = Modifier.testTag("toggle_grid_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridOn,
                                contentDescription = stringResource(R.string.cd_toggle_grid),
                                tint = if (settings.showGridOverlay) AlphaAmberBright else IvoryText.copy(alpha = 0.75f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleMirror,
                            modifier = Modifier.testTag("toggle_mirror_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flip,
                                contentDescription = stringResource(R.string.cd_toggle_mirror),
                                tint = if (settings.mirrorLiveView) AlphaAmberBright else IvoryText.copy(alpha = 0.75f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleAutoPrint,
                            modifier = Modifier.testTag("toggle_autoprint_button")
                        ) {
                            Icon(
                                imageVector = if (settings.autoPrintEnabled) Icons.Filled.Print else Icons.Filled.PrintDisabled,
                                contentDescription = stringResource(R.string.cd_toggle_autoprint),
                                tint = if (settings.autoPrintEnabled) LiveEmerald else IvoryText.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Camera exposure telemetry row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryChip(label = "ISO", value = connectionState.exposure.iso)
            TelemetryChip(label = "SS", value = connectionState.exposure.shutterSpeed)
            TelemetryChip(label = "F", value = connectionState.exposure.aperture)
            if (connectionState.exposure.liveFps > 0) {
                TelemetryChip(label = "FPS", value = "${connectionState.exposure.liveFps}")
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, AlphaAmber.copy(alpha = 0.45f)),
                modifier = Modifier.clickable(onClick = onOpenTemplates)
            ) {
                Text(
                    text = activeTemplate.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = AlphaAmberBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun DisconnectedHeroView(
    connectionState: CameraConnectionState,
    activeTemplate: TemplateEntity,
    onConnectUsb: () -> Unit,
    onConnectWifi: () -> Unit,
    onEnablePreviewMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_hero)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_studio_hero,
            contentDescription = "Studio kamera Sony A7",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.72f),
                            ObsidianBg.copy(alpha = 0.62f),
                            ObsidianBg.copy(alpha = 0.94f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with brand & status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AlphaAmber)
                    )
                    Text(
                        text = "ALPHABOOTH",
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IvoryText
                    )
                }
                ConnectionStatusPill(state = connectionState)
            }

            // Bottom centered hero controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Hubungkan Sony A7 Anda",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Mulai Live View & cetak foto otomatis melalui kabel USB-C OTG (PTP) atau WiFi Direct kamera.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (connectionState is CameraConnectionState.Error) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TallyRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, TallyRed.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = connectionState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFB4AB),
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (connectionState is CameraConnectionState.Connecting) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = AlphaAmber,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = connectionState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onConnectUsb,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlphaAmber,
                            contentColor = IvoryText
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_connect_usb_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Usb,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Via USB", style = MaterialTheme.typography.labelLarge)
                    }
                    FilledTonalButton(
                        onClick = onConnectWifi,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = StudioSurfaceElevated,
                            contentColor = IvoryText
                        ),
                        border = BorderStroke(1.dp, StudioBorder),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_connect_wifi_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wifi,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Via WiFi", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = onEnablePreviewMode,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PreviewGold.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_preview_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = PreviewGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Coba Mode Pratinjau Studio",
                        color = PreviewGold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Text(
                    text = "Template aktif: ${activeTemplate.name} • Atur IP kamera & printer di tab Koneksi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable(onClick = onOpenSettings)
                        .padding(top = 2.dp, bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(
    isBusy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isBusy) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shutter_scale"
    )
    Box(
        modifier = modifier
            .size(84.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .border(4.dp, IvoryText, CircleShape)
            .padding(6.dp)
            .clip(CircleShape)
            .background(if (isBusy) TallyRed else AlphaAmber)
            .clickable(onClick = onClick)
            .testTag("booth_shutter_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isBusy) Icons.Filled.Close else Icons.Filled.CameraAlt,
            contentDescription = stringResource(R.string.cd_shutter_button),
            tint = IvoryText,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun ShutterControlCluster(
    captureFlow: CaptureFlowState,
    countdownSeconds: Int,
    onChangeCountdown: (Int) -> Unit,
    onStartSession: () -> Unit,
    onCancelSession: () -> Unit,
    templateName: String,
    onOpenTemplates: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(3, 5, 10).forEach { sec ->
                val selected = countdownSeconds == sec
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) AlphaAmber else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) AlphaAmberBright else StudioBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onChangeCountdown(sec) }
                ) {
                    Text(
                        text = "${sec}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        ShutterButton(
            isBusy = captureFlow !is CaptureFlowState.Idle,
            onClick = {
                if (captureFlow is CaptureFlowState.Idle) onStartSession()
                else onCancelSession()
            }
        )

        Text(
            text = if (captureFlow is CaptureFlowState.Idle) "SENTUH UNTUK MULAI" else "BATALKAN SESI",
            style = MaterialTheme.typography.labelSmall,
            color = IvoryText,
            letterSpacing = 1.sp
        )

        OutlinedButton(
            onClick = onOpenTemplates,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = templateName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SessionSlotProgress(
    totalShots: Int,
    capturedPaths: List<String>,
    isVertical: Boolean
) {
    if (isVertical) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "SLOT FOTO (${capturedPaths.size}/$totalShots)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            for (idx in 0 until totalShots) {
                SlotThumbnailBox(
                    index = idx,
                    path = capturedPaths.getOrNull(idx),
                    modifier = Modifier
                        .width(120.dp)
                        .height(74.dp)
                )
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until totalShots) {
                SlotThumbnailBox(
                    index = idx,
                    path = capturedPaths.getOrNull(idx),
                    modifier = Modifier
                        .width(58.dp)
                        .height(42.dp)
                )
            }
        }
    }
}

@Composable
private fun SlotThumbnailBox(
    index: Int,
    path: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceElevated.copy(alpha = 0.8f))
            .border(
                width = 1.5.dp,
                color = if (path != null) LiveEmerald else StudioBorder,
                shape = RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (path != null) {
            AsyncImage(
                model = File(path),
                contentDescription = "Hasil foto ${index + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CountdownOverlay(
    state: CaptureFlowState,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (state) {
                is CaptureFlowState.CountingDown -> {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, AlphaAmber.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "FOTO ${state.shotIndex} / ${state.totalShots}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AlphaAmberBright,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(4.dp, AlphaAmber, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${state.secondsLeft}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                            color = IvoryText
                        )
                    }
                    Text(
                        text = "Bersiap & tersenyum!",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                }
                is CaptureFlowState.Capturing -> {
                    CircularProgressIndicator(color = AlphaAmber, strokeWidth = 5.dp, modifier = Modifier.size(64.dp))
                    Text(
                        text = "Memotret (${state.shotIndex}/${state.totalShots})...",
                        style = MaterialTheme.typography.headlineSmall,
                        color = IvoryText
                    )
                }
                is CaptureFlowState.BetweenShots -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Bagus!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = LiveEmerald
                            )
                            Text(
                                text = "Siap untuk pose berikutnya (${state.completedCount + 1}/${state.totalShots})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryText
                            )
                        }
                    }
                }
                CaptureFlowState.Composing -> {
                    CircularProgressIndicator(color = AlphaAmber, strokeWidth = 4.dp, modifier = Modifier.size(56.dp))
                    Text(
                        text = "Menyusun frame cetak...",
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText
                    )
                }
                else -> {}
            }

            if (state !is CaptureFlowState.Composing) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, IvoryText.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text("Batal", color = IvoryText)
                }
            }
        }
    }
}

@Composable
private fun ReviewAndPrintOverlay(
    review: CaptureFlowState.Review,
    copies: Int,
    templateName: String,
    onPrintNow: () -> Unit,
    onCancelAutoPrint: () -> Unit,
    onSaveGallery: () -> Unit,
    onShare: () -> Unit,
    onFinish: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.97f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hasil Foto Siap!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = IvoryText
                    )
                    Text(
                        text = templateName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PrintStatusBadge(status = review.printStatus)
            }

            // High-res composed preview image
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    AsyncImage(
                        model = File(review.composedPath),
                        contentDescription = "Hasil cetak photobooth",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Auto-print countdown card
            if (review.autoPrintSecondsLeft != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PreviewGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PreviewGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, tint = PreviewGold, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Cetak otomatis dalam ${review.autoPrintSecondsLeft} dtk ($copies lembar)",
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryText
                            )
                        }
                        Text(
                            text = "Batal",
                            style = MaterialTheme.typography.labelLarge,
                            color = PreviewGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onCancelAutoPrint)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("cancel_autoprint_button")
                        )
                    }
                }
            }

            // Error info if printing failed
            if (!review.printErrorMessage.isNullOrBlank()) {
                Text(
                    text = review.printErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TallyRed,
                    textAlign = TextAlign.Center
                )
            }

            // Primary action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPrintNow,
                    colors = ButtonDefaults.buttonColors(containerColor = AlphaAmber, contentColor = IvoryText),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("review_print_now_button")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak ($copies)", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = onFinish,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = StudioSurfaceElevated,
                        contentColor = IvoryText
                    ),
                    border = BorderStroke(1.dp, StudioBorder),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("review_new_session_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sesi Baru", style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveGallery,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("review_save_gallery_button")
                ) {
                    Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan")
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("review_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan")
                }
            }
        }
    }
}
