package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.RoadmapExportEngine
import com.example.model.GeneratedRoadmap
import com.example.model.GeneratedTopicSpec
import com.example.viewmodel.SubjectRoadmapGeneratorViewModel
import com.example.viewmodel.SubjectRoadmapUiState

/**
 * Generates and displays a structured, step-by-step learning roadmap for [subjectName]
 * using the Firebase AI Logic Gemini SDK (`MasterAiEngine`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectRoadmapGenerator(
    subjectName: String,
    modifier: Modifier = Modifier,
    initialLevel: String = "Beginner",
    autoGenerate: Boolean = true,
    isSaving: Boolean = false,
    onSaveRoadmap: ((subjectName: String, level: String, roadmap: GeneratedRoadmap) -> Unit)? = null,
    viewModel: SubjectRoadmapGeneratorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedLevel by rememberSaveable(subjectName) { mutableStateOf(initialLevel) }

    LaunchedEffect(subjectName, autoGenerate) {
        if (autoGenerate && subjectName.isNotBlank()) {
            viewModel.generateRoadmap(
                subjectName = subjectName,
                level = selectedLevel
            )
        }
    }

    PaperCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("subject_roadmap_generator_card"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Gemini AI Roadmap Generator",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (subjectName.isNotBlank()) {
                                "${subjectName.trim()} Mastery Roadmap"
                            } else {
                                "Gemini Subject Roadmap"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Structured step-by-step path powered by Gemini AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                AiDisclaimerBadge("Gemini SDK")
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Absolute Zero", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        enabled = uiState !is SubjectRoadmapUiState.Loading,
                        onClick = {
                            selectedLevel = lvl
                            if (subjectName.isNotBlank()) {
                                viewModel.generateRoadmap(
                                    subjectName = subjectName,
                                    level = lvl,
                                    forceRefresh = true
                                )
                            }
                        },
                        label = { Text(lvl) },
                        modifier = Modifier.testTag("roadmap_gen_level_${lvl.lowercase().replace(" ", "_")}")
                    )
                }
            }

            when (val state = uiState) {
                is SubjectRoadmapUiState.Idle -> {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Ready to map \"$subjectName\"",
                        subtitle = "Generate a dependency-ordered, step-by-step curriculum with chapters, objectives, and time estimates.",
                        action = {
                            Button(
                                enabled = subjectName.isNotBlank(),
                                onClick = {
                                    viewModel.generateRoadmap(
                                        subjectName = subjectName,
                                        level = selectedLevel,
                                        forceRefresh = true
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("roadmap_gen_start_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate Roadmap")
                            }
                        }
                    )
                }

                is SubjectRoadmapUiState.Loading -> {
                    PaperCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roadmap_gen_loading"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Designing roadmap for ${state.subjectName}...",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Sequencing chapters, prerequisites, and learning objectives via Gemini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is SubjectRoadmapUiState.Error -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("roadmap_gen_error")
                    ) {
                        ErrorBanner(message = state.message)
                        OutlinedButton(
                            enabled = subjectName.isNotBlank(),
                            onClick = {
                                viewModel.generateRoadmap(
                                    subjectName = subjectName,
                                    level = selectedLevel,
                                    forceRefresh = true
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("roadmap_gen_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Try Again")
                        }
                    }
                }

                is SubjectRoadmapUiState.Success -> {
                    GeneratedRoadmapBody(
                        subjectName = state.subjectName,
                        level = state.level,
                        roadmap = state.roadmap,
                        isSaving = isSaving,
                        onRegenerate = {
                            viewModel.generateRoadmap(
                                subjectName = state.subjectName,
                                level = selectedLevel,
                                forceRefresh = true
                            )
                        },
                        onSaveRoadmap = onSaveRoadmap
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeneratedRoadmapBody(
    subjectName: String,
    level: String,
    roadmap: GeneratedRoadmap,
    isSaving: Boolean,
    onRegenerate: () -> Unit,
    onSaveRoadmap: ((subjectName: String, level: String, roadmap: GeneratedRoadmap) -> Unit)?
) {
    val totalMinutes = remember(roadmap.topics) {
        roadmap.topics.sumOf { it.estimatedMinutes }
    }
    val groupedChapters = remember(roadmap.topics) {
        roadmap.topics.withIndex().groupBy { (_, spec) ->
            spec.chapterIndex to spec.chapterTitle.ifBlank { "Chapter ${spec.chapterIndex + 1}" }
        }
    }
    var expandedStepIndex by remember(roadmap) { mutableStateOf<Int?>(0) }
    var showExportSheet by remember(roadmap) { mutableStateOf(false) }
    var exportNotice by remember(roadmap) { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("roadmap_gen_success_body")
    ) {
        PaperCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = roadmap.journeyTitle.ifBlank { "$subjectName Roadmap" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (roadmap.goalSummary.isNotBlank()) {
                    Text(
                        text = roadmap.goalSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${roadmap.topics.size} steps • ${groupedChapters.size} chapters",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "~$totalMinutes min total • $level",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        groupedChapters.forEach { (chapterKey, indexedTopics) ->
            Text(
                text = "CHAPTER ${chapterKey.first + 1} • ${chapterKey.second.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                indexedTopics.forEachIndexed { localIdx, indexedSpec ->
                    val globalIdx = indexedSpec.index
                    val spec = indexedSpec.value
                    GeneratedStepNode(
                        stepNumber = globalIdx + 1,
                        spec = spec,
                        isExpanded = expandedStepIndex == globalIdx,
                        showTopConnector = localIdx > 0,
                        showBottomConnector = localIdx < indexedTopics.lastIndex,
                        onToggleExpand = {
                            expandedStepIndex = if (expandedStepIndex == globalIdx) null else globalIdx
                        }
                    )
                }
            }
        }

        if (!exportNotice.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = exportNotice!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onSaveRoadmap != null) {
                Button(
                    onClick = { onSaveRoadmap(subjectName, level, roadmap) },
                    enabled = !isSaving,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("roadmap_gen_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Saving...")
                    } else {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save to Roadmaps")
                    }
                }
            }
            OutlinedButton(
                onClick = { showExportSheet = true },
                enabled = !isSaving,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("roadmap_gen_export_button")
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export")
            }
            OutlinedButton(
                onClick = onRegenerate,
                enabled = !isSaving,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("roadmap_gen_regenerate_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Regenerate")
            }
        }
    }

    if (showExportSheet) {
        val exportBundle = remember(subjectName, level, roadmap) {
            RoadmapExportEngine.fromGeneratedRoadmap(
                subjectName = subjectName,
                level = level,
                roadmap = roadmap
            )
        }
        RoadmapExportSheet(
            bundle = exportBundle,
            onDismiss = { showExportSheet = false },
            onExportComplete = { message -> exportNotice = message },
            onExportError = { message -> exportNotice = message }
        )
    }
}

@Composable
private fun GeneratedStepNode(
    stepNumber: Int,
    spec: GeneratedTopicSpec,
    isExpanded: Boolean,
    showTopConnector: Boolean,
    showBottomConnector: Boolean,
    onToggleExpand: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(40.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(14.dp)
                    .background(
                        if (showTopConnector) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            MaterialTheme.colorScheme.background.copy(alpha = 0f)
                        }
                    )
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .weight(1f)
                    .background(
                        if (showBottomConnector) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            MaterialTheme.colorScheme.background.copy(alpha = 0f)
                        }
                    )
            )
        }

        Spacer(Modifier.width(6.dp))

        PaperCard(
            onClick = onToggleExpand,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .testTag("generated_step_card_$stepNumber"),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "STEP ${stepNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MasteryBadge(state = spec.initialMasteryState)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${spec.estimatedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse step" else "Expand step",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                if (spec.summary.isNotBlank()) {
                    Text(
                        text = spec.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (isExpanded) 8 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (spec.prerequisiteTitles.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Prereqs: ${spec.prerequisiteTitles.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = if (isExpanded) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AnimatedVisibility(visible = isExpanded && spec.objectives.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        HorizontalDivider()
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Mastery Objectives",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        spec.objectives.forEach { obj ->
                            Text(
                                text = "• $obj",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
