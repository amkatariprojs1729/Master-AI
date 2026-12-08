package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.export.ExportFormat
import com.example.export.ExportOptions
import com.example.export.RoadmapExportBundle
import com.example.export.RoadmapExportEngine
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadmapExportSheet(
    bundle: RoadmapExportBundle,
    onDismiss: () -> Unit,
    onExportComplete: (String) -> Unit,
    onExportError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val hasSteps = bundle.steps.isNotEmpty()
    val hasLessons = bundle.lessons.isNotEmpty()
    val hasGuidance = bundle.guidanceMessages.isNotEmpty()

    var selectedFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var includeSteps by remember(bundle) { mutableStateOf(hasSteps) }
    var includeLessons by remember(bundle) { mutableStateOf(hasLessons) }
    var includeGuidance by remember(bundle) { mutableStateOf(hasGuidance) }
    var isExporting by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val effectiveOptions = ExportOptions(
        includeSteps = includeSteps && hasSteps,
        includeLessons = includeLessons && hasLessons,
        includeTutorGuidance = includeGuidance && hasGuidance
    )
    val canExport = effectiveOptions.hasAnyEnabled() && !isExporting

    val handleUriResult: (android.net.Uri?, ExportFormat) -> Unit = { uri, format ->
        if (uri != null) {
            isExporting = true
            localError = null
            scope.launch {
                val result = RoadmapExportEngine.writeExportToUri(
                    context = context,
                    uri = uri,
                    bundle = bundle,
                    options = effectiveOptions,
                    format = format
                )
                isExporting = false
                result.onSuccess {
                    onDismiss()
                    onExportComplete("Saved ${format.shortLabel} for offline reference.")
                }.onFailure { err ->
                    val message = err.message ?: "Failed to write ${format.shortLabel} export."
                    localError = message
                    onExportError(message)
                }
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType)
    ) { uri ->
        handleUriResult(uri, ExportFormat.PDF)
    }

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.MARKDOWN.mimeType)
    ) { uri ->
        handleUriResult(uri, ExportFormat.MARKDOWN)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isExporting) onDismiss() },
        sheetState = sheetState,
        modifier = Modifier.testTag("export_roadmap_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export Offline Study Guide",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bundle.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!localError.isNullOrBlank()) {
                ErrorBanner(message = localError!!)
            }

            Text(
                text = "File Format",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FormatOptionCard(
                    title = "PDF Document",
                    subtitle = "Formatted multi-page guide",
                    icon = Icons.Rounded.PictureAsPdf,
                    selected = selectedFormat == ExportFormat.PDF,
                    enabled = !isExporting,
                    onClick = { selectedFormat = ExportFormat.PDF },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_format_pdf")
                )
                FormatOptionCard(
                    title = "Markdown (.md)",
                    subtitle = "Structured offline notes",
                    icon = Icons.Rounded.Code,
                    selected = selectedFormat == ExportFormat.MARKDOWN,
                    enabled = !isExporting,
                    onClick = { selectedFormat = ExportFormat.MARKDOWN },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_format_markdown")
                )
            }

            HorizontalDivider()

            Text(
                text = "Include Sections",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExportSectionToggleRow(
                    label = "Roadmap steps & objectives (${bundle.steps.size})",
                    helper = if (hasSteps) "Chapters, milestones, prerequisites, and progress" else "No roadmap steps yet",
                    checked = includeSteps && hasSteps,
                    enabled = hasSteps && !isExporting,
                    onToggle = { includeSteps = it },
                    testTag = "export_toggle_steps"
                )
                ExportSectionToggleRow(
                    label = "AI lessons & worked examples (${bundle.lessons.size})",
                    helper = if (hasLessons) "Cached and active lesson breakdowns" else "Open a topic lesson to include AI study notes",
                    checked = includeLessons && hasLessons,
                    enabled = hasLessons && !isExporting,
                    onToggle = { includeLessons = it },
                    testTag = "export_toggle_lessons"
                )
                ExportSectionToggleRow(
                    label = "AI coach & tutor guidance (${bundle.guidanceMessages.size})",
                    helper = if (hasGuidance) "Q&A guidance history with your AI tutor" else "No AI tutor conversations recorded yet",
                    checked = includeGuidance && hasGuidance,
                    enabled = hasGuidance && !isExporting,
                    onToggle = { includeGuidance = it },
                    testTag = "export_toggle_guidance"
                )
            }

            if (isExporting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Preparing ${selectedFormat.shortLabel} file...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        localError = null
                        val fileName = RoadmapExportEngine.buildSuggestedFileName(bundle.title, selectedFormat)
                        when (selectedFormat) {
                            ExportFormat.PDF -> savePdfLauncher.launch(fileName)
                            ExportFormat.MARKDOWN -> saveMarkdownLauncher.launch(fileName)
                        }
                    },
                    enabled = canExport,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_save_device_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save to Device")
                }

                OutlinedButton(
                    onClick = {
                        localError = null
                        isExporting = true
                        scope.launch {
                            val result = RoadmapExportEngine.createShareableExportFile(
                                context = context,
                                bundle = bundle,
                                options = effectiveOptions,
                                format = selectedFormat
                            )
                            isExporting = false
                            result.onSuccess { file ->
                                try {
                                    val shareUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = selectedFormat.mimeType
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        putExtra(Intent.EXTRA_SUBJECT, "${bundle.title} (${selectedFormat.shortLabel})")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share ${selectedFormat.shortLabel}")
                                    )
                                    onDismiss()
                                    onExportComplete("Ready to share ${file.name}.")
                                } catch (_: ActivityNotFoundException) {
                                    localError = "No share target available. Use Save to Device instead."
                                } catch (err: Exception) {
                                    localError = err.message ?: "Unable to share exported file."
                                }
                            }.onFailure { err ->
                                val msg = err.message ?: "Failed to generate ${selectedFormat.shortLabel} file."
                                localError = msg
                                onExportError(msg)
                            }
                        }
                    },
                    enabled = canExport,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("export_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun FormatOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 64.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExportSectionToggleRow(
    label: String,
    helper: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) { onToggle(!checked) }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = if (enabled) onToggle else null
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                }
            )
            Text(
                text = helper,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
