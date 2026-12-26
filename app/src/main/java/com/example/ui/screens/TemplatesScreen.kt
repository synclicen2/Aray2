package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TemplateEntity
import com.example.data.model.FrameThemePalette
import com.example.data.model.TemplateLayoutType
import com.example.ui.components.ComposedTemplatePreviewCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AlphaAmber
import com.example.ui.theme.AlphaAmberBright
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun TemplatesScreen(
    templates: List<TemplateEntity>,
    activeTemplate: TemplateEntity,
    isExpanded: Boolean,
    onSelectTemplate: (TemplateEntity) -> Unit,
    onSaveTemplate: (TemplateEntity) -> Unit,
    onApplyAndGoToBooth: (TemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var draftTitle by remember(activeTemplate.id) { mutableStateOf(activeTemplate.footerTitle) }
    var draftSubtitle by remember(activeTemplate.id) { mutableStateOf(activeTemplate.footerSubtitle) }
    var draftTheme by remember(activeTemplate.id) { mutableStateOf(activeTemplate.frameTheme) }
    var draftLayout by remember(activeTemplate.id) { mutableStateOf(activeTemplate.layoutType) }
    var draftShowDate by remember(activeTemplate.id) { mutableStateOf(activeTemplate.showDate) }
    var draftShowAccent by remember(activeTemplate.id) { mutableStateOf(activeTemplate.showCornerAccent) }

    LaunchedEffect(activeTemplate.id) {
        draftTitle = activeTemplate.footerTitle
        draftSubtitle = activeTemplate.footerSubtitle
        draftTheme = activeTemplate.frameTheme
        draftLayout = activeTemplate.layoutType
        draftShowDate = activeTemplate.showDate
        draftShowAccent = activeTemplate.showCornerAccent
    }

    val previewTemplate = activeTemplate.copy(
        layoutType = draftLayout,
        frameTheme = draftTheme,
        footerTitle = draftTitle,
        footerSubtitle = draftSubtitle,
        showDate = draftShowDate,
        showCornerAccent = draftShowAccent
    )

    val layoutEnum = runCatching { TemplateLayoutType.valueOf(draftLayout) }
        .getOrDefault(TemplateLayoutType.STRIP_3)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        StudioSectionHeader(
            title = "Template & Bingkai Cetak",
            subtitle = "Pilih ukuran kertas 2×6\" atau 4R dan sesuaikan teks acara Anda."
        )

        // Preset selector strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(templates, key = { it.id }) { tpl ->
                val isSelected = tpl.id == activeTemplate.id
                val tplLayout = runCatching { TemplateLayoutType.valueOf(tpl.layoutType) }
                    .getOrDefault(TemplateLayoutType.STRIP_3)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) AlphaAmber.copy(alpha = 0.14f) else StudioSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) AlphaAmber else StudioBorder
                    ),
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTemplate(tpl) }
                        .testTag("template_preset_${tpl.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tplLayout.paperLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) AlphaAmberBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Aktif",
                                    tint = AlphaAmberBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = tpl.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tplLayout.shotCount} jepretan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Responsive preview + customization panel
        if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ComposedTemplatePreviewCard(
                        template = previewTemplate,
                        modifier = Modifier.width(if (layoutEnum.isStrip) 190.dp else 290.dp)
                    )
                }
                Column(modifier = Modifier.weight(1.2f)) {
                    TemplateEditorFields(
                        draftLayout = draftLayout,
                        draftTheme = draftTheme,
                        draftTitle = draftTitle,
                        draftSubtitle = draftSubtitle,
                        draftShowDate = draftShowDate,
                        draftShowAccent = draftShowAccent,
                        onLayoutChange = { draftLayout = it },
                        onThemeChange = { draftTheme = it },
                        onTitleChange = { draftTitle = it },
                        onSubtitleChange = { draftSubtitle = it },
                        onShowDateChange = { draftShowDate = it },
                        onShowAccentChange = { draftShowAccent = it },
                        onSave = { onSaveTemplate(previewTemplate) },
                        onApply = { onApplyAndGoToBooth(previewTemplate) }
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ComposedTemplatePreviewCard(
                        template = previewTemplate,
                        modifier = Modifier.width(if (layoutEnum.isStrip) 150.dp else 248.dp)
                    )
                }
            }

            TemplateEditorFields(
                draftLayout = draftLayout,
                draftTheme = draftTheme,
                draftTitle = draftTitle,
                draftSubtitle = draftSubtitle,
                draftShowDate = draftShowDate,
                draftShowAccent = draftShowAccent,
                onLayoutChange = { draftLayout = it },
                onThemeChange = { draftTheme = it },
                onTitleChange = { draftTitle = it },
                onSubtitleChange = { draftSubtitle = it },
                onShowDateChange = { draftShowDate = it },
                onShowAccentChange = { draftShowAccent = it },
                onSave = { onSaveTemplate(previewTemplate) },
                onApply = { onApplyAndGoToBooth(previewTemplate) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TemplateEditorFields(
    draftLayout: String,
    draftTheme: String,
    draftTitle: String,
    draftSubtitle: String,
    draftShowDate: Boolean,
    draftShowAccent: Boolean,
    onLayoutChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onShowDateChange: (Boolean) -> Unit,
    onShowAccentChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onApply: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Layout selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tata Letak Kertas",
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TemplateLayoutType.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { layout ->
                            val selected = draftLayout == layout.name
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) AlphaAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AlphaAmber else StudioBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onLayoutChange(layout.name) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = layout.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) AlphaAmberBright else IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${layout.shotCount} foto • ${layout.paperLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Theme swatches
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Warna Bingkai",
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FrameThemePalette.entries.forEach { palette ->
                    val selected = draftTheme == palette.name
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onThemeChange(palette.name) }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.bgColor)
                                .border(
                                    width = if (selected) 3.dp else 1.5.dp,
                                    color = if (selected) AlphaAmber else StudioBorder,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = palette.displayName,
                                    tint = palette.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = palette.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) IvoryText else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Text fields
        OutlinedTextField(
            value = draftTitle,
            onValueChange = { if (it.length <= 28) onTitleChange(it) },
            label = { Text("Judul Acara") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AlphaAmber,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = IvoryText,
                unfocusedTextColor = IvoryText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("template_title_input")
        )

        OutlinedTextField(
            value = draftSubtitle,
            onValueChange = { if (it.length <= 36) onSubtitleChange(it) },
            label = { Text("Subjudul / Lokasi") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AlphaAmber,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = IvoryText,
                unfocusedTextColor = IvoryText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("template_subtitle_input")
        )

        // Switches
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan tanggal otomatis", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                    Switch(
                        checked = draftShowDate,
                        onCheckedChange = onShowDateChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = AlphaAmber)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aksen bingkai & emblem", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                    Switch(
                        checked = draftShowAccent,
                        onCheckedChange = onShowAccentChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = AlphaAmber)
                    )
                }
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = IvoryText),
                border = BorderStroke(1.dp, StudioBorder),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("template_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = AlphaAmber, contentColor = IvoryText),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("template_apply_button")
            ) {
                Text("Pakai di Booth", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
