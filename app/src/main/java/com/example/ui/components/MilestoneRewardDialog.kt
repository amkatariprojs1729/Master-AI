package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CharacterCast
import com.example.model.MilestoneRewardType
import com.example.viewmodel.MilestoneRewardUiState

@Composable
fun MilestoneRewardDialog(
    streakDays: Long,
    rewardState: MilestoneRewardUiState,
    onClaimReward: (MilestoneRewardType, String) -> Unit,
    onResetReward: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(MilestoneRewardType.MINI_PROJECT) }
    var customAdvancedTopic by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CharacterCast.allCharacters.forEach { charProfile ->
                    CharacterAvatar(character = charProfile, size = 40.dp)
                }
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Day $streakDays Milestone Celebration!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (rewardState) {
                    is MilestoneRewardUiState.Idle,
                    is MilestoneRewardUiState.Error -> {
                        if (rewardState is MilestoneRewardUiState.Error) {
                            ErrorBanner(message = rewardState.message)
                        }
                        Text(
                            text = "Every 7–8 consecutive days unlocks a special coaching squad reward. Pick the reward you want crafted right now:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MilestoneRewardType.entries.forEach { rewardType ->
                            val isSelected = selectedType == rewardType
                            Surface(
                                onClick = { selectedType = rewardType },
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("milestone_type_${rewardType.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (rewardType) {
                                                MilestoneRewardType.MINI_PROJECT -> Icons.Rounded.RocketLaunch
                                                MilestoneRewardType.BOSS_CHALLENGE -> Icons.Rounded.Bolt
                                                MilestoneRewardType.CHEAT_SHEET -> Icons.Rounded.MenuBook
                                                MilestoneRewardType.ADVANCED_DEEP_DIVE -> Icons.Rounded.AutoAwesome
                                            },
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = rewardType.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = rewardType.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (selectedType == MilestoneRewardType.ADVANCED_DEEP_DIVE) {
                            OutlinedTextField(
                                value = customAdvancedTopic,
                                onValueChange = { customAdvancedTopic = it.take(100) },
                                label = { Text("Which advanced topic should we dive into?") },
                                placeholder = { Text("e.g., Endgame opposition, Dynamic programming, Jazz modes") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("milestone_custom_topic_input")
                            )
                        }
                    }

                    is MilestoneRewardUiState.Generating -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Crafting your ${rewardState.rewardType.label}...",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Sage Sol, Pip Spark, Nova Lens & Kael Shield are customizing it to your roadmap.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is MilestoneRewardUiState.Ready -> {
                        val reward = rewardState.reward
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = reward.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = reward.introByCharacter,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        reward.sections.forEachIndexed { idx, section ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "${idx + 1}. $section",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (reward.bonusChallenge.isNotBlank()) {
                            HorizontalDivider()
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Bonus Stretch Goal",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = reward.bonusChallenge,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (rewardState) {
                is MilestoneRewardUiState.Idle,
                is MilestoneRewardUiState.Error -> {
                    Button(
                        onClick = { onClaimReward(selectedType, customAdvancedTopic) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("unlock_milestone_reward_confirm_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unlock Reward")
                    }
                }
                is MilestoneRewardUiState.Generating -> {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
                is MilestoneRewardUiState.Ready -> {
                    Button(
                        onClick = {
                            onResetReward()
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Done")
                    }
                }
            }
        },
        dismissButton = {
            if (rewardState is MilestoneRewardUiState.Ready) {
                TextButton(onClick = onResetReward) {
                    Text("Pick Another")
                }
            } else if (rewardState !is MilestoneRewardUiState.Generating) {
                TextButton(onClick = onDismiss) {
                    Text("Later")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquadKickoffDialog(
    initialStreakDays: Long,
    onConfirmKickoff: (streakDay: Long, subjectOrSkill: String, level: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStreakDay by remember { mutableLongStateOf(initialStreakDays.coerceAtLeast(1L)) }
    var subjectOrSkill by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf("Beginner") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Coaching Squad Kickoff", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CharacterCastGridCard(streakDays = selectedStreakDay)

                Text(
                    text = "1. What subject or skill do you want to master?",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = subjectOrSkill,
                    onValueChange = { subjectOrSkill = it.take(80) },
                    label = { Text("Subject or Skill (optional if path exists)") },
                    placeholder = { Text("e.g., Chess, Linear Algebra, Guitar, Kotlin") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kickoff_subject_input")
                )

                Text(
                    text = "2. What is your current level?",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl },
                            label = { Text(lvl) }
                        )
                    }
                }

                Text(
                    text = "3. What day of your streak are you on?",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1L, 3L, 5L, 7L, 8L).forEach { day ->
                        FilterChip(
                            selected = selectedStreakDay == day,
                            onClick = { selectedStreakDay = day },
                            label = { Text("Day $day") },
                            modifier = Modifier.testTag("kickoff_streak_day_$day")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmKickoff(selectedStreakDay, subjectOrSkill, selectedLevel) },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kickoff_confirm_button")
            ) {
                Text(if (subjectOrSkill.isNotBlank()) "Save & Start Path" else "Lock In Squad")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
