package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.AiProviderConfigStore
import com.example.data.AiProviderFactory
import com.example.data.AiProviderType
import com.example.data.ProviderTestResult
import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.LearnerProfile
import com.example.model.MasteryState
import com.example.model.PrimaryFocus
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MasteryBadge
import com.example.ui.components.PaperCard
import com.example.ui.components.RetentionMeter
import com.example.ui.components.SectionHeader
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressAndProfileScreen(
    profile: LearnerProfile?,
    topicsByJourney: Map<String, List<RoadmapTopic>>,
    attemptsState: UiState<List<AssessmentAttempt>>,
    onUpdateProfile: (String, PrimaryFocus, Int, TeachingMode) -> Unit,
    onSignOut: () -> Unit
) {
    val allTopics = remember(topicsByJourney) { topicsByJourney.values.flatten() }
    val masteredCount = allTopics.count { it.masteryEnum == MasteryState.MASTERED }
    val provisionalCount = allTopics.count { it.masteryEnum == MasteryState.PROVISIONAL_MASTERY }
    val revisionCount = allTopics.count { it.masteryEnum == MasteryState.NEEDS_REVISION }
    val avgRetention = remember(allTopics) {
        val active = allTopics.filter { it.masteryEnum != MasteryState.NOT_STARTED }
        if (active.isEmpty()) 0 else active.map { MasteryEngine.predictRetentionPercent(it) }.average().roundToInt()
    }

    var showEditProfile by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Evidence & Learner Profile",
                    subtitle = "Inspect your mastery evidence, retention health, and stored preferences"
                )
            }

            item {
                PaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName ?: "Learner",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = profile?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { showEditProfile = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit")
                            }
                        }

                        Text(
                            text = "Focus: ${profile?.focusEnum?.label ?: "Both"} • Default Tutor: ${profile?.teachingModeEnum?.shortLabel ?: "Deep"} • Goal: ${profile?.dailyGoalMinutes ?: 45} min/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        RetentionMeter(
                            retentionPercent = avgRetention,
                            label = "Portfolio Retention Health (${allTopics.size} tracked topics)"
                        )

                        val streakSummary = remember(profile) {
                            MasteryEngine.computeDashboardStreakSummary(profile)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPill(label = "Streak", value = "${streakSummary.activeStreakDays}d", modifier = Modifier.weight(1f))
                            StatPill(label = "Mastered", value = "$masteredCount", modifier = Modifier.weight(1f))
                            StatPill(label = "Provisional", value = "$provisionalCount", modifier = Modifier.weight(1f))
                            StatPill(label = "Revision", value = "$revisionCount", modifier = Modifier.weight(1f))
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }

            item {
                AiProviderFactoryCard()
            }

            item {
                SectionHeader(
                    title = "Assessment Evidence Log",
                    subtitle = "Diagnostics, mastery checks, retention drills, and timed mocks"
                )
            }

            when (attemptsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorBanner(message = attemptsState.message) }
                }
                is UiState.Success -> {
                    val attempts = attemptsState.data
                    if (attempts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Assessment,
                                title = "No assessment evidence yet",
                                subtitle = "Complete a mastery check or timed mock exam to record accuracy, hint usage, and misconception diagnostics."
                            )
                        }
                    } else {
                        items(attempts, key = { it.id }) { attempt ->
                            AttemptEvidenceCard(attempt = attempt)
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile && profile != null) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfile = false },
            onSave = { name, focus, goal, mode ->
                onUpdateProfile(name, focus, goal, mode)
                showEditProfile = false
            }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttemptEvidenceCard(attempt: AssessmentAttempt) {
    val dateLabel = remember(attempt.createdAt) {
        attempt.createdAt?.toDate()?.let {
            SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(it)
        } ?: "Just now"
    }
    PaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = attempt.assessmentTypeEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${attempt.topicTitle} (${attempt.journeyTitle})",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Accuracy ${attempt.accuracyPercent}% • Score ${String.format("%.1f", attempt.score)}/${attempt.maxScore.toInt()} • Hints: ${attempt.hintsUsed} • ${attempt.timeSpentSeconds}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (attempt.feedbackSummary.isNotBlank()) {
                Text(
                    text = attempt.feedbackSummary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (attempt.misconceptions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    attempt.misconceptions.take(4).forEach { tag ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: LearnerProfile,
    onDismiss: () -> Unit,
    onSave: (String, PrimaryFocus, Int, TeachingMode) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var focus by remember { mutableStateOf(profile.focusEnum) }
    var goal by remember { mutableIntStateOf(profile.dailyGoalMinutes.toInt().coerceIn(15, 180)) }
    var mode by remember { mutableStateOf(profile.teachingModeEnum) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Learner Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Focus", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrimaryFocus.entries.forEach { f ->
                        FilterChip(
                            selected = focus == f,
                            onClick = { focus = f },
                            label = { Text(f.label) }
                        )
                    }
                }
                Text("Daily Target: $goal min", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = goal.toFloat(),
                    onValueChange = { goal = (it / 5f).roundToInt() * 5 },
                    valueRange = 15f..180f
                )
                Text("Default Tutor Mode", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TeachingMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.shortLabel) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, focus, goal, mode) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiProviderFactoryCard() {
    val config by AiProviderConfigStore.configFlow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var fastApiUrlDraft by remember(config.fastApiBaseUrl) { mutableStateOf(config.fastApiBaseUrl) }
    var openAiKeyDraft by remember(config.openAiApiKey) { mutableStateOf(config.openAiApiKey) }
    var revealOpenAiKey by remember { mutableStateOf(false) }
    var testResult by remember(config.providerType) { mutableStateOf<ProviderTestResult>(ProviderTestResult.Idle) }

    LaunchedEffect(config.fastApiBaseUrl) {
        if (fastApiUrlDraft != config.fastApiBaseUrl) {
            fastApiUrlDraft = config.fastApiBaseUrl
        }
    }

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_provider_factory_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hub,
                        contentDescription = "AI Provider Factory",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "AI Provider Factory & Engines",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Active: ${config.providerType.label} (${config.providerType.badge})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Breakdown Engine",
                    "Teaching Engine",
                    "Assessment Engine",
                    "Mastery Engine"
                ).forEach { engine ->
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = engine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "Select AI Provider Backend",
                style = MaterialTheme.typography.labelMedium
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiProviderType.entries.forEach { type ->
                    FilterChip(
                        selected = config.providerType == type,
                        onClick = {
                            AiProviderConfigStore.updateConfig { it.copy(providerType = type) }
                        },
                        label = { Text(type.label) },
                        modifier = Modifier.testTag("provider_chip_${type.id}")
                    )
                }
            }

            Text(
                text = config.providerType.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            when (config.providerType) {
                AiProviderType.GEMINI_FIREBASE -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Firebase AI Logic Active",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Primary: gemini-4-hydrogen • Transient Failover: gemini-3.5-flash-lite • Verified via App Check (no user API key needed).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                AiProviderType.OPENAI -> {
                    Text(
                        text = "OpenAI Model",
                        style = MaterialTheme.typography.labelMedium
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProviderFactory.supportedOpenAiModels.forEach { modelName ->
                            FilterChip(
                                selected = config.openAiModel == modelName,
                                onClick = {
                                    AiProviderConfigStore.updateConfig { it.copy(openAiModel = modelName) }
                                },
                                label = { Text(modelName) },
                                modifier = Modifier.testTag("openai_model_chip_$modelName")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = openAiKeyDraft,
                        onValueChange = { openAiKeyDraft = it.trim().take(200) },
                        label = { Text("OpenAI API Key (Device-Local Only)") },
                        placeholder = { Text("sk-...") },
                        singleLine = true,
                        visualTransformation = if (revealOpenAiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { revealOpenAiKey = !revealOpenAiKey }) {
                                Icon(
                                    imageVector = if (revealOpenAiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (revealOpenAiKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("openai_api_key_input")
                    )

                    Text(
                        text = "Stored strictly on-device in private Preferences DataStore. Never synced to Firestore.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                AiProviderConfigStore.updateConfig { it.copy(openAiApiKey = openAiKeyDraft.trim()) }
                                testResult = ProviderTestResult.Testing
                                scope.launch {
                                    testResult = AiProviderFactory.testOpenAiConnection(
                                        rawKey = openAiKeyDraft,
                                        model = config.openAiModel
                                    )
                                }
                            },
                            enabled = testResult !is ProviderTestResult.Testing && openAiKeyDraft.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("openai_test_button")
                        ) {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & Test Key")
                        }
                        if (config.openAiApiKey.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    openAiKeyDraft = ""
                                    AiProviderConfigStore.clearOpenAiKey()
                                    testResult = ProviderTestResult.Idle
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("openai_clear_button")
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fallback to Gemini on error", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Automatically retry with Firebase Gemini if OpenAI rejects or times out",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.fallbackToGeminiOnError,
                            onCheckedChange = { enabled ->
                                AiProviderConfigStore.updateConfig { it.copy(fallbackToGeminiOnError = enabled) }
                            },
                            modifier = Modifier.testTag("provider_fallback_switch")
                        )
                    }
                }

                AiProviderType.FASTAPI_BACKEND -> {
                    OutlinedTextField(
                        value = fastApiUrlDraft,
                        onValueChange = { fastApiUrlDraft = it.take(240) },
                        label = { Text("FastAPI Server Base URL") },
                        placeholder = { Text("http://10.0.2.2:8001") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fastapi_url_input")
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = fastApiUrlDraft == AiProviderFactory.DEFAULT_FASTAPI_URL,
                            onClick = {
                                fastApiUrlDraft = AiProviderFactory.DEFAULT_FASTAPI_URL
                                AiProviderConfigStore.updateConfig {
                                    it.copy(fastApiBaseUrl = AiProviderFactory.DEFAULT_FASTAPI_URL)
                                }
                            },
                            label = { Text("Emulator (10.0.2.2:8001)") },
                            modifier = Modifier.testTag("fastapi_preset_emulator")
                        )
                        FilterChip(
                            selected = fastApiUrlDraft == AiProviderFactory.LOCALHOST_FASTAPI_URL,
                            onClick = {
                                fastApiUrlDraft = AiProviderFactory.LOCALHOST_FASTAPI_URL
                                AiProviderConfigStore.updateConfig {
                                    it.copy(fastApiBaseUrl = AiProviderFactory.LOCALHOST_FASTAPI_URL)
                                }
                            },
                            label = { Text("Localhost (:8001)") },
                            modifier = Modifier.testTag("fastapi_preset_localhost")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val sanitized = AiProviderFactory.sanitizeFastApiBaseUrl(fastApiUrlDraft)
                                if (sanitized.isFailure) {
                                    testResult = ProviderTestResult.Error(
                                        sanitized.exceptionOrNull()?.message ?: "Invalid FastAPI URL."
                                    )
                                } else {
                                    val clean = sanitized.getOrThrow()
                                    fastApiUrlDraft = clean
                                    AiProviderConfigStore.updateConfig { it.copy(fastApiBaseUrl = clean) }
                                    testResult = ProviderTestResult.Testing
                                    scope.launch {
                                        testResult = AiProviderFactory.checkFastApiHealth(clean)
                                    }
                                }
                            },
                            enabled = testResult !is ProviderTestResult.Testing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fastapi_ping_button")
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & Ping /health")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fallback to Gemini if unreachable", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Use Firebase Gemini if localhost/FastAPI backend is offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.fallbackToGeminiOnError,
                            onCheckedChange = { enabled ->
                                AiProviderConfigStore.updateConfig { it.copy(fallbackToGeminiOnError = enabled) }
                            },
                            modifier = Modifier.testTag("provider_fallback_switch")
                        )
                    }
                }
            }

            when (val res = testResult) {
                is ProviderTestResult.Idle -> Unit
                is ProviderTestResult.Testing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Testing connection...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is ProviderTestResult.Success -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("provider_test_success")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${res.message} (${res.latencyMs}ms)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                is ProviderTestResult.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("provider_test_error")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = res.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

