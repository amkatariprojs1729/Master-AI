package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CharacterCast
import com.example.model.CoachCharacterProfile
import com.example.model.CuratedVideoResource

@Composable
fun CharacterAvatar(
    character: CoachCharacterProfile,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = character.avatarRes),
        contentDescription = "${character.name}, ${character.roleTitle}",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape)
    )
}

@Composable
fun CharacterReactionBanner(
    character: CoachCharacterProfile,
    message: String,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CharacterAvatar(character = character, size = 50.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${character.emojiBadge} ${character.name}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badgeText ?: character.roleTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CharacterCastGridCard(
    streakDays: Long,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("character_cast_intro_card"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Your Interactive Coaching Squad",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Day $streakDays Streak",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            CharacterCast.allCharacters.forEach { charProfile ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CharacterAvatar(character = charProfile, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${charProfile.emojiBadge} ${charProfile.name} • ${charProfile.roleTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = charProfile.introLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Focus Rules: Study, quiz, and exam sessions run as Focus Blocks with optional Screen Pinning and distraction detection. Leaving early triggers Kael Shield to protect your streak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusLockStatusBar(
    isFocusLocked: Boolean,
    isScreenPinned: Boolean,
    distractionCount: Int,
    onToggleFocusLock: (Boolean) -> Unit,
    onRequestScreenPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("focus_lock_status_bar"),
        color = if (isFocusLocked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (isFocusLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.small
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    CharacterAvatar(character = CharacterCast.focusWardenKael, size = 30.dp)
                    Column {
                        Text(
                            text = when {
                                isScreenPinned -> "Focus Lock Active (Screen Pinned)"
                                isFocusLocked -> "Focus Block Active (Anti-Distraction On)"
                                else -> "Focus Lock Ready"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (distractionCount == 0) {
                                "Integrity: Clean session • No app switches"
                            } else {
                                "Integrity: $distractionCount distraction flag(s) logged"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (distractionCount == 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
                FilterChip(
                    selected = isFocusLocked,
                    onClick = { onToggleFocusLock(!isFocusLocked) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isFocusLocked) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (isFocusLocked) "Locked" else "Lock") },
                    modifier = Modifier.testTag("toggle_focus_lock_chip")
                )
            }
            if (isFocusLocked && !isScreenPinned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tip: Pin app screen to prevent switching to other windows.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onRequestScreenPin,
                        modifier = Modifier.testTag("pin_screen_button")
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pin Screen")
                    }
                }
            }
        }
    }
}

@Composable
fun FocusWardenAlertDialog(
    title: String,
    message: String,
    isDistractionFlag: Boolean,
    onStayLockedIn: () -> Unit,
    onPinScreen: () -> Unit,
    onAllowExit: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onStayLockedIn,
        icon = {
            CharacterAvatar(character = CharacterCast.focusWardenKael, size = 56.dp)
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kael Shield • Focus Warden",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = onStayLockedIn,
                modifier = Modifier.testTag("warden_stay_locked_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Stay Locked In")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isDistractionFlag) {
                    OutlinedButton(onClick = onPinScreen) {
                        Text("Pin App")
                    }
                }
                if (onAllowExit != null) {
                    TextButton(onClick = onAllowExit) {
                        Text("Leave Session")
                    }
                }
            }
        }
    )
}

@Composable
fun CuratedVideosSection(
    heading: String,
    videos: List<CuratedVideoResource>,
    modifier: Modifier = Modifier,
    activeVideoTitle: String? = null,
    onWatchInApp: ((CuratedVideoResource) -> Unit)? = null
) {
    if (videos.isEmpty()) return
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        videos.forEachIndexed { idx, video ->
            val isCurrentlyPlaying = !activeVideoTitle.isNullOrBlank() && activeVideoTitle == video.title
            val safeUrl = rememberSafeVideoUrl(video.searchQueryOrUrl, video.title, video.channelOrSource)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isCurrentlyPlaying) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else if (video.isRemedial) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isCurrentlyPlaying) 1.5.dp else 1.dp,
                    color = if (isCurrentlyPlaying) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = video.channelOrSource,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (onWatchInApp != null) {
                            Button(
                                onClick = { onWatchInApp(video) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("watch_video_in_app_$idx")
                            ) {
                                Text(if (isCurrentlyPlaying) "Playing" else "Play")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        uriHandler.openUri(safeUrl)
                                    } catch (_: Exception) {
                                        // Safe no-op if no browser installed
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Watch")
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open video resource",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    if (video.watchForNote.isNotBlank()) {
                        Text(
                            text = "Watch for: ${video.watchForNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun rememberSafeVideoUrl(raw: String, title: String, channel: String): String {
    val trimmed = raw.trim()
    if (trimmed.startsWith("https://www.youtube.com/", ignoreCase = true) ||
        trimmed.startsWith("https://youtu.be/", ignoreCase = true) ||
        trimmed.startsWith("https://www.khanacademy.org/", ignoreCase = true) ||
        trimmed.startsWith("https://ocw.mit.edu/", ignoreCase = true)
    ) {
        return trimmed
    }
    val query = trimmed.ifBlank { "$title $channel" }
    return "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
}

@Composable
fun StreakMilestoneUnlockCard(
    streakDays: Long,
    onOpenRewardChooser: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_unlock_banner"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CharacterAvatar(character = CharacterCast.quizMasterPip, size = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$streakDays-Day Streak Milestone!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = "The squad prepared a milestone reward: Mini-Project, Boss Challenge, Cheat Sheet, or Deep Dive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Button(
                onClick = onOpenRewardChooser,
                modifier = Modifier
                    .height(44.dp)
                    .testTag("open_milestone_reward_button")
            ) {
                Text("Claim")
            }
        }
    }
}
