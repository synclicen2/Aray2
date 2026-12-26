package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PrintDisabled
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TemplateEntity
import com.example.data.model.CameraConnectionState
import com.example.data.model.ConnectionMode
import com.example.data.model.FrameThemePalette
import com.example.data.model.PrintStatus
import com.example.data.model.TemplateLayoutType
import com.example.ui.theme.InfoSky
import com.example.ui.theme.InfoSkyContainer
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.PreviewGold
import com.example.ui.theme.PreviewGoldContainer
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConnectionStatusPill(
    state: CameraConnectionState,
    modifier: Modifier = Modifier
) {
    val (bg, fg, dotColor, label) = when (state) {
        is CameraConnectionState.Connected -> when (state.mode) {
            ConnectionMode.PREVIEW_STUDIO -> Quad(
                PreviewGoldContainer,
                PreviewGold,
                PreviewGold,
                "MODE PRATINJAU"
            )
            ConnectionMode.USB_PTP -> Quad(
                LiveEmeraldContainer,
                LiveEmerald,
                LiveEmerald,
                "USB PTP • LIVE"
            )
            ConnectionMode.WIFI_REMOTE -> Quad(
                LiveEmeraldContainer,
                LiveEmerald,
                LiveEmerald,
                "WIFI • LIVE"
            )
        }
        is CameraConnectionState.Connecting -> Quad(
            InfoSkyContainer,
            InfoSky,
            InfoSky,
            "MENGHUBUNGKAN..."
        )
        is CameraConnectionState.Error -> Quad(
            TallyRedContainer,
            TallyRed,
            TallyRed,
            "GAGAL KONEKSI"
        )
        CameraConnectionState.Disconnected -> Quad(
            StudioSurfaceElevated.copy(alpha = 0.88f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline,
            "KAMERA OFFLINE"
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val shouldPulse = state is CameraConnectionState.Connected || state is CameraConnectionState.Connecting

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(if (shouldPulse) pulseAlpha else 1f)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TelemetryChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PrintStatusBadge(
    status: PrintStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        PrintStatus.PRINTED -> Triple(LiveEmeraldContainer, LiveEmerald, Icons.Filled.CheckCircle)
        PrintStatus.PRINTING -> Triple(InfoSkyContainer, InfoSky, Icons.Filled.Print)
        PrintStatus.QUEUED -> Triple(PreviewGoldContainer, PreviewGold, Icons.Filled.HourglassTop)
        PrintStatus.FAILED -> Triple(TallyRedContainer, TallyRed, Icons.Filled.ErrorOutline)
        PrintStatus.CANCELLED -> Triple(StudioSurfaceElevated, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Filled.PrintDisabled)
        PrintStatus.IDLE -> Triple(StudioSurfaceElevated, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Filled.Schedule)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ComposedTemplatePreviewCard(
    template: TemplateEntity,
    modifier: Modifier = Modifier,
    titleOverride: String? = null,
    subtitleOverride: String? = null
) {
    val layout = runCatching { TemplateLayoutType.valueOf(template.layoutType) }
        .getOrDefault(TemplateLayoutType.STRIP_3)
    val theme = runCatching { FrameThemePalette.valueOf(template.frameTheme) }
        .getOrDefault(FrameThemePalette.OBSIDIAN)
    val sampleResIds = listOf(
        R.drawable.img_preview_pose_1,
        R.drawable.img_preview_pose_2,
        R.drawable.img_preview_pose_3,
        R.drawable.img_preview_pose_1
    )

    val aspect = if (layout.isStrip) 1f / 3f else 2f / 3f
    val footerTitle = (titleOverride ?: template.footerTitle).ifBlank { "ALPHABOOTH" }
    val footerSub = (subtitleOverride ?: template.footerSubtitle)
    val dateStr = if (template.showDate) {
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date()).uppercase(Locale("id", "ID"))
    } else ""

    Surface(
        modifier = modifier.aspectRatio(aspect),
        shape = RoundedCornerShape(12.dp),
        color = theme.bgColor,
        border = BorderStroke(1.5.dp, theme.borderColor),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (layout.isStrip) 8.dp else 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (layout.isStrip) 6.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (layout) {
                TemplateLayoutType.STRIP_3 -> {
                    for (i in 0 until 3) {
                        PreviewPhotoSlot(
                            resId = sampleResIds[i],
                            accentColor = theme.accentColor,
                            showAccent = template.showCornerAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
                TemplateLayoutType.GRID_4R -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PreviewPhotoSlot(sampleResIds[0], theme.accentColor, template.showCornerAccent, Modifier.weight(1f).fillMaxSize())
                        PreviewPhotoSlot(sampleResIds[1], theme.accentColor, template.showCornerAccent, Modifier.weight(1f).fillMaxSize())
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PreviewPhotoSlot(sampleResIds[2], theme.accentColor, template.showCornerAccent, Modifier.weight(1f).fillMaxSize())
                        PreviewPhotoSlot(sampleResIds[3], theme.accentColor, template.showCornerAccent, Modifier.weight(1f).fillMaxSize())
                    }
                }
                TemplateLayoutType.DUO_4R -> {
                    PreviewPhotoSlot(sampleResIds[0], theme.accentColor, template.showCornerAccent, Modifier.fillMaxWidth().weight(1f))
                    PreviewPhotoSlot(sampleResIds[1], theme.accentColor, template.showCornerAccent, Modifier.fillMaxWidth().weight(1f))
                }
                TemplateLayoutType.SINGLE_4R -> {
                    PreviewPhotoSlot(sampleResIds[0], theme.accentColor, template.showCornerAccent, Modifier.fillMaxWidth().weight(1f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(if (layout.isStrip) 22.dp else 32.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.accentColor)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = footerTitle.uppercase(Locale("id", "ID")),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = if (layout.isStrip) 8.5.sp else 11.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = theme.primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val line = listOf(footerSub.trim(), dateStr).filter { it.isNotBlank() }.joinToString(" • ")
                if (line.isNotBlank()) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (layout.isStrip) 6.sp else 7.5.sp
                        ),
                        color = theme.secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewPhotoSlot(
    resId: Int,
    accentColor: Color,
    showAccent: Boolean,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(StudioBorder)
            .then(
                if (showAccent) Modifier.border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(6.dp)
                ) else Modifier
            )
    ) {
        AsyncImage(
            model = resId,
            contentDescription = "Contoh foto template",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
