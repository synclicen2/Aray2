package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SessionEntity
import com.example.data.model.PrintStatus
import com.example.ui.components.PrintStatusBadge
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AlphaAmber
import com.example.ui.theme.AlphaAmberBright
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TallyRed
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class GalleryFilter(val label: String) {
    ALL("Semua"),
    PRINTED("Tercetak"),
    PENDING("Belum Dicetak"),
    FAILED("Gagal")
}

@Composable
fun GalleryScreen(
    sessions: List<SessionEntity>,
    defaultCopies: Int,
    isExpanded: Boolean,
    onReprint: (SessionEntity, Int) -> Unit,
    onSaveToGallery: (SessionEntity) -> Unit,
    onShare: (SessionEntity) -> Unit,
    onDelete: (SessionEntity) -> Unit,
    onGoToBooth: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(GalleryFilter.ALL) }
    var selectedSession by remember { mutableStateOf<SessionEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<SessionEntity?>(null) }

    val filtered = remember(sessions, activeFilter) {
        when (activeFilter) {
            GalleryFilter.ALL -> sessions
            GalleryFilter.PRINTED -> sessions.filter { it.printStatus == PrintStatus.PRINTED.name }
            GalleryFilter.PENDING -> sessions.filter {
                it.printStatus == PrintStatus.IDLE.name ||
                    it.printStatus == PrintStatus.QUEUED.name ||
                    it.printStatus == PrintStatus.CANCELLED.name
            }
            GalleryFilter.FAILED -> sessions.filter { it.printStatus == PrintStatus.FAILED.name }
        }
    }

    val totalPrintedCopies = remember(sessions) {
        sessions.sumOf { it.copiesPrinted }
    }

    if (selectedSession != null) {
        BackHandler { selectedSession = null }
        SessionDetailView(
            session = selectedSession!!,
            initialCopies = defaultCopies,
            onBack = { selectedSession = null },
            onReprint = { copies -> onReprint(selectedSession!!, copies) },
            onSaveToGallery = { onSaveToGallery(selectedSession!!) },
            onShare = { onShare(selectedSession!!) },
            onDelete = { pendingDelete = selectedSession }
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StudioSectionHeader(
                title = "Galeri & Riwayat Cetak",
                subtitle = "Semua hasil foto tersimpan lokal dan siap dicetak ulang."
            )

            // Summary KPI strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GalleryStatCard(
                    label = "Total Sesi",
                    value = "${sessions.size}",
                    accentColor = IvoryText,
                    modifier = Modifier.weight(1f)
                )
                GalleryStatCard(
                    label = "Lembar Tercetak",
                    value = "$totalPrintedCopies",
                    accentColor = LiveEmerald,
                    modifier = Modifier.weight(1f)
                )
                val failedCount = sessions.count { it.printStatus == PrintStatus.FAILED.name }
                GalleryStatCard(
                    label = "Antre / Gagal",
                    value = "$failedCount",
                    accentColor = if (failedCount > 0) TallyRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            // Filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GalleryFilter.entries) { filter ->
                    val selected = activeFilter == filter
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (selected) AlphaAmber else StudioSurface,
                        border = BorderStroke(1.dp, if (selected) AlphaAmberBright else StudioBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { activeFilter = filter }
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(StudioSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = if (sessions.isEmpty()) "Belum Ada Hasil Foto" else "Tidak Ada Sesi di Filter Ini",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "Mulai sesi pemotretan pertama di tab Booth untuk melihat hasil cetak otomatis di sini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onGoToBooth,
                            colors = ButtonDefaults.buttonColors(containerColor = AlphaAmber, contentColor = IvoryText),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buka Booth")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isExpanded) 4 else 2),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { session ->
                        SessionGridCard(
                            session = session,
                            onClick = { selectedSession = session }
                        )
                    }
                }
            }
        }
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = StudioSurfaceElevated,
            title = { Text("Hapus Sesi Foto?", color = IvoryText) },
            text = {
                Text(
                    "Foto asli dan hasil strip '${target.eventTitle}' akan dihapus dari aplikasi.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target)
                        if (selectedSession?.id == target.id) selectedSession = null
                        pendingDelete = null
                    }
                ) {
                    Text("Hapus", color = TallyRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal", color = IvoryText)
                }
            }
        )
    }
}

@Composable
private fun GalleryStatCard(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SessionGridCard(
    session: SessionEntity,
    onClick: () -> Unit
) {
    val status = runCatching { PrintStatus.valueOf(session.printStatus) }
        .getOrDefault(PrintStatus.IDLE)
    val dateText = remember(session.createdAt) {
        SimpleDateFormat("HH:mm • dd MMM", Locale("id", "ID")).format(Date(session.createdAt))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_session_${session.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .background(ObsidianBg),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(session.composedPath),
                    contentDescription = session.templateName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = session.templateName,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PrintStatusBadge(status = status)
            }
        }
    }
}

@Composable
private fun SessionDetailView(
    session: SessionEntity,
    initialCopies: Int,
    onBack: () -> Unit,
    onReprint: (Int) -> Unit,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var copies by remember(session.id) { mutableIntStateOf(initialCopies.coerceIn(1, 5)) }
    val status = runCatching { PrintStatus.valueOf(session.printStatus) }
        .getOrDefault(PrintStatus.IDLE)
    val timestamp = remember(session.createdAt) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(session.createdAt))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = IvoryText
                    )
                }
                Column {
                    Text(session.templateName, style = MaterialTheme.typography.titleLarge, color = IvoryText)
                    Text(
                        "$timestamp • ${session.connectionSource}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = TallyRed
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                AsyncImage(
                    model = File(session.composedPath),
                    contentDescription = session.eventTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrintStatusBadge(status = status)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Jumlah:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = { if (copies > 1) copies-- }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Kurangi salinan", tint = IvoryText, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "$copies",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { if (copies < 5) copies++ }) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah salinan", tint = IvoryText, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Button(
                    onClick = { onReprint(copies) },
                    colors = ButtonDefaults.buttonColors(containerColor = AlphaAmber, contentColor = IvoryText),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gallery_reprint_button")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak Ulang ($copies Lembar)", fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveToGallery,
                        border = BorderStroke(1.dp, StudioBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (session.exportedToGallery) "Tersimpan" else "Simpan")
                    }
                    OutlinedButton(
                        onClick = onShare,
                        border = BorderStroke(1.dp, StudioBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }
            }
        }
    }
}
