package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.model.LearningJourney
import com.example.model.SkillCatalog
import com.example.model.SkillCategory
import com.example.model.SkillTemplate
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PaperCard
import com.example.viewmodel.JourneyCreationState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkillCatalogScreen(
    initialCategory: SkillCategory?,
    journeysState: UiState<List<LearningJourney>>,
    creationState: JourneyCreationState,
    onBack: () -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onStartSkillPath: (
        skill: SkillTemplate,
        selectedVariant: String?,
        level: String,
        customizeWithAi: Boolean
    ) -> Unit,
    onResetCreation: () -> Unit
) {
    var selectedCategoryId by rememberSaveable(initialCategory?.id) {
        mutableStateOf(initialCategory?.id)
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var startingLevel by rememberSaveable { mutableStateOf("Beginner") }

    val selectedCategory = SkillCategory.fromId(selectedCategoryId)
    val filteredSkills = remember(searchQuery, selectedCategory) {
        SkillCatalog.searchSkills(searchQuery, selectedCategory)
    }
    val existingJourneys = (journeysState as? UiState.Success)?.data.orEmpty()
    val isBusy = creationState is JourneyCreationState.GeneratingRoadmap
    val focusManager = LocalFocusManager.current

    LaunchedEffect(creationState) {
        if (creationState is JourneyCreationState.Created) {
            val id = creationState.journeyId
            onResetCreation()
            onOpenWorkspace(id)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("skill_catalog_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Skill Mastery Library",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${SkillCatalog.allSkills.size} structured skill paths • Milestones & routines",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isBusy) {
                    item(key = "creating_banner") {
                        PaperCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Building your skill mastery roadmap & saving to Firestore...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (creationState is JourneyCreationState.Error) {
                    item(key = "creation_error") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ErrorBanner(message = creationState.message)
                            TextButton(onClick = onResetCreation) {
                                Text("Dismiss")
                            }
                        }
                    }
                }

                item(key = "skill_search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(80) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skill_catalog_search_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = {
                            Text(
                                text = "Search chess, Python, drawing, yoga, public speaking...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search skills",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("skill_catalog_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }

                item(key = "skill_category_filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text("All (${SkillCatalog.allSkills.size})") },
                                modifier = Modifier.testTag("skill_cat_all")
                            )
                        }
                        items(SkillCategory.entries, key = { it.id }) { category ->
                            val count = SkillCatalog.skillsForCategory(category).size
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    selectedCategoryId = if (selectedCategory == category) null else category.id
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("${category.label} ($count)") },
                                modifier = Modifier.testTag("skill_cat_${category.id}")
                            )
                        }
                    }
                }

                item(key = "starting_level_selector") {
                    PaperCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Starting Experience Level",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = when (startingLevel) {
                                    "Intermediate" -> "Marks Beginner milestones as Provisional Mastery and unlocks Intermediate practice."
                                    "Advanced" -> "Marks Beginner milestones Mastered and unlocks Advanced mastery drills."
                                    else -> "Starts cleanly from Beginner milestones with full foundational drills."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Absolute Zero", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                                    FilterChip(
                                        selected = startingLevel == lvl,
                                        onClick = { startingLevel = lvl },
                                        label = { Text(lvl) },
                                        modifier = Modifier.testTag("skill_level_${lvl.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "results_summary") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedCategory?.label ?: "All Skill Categories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${filteredSkills.size} skill(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (filteredSkills.isEmpty()) {
                    item(key = "empty_skills_search") {
                        EmptyStateCard(
                            icon = Icons.Rounded.SearchOff,
                            title = "No matching skills",
                            subtitle = "No curated skill matched \"$searchQuery\". Try another keyword or switch category filters.",
                            action = {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategoryId = null
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Reset Filters")
                                }
                            }
                        )
                    }
                } else {
                    items(filteredSkills, key = { it.id }) { skill ->
                        SkillCatalogCard(
                            skill = skill,
                            existingJourneys = existingJourneys,
                            isBusy = isBusy,
                            onStartCurated = { variant ->
                                onStartSkillPath(skill, variant, startingLevel, false)
                            },
                            onCustomizeWithAi = { variant ->
                                onStartSkillPath(skill, variant, startingLevel, true)
                            },
                            onOpenExisting = onOpenWorkspace
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillCatalogCard(
    skill: SkillTemplate,
    existingJourneys: List<LearningJourney>,
    isBusy: Boolean,
    onStartCurated: (selectedVariant: String?) -> Unit,
    onCustomizeWithAi: (selectedVariant: String?) -> Unit,
    onOpenExisting: (String) -> Unit
) {
    var selectedVariant by rememberSaveable(skill.id) {
        mutableStateOf(skill.variants.firstOrNull())
    }
    var expanded by rememberSaveable(skill.id) { mutableStateOf(false) }

    val matchingJourney = remember(existingJourneys, skill.id, selectedVariant) {
        if (skill.variants.isNotEmpty() && !selectedVariant.isNullOrBlank()) {
            existingJourneys.firstOrNull { j ->
                j.subjectOrExam.contains(selectedVariant!!, ignoreCase = true) ||
                    j.title.contains(selectedVariant!!, ignoreCase = true)
            }
        } else {
            existingJourneys.firstOrNull { j ->
                SkillCatalog.findSkillForJourney(j)?.id == skill.id
            }
        }
    }

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skill_card_${skill.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = categoryIcon(skill.category),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = skill.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Text(
                    text = "${skill.totalMilestones} milestones • ${skill.practiceRoutines.size} routines",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = skill.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = skill.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (skill.variants.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = skill.variantLabel.ifBlank { "Choose Focus Track" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        skill.variants.forEach { variant ->
                            FilterChip(
                                selected = selectedVariant == variant,
                                onClick = { selectedVariant = variant },
                                label = { Text(variant) },
                                modifier = Modifier.testTag(
                                    "skill_variant_${skill.id}_${variant.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                )
                            )
                        }
                    }
                }
            }

            if (matchingJourney != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Active: ${matchingJourney.masteryPercent}% mastered",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { onOpenExisting(matchingJourney.id) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Resume")
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("skill_preview_toggle_${skill.id}")
            ) {
                Text(
                    text = if (expanded) {
                        "Hide Beginner -> Advanced Milestones & Routines"
                    } else {
                        "Preview Beginner -> Advanced Milestones & Routines"
                    },
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse preview" else "Expand preview"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()
                    MilestoneStagePreview(
                        stageTitle = "Beginner Milestones",
                        titles = skill.beginnerMilestones.map { it.title }
                    )
                    MilestoneStagePreview(
                        stageTitle = "Intermediate Milestones",
                        titles = skill.intermediateMilestones.map { it.title }
                    )
                    MilestoneStagePreview(
                        stageTitle = "Advanced Milestones",
                        titles = skill.advancedMilestones.map { it.title }
                    )
                    HorizontalDivider()
                    Text(
                        text = "Included Practice Routines",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    skill.practiceRoutines.forEach { routine ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${routine.title} (${routine.cadence})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${routine.focusStage} • ${routine.targetOutcome}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    enabled = !isBusy,
                    onClick = { onStartCurated(selectedVariant) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("skill_start_${skill.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (matchingJourney != null) "Start Fresh" else "Start Path",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = { onCustomizeWithAi(selectedVariant) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skill_ai_${skill.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("AI Custom", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MilestoneStagePreview(
    stageTitle: String,
    titles: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = stageTitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        titles.forEachIndexed { idx, title ->
            Text(
                text = "${idx + 1}. $title",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

fun categoryIcon(category: SkillCategory): ImageVector = when (category) {
    SkillCategory.MIND_STRATEGY -> Icons.Rounded.Psychology
    SkillCategory.CREATIVE_EXPRESSION -> Icons.Rounded.Palette
    SkillCategory.COMMUNICATION_CAREER -> Icons.Rounded.RecordVoiceOver
    SkillCategory.HANDS_ON_LIFESTYLE -> Icons.Rounded.Code
}
