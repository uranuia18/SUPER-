package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChallengeMode
import com.example.data.model.ChallengePlayerState
import com.example.data.model.ChallengeRoom
import com.example.data.model.ChallengeStatus
import com.example.ui.i18n.ChallengeStrings
import kotlinx.coroutines.delay

@Composable
fun CreateChallengeDialog(
    defaultLevel: CefrLevel,
    strings: ChallengeStrings,
    onDismiss: () -> Unit,
    onCreate: (title: String, mode: ChallengeMode, level: CefrLevel, count: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(ChallengeMode.MIXED_BLITZ) }
    var selectedLevel by remember { mutableStateOf(defaultLevel) }
    var selectedCount by remember { mutableIntStateOf(8) }
    val countOptions = listOf(5, 8, 10)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.createDialogTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(strings.challengeTitleHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_challenge_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = strings.pickModeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChallengeMode.entries.forEach { mode ->
                        val active = mode == selectedMode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("create_mode_${mode.name.lowercase()}")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMode = mode },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                if (active) 1.5.dp else 1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = mode.titleFor(strings.language),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = mode.descFor(strings.language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pickRoundsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        countOptions.forEach { count ->
                            val selected = selectedCount == count
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_rounds_$count")
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedCount = count },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = count.toString(),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CefrLevel.entries.forEach { level ->
                        val active = level == selectedLevel
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedLevel = level },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) level.accentColor else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = level.code,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, selectedMode, selectedLevel, selectedCount) },
                modifier = Modifier.testTag("confirm_create_challenge_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.createAndGetCode)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@Composable
fun EditNicknameDialog(
    initialName: String,
    strings: ChallengeStrings,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editNameTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(60) },
                label = { Text(strings.nicknameHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nickname_input"),
                shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                enabled = text.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_nickname_btn")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@Composable
fun ChallengeRoomLobbyView(
    room: ChallengeRoom,
    currentUid: String,
    strings: ChallengeStrings,
    onStartPlaying: () -> Unit,
    onRematch: () -> Unit,
    onCloseRoom: () -> Unit,
    onDeleteRoom: () -> Unit,
    onCopied: (String) -> Unit,
    onBackToArena: () -> Unit
) {
    val context = LocalContext.current
    val isHost = room.hostUid == currentUid
    val myState = room.playerStates[currentUid]
    val leaderboard = room.leaderboard()
    val status = room.parsedStatus

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // German flag accent room code hero card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF141413), Color(0xFF3E1212), Color(0xFFC81E1E))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${room.parsedMode.titleFor(strings.language)} · ${room.parsedLevel.code} · ${room.questions.size} Q",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when (status) {
                                ChallengeStatus.ACTIVE -> Color(0xFFFFCE00)
                                ChallengeStatus.WAITING -> Color.White.copy(alpha = 0.2f)
                                ChallengeStatus.CLOSED -> Color(0xFF555555)
                            }
                        ) {
                            Text(
                                text = when (status) {
                                    ChallengeStatus.WAITING -> strings.statusWaiting
                                    ChallengeStatus.ACTIVE -> strings.statusActive
                                    ChallengeStatus.CLOSED -> strings.statusClosed
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (status == ChallengeStatus.ACTIVE) Color(0xFF141413) else Color.White
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color(0xFFFFCE00).copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.roomCodeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                color = Color(0xFFFFCE00)
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = room.id,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 4.sp
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.testTag("room_code_display")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("SUPER Room Code", room.id))
                                onCopied(strings.codeCopiedToast)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_room_code_btn"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.copyCodeBtn)
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, strings.shareMessage(room.title, room.id))
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.shareInviteBtn))
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("share_room_invite_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFCE00),
                                contentColor = Color(0xFF141413)
                            )
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.shareInviteBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Action CTA
        when {
            status == ChallengeStatus.CLOSED -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = strings.roomClosedNotice,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            myState?.completed == true -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = strings.alreadyCompletedHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
            else -> {
                Button(
                    onClick = onStartPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_challenge_match_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.startMatchBtn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Live Leaderboard
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.liveStandingsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = strings.playersCount(leaderboard.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            leaderboard.forEachIndexed { index, player ->
                LeaderboardPlayerRow(
                    rank = index + 1,
                    player = player,
                    totalQuestions = room.questions.size.coerceAtLeast(1),
                    isCurrentUser = player.uid == currentUid,
                    isHost = player.uid == room.hostUid,
                    strings = strings
                )
            }
        }

        // Rematch + Back
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRematch,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rematch_challenge_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.rematchBtn, maxLines = 1)
            }
            OutlinedButton(
                onClick = onBackToArena,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.backToLobbyBtn, maxLines = 1)
            }
        }

        // Host controls
        if (isHost) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (status != ChallengeStatus.CLOSED) {
                    TextButton(
                        onClick = onCloseRoom,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("close_room_btn")
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.closeRoomBtn)
                    }
                }
                TextButton(
                    onClick = onDeleteRoom,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("delete_room_btn"),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.deleteRoomBtn)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardPlayerRow(
    rank: Int,
    player: ChallengePlayerState,
    totalQuestions: Int,
    isCurrentUser: Boolean,
    isHost: Boolean,
    strings: ChallengeStrings
) {
    val rankColor = when (rank) {
        1 -> Color(0xFFD99B00)
        2 -> Color(0xFF7B8794)
        3 -> Color(0xFFA0522D)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            if (rank == 1 && player.score > 0) 1.5.dp else 1.dp,
            if (rank == 1 && player.score > 0) Color(0xFFD99B00) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = rankColor.copy(alpha = 0.16f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (rank == 1 && player.score > 0) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = rankColor, modifier = Modifier.size(20.dp))
                        } else {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = rankColor
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCurrentUser) {
                            SmallTag(strings.youBadge, MaterialTheme.colorScheme.primary, Color.White)
                        }
                        if (isHost) {
                            SmallTag(strings.hostBadge, Color(0xFF141413), Color(0xFFFFCE00))
                        }
                    }
                    Text(
                        text = "${player.answeredCount}/$totalQuestions · ${if (player.completed) strings.doneBadge else strings.playingBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${player.score}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (player.bestStreak >= 2) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${player.bestStreak}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { (player.answeredCount.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (player.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}

@Composable
private fun SmallTag(label: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(5.dp), color = bg) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = fg
        )
    }
}

@Composable
fun ChallengePlaySessionView(
    room: ChallengeRoom,
    currentUid: String,
    strings: ChallengeStrings,
    onSpeakGerman: (String) -> Unit,
    onSubmitProgress: (score: Long, correct: Long, answered: Long, streak: Long, bestStreak: Long, completed: Boolean) -> Unit,
    onFinishToLobby: () -> Unit
) {
    val questions = room.questions
    val startingState = room.playerStates[currentUid]
    var currentIndex by remember(room.id) {
        mutableIntStateOf((startingState?.answeredCount?.toInt() ?: 0).coerceIn(0, (questions.size - 1).coerceAtLeast(0)))
    }
    var score by remember(room.id) { mutableLongStateOf(startingState?.score ?: 0L) }
    var correctCount by remember(room.id) { mutableLongStateOf(startingState?.correctCount ?: 0L) }
    var streak by remember(room.id) { mutableLongStateOf(startingState?.streak ?: 0L) }
    var bestStreak by remember(room.id) { mutableLongStateOf(startingState?.bestStreak ?: 0L) }
    var chosenIndex by remember(room.id, currentIndex) { mutableStateOf<Int?>(null) }
    var lastSpeedBonus by remember(room.id, currentIndex) { mutableLongStateOf(0L) }
    var finished by remember(room.id) { mutableStateOf(startingState?.completed == true) }
    var remainingMs by remember(room.id, currentIndex) { mutableLongStateOf(SPEED_WINDOW_MS) }

    LaunchedEffect(room.id, currentIndex, chosenIndex, finished) {
        if (!finished && chosenIndex == null) {
            while (remainingMs > 0L) {
                delay(100L)
                remainingMs = (remainingMs - 100L).coerceAtLeast(0L)
            }
        }
    }

    if (finished || questions.isEmpty() || currentIndex >= questions.size) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = CircleShape,
                    color = Color(0xFFFFCE00).copy(alpha = 0.22f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFB58000),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = strings.challengeDoneTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = strings.challengeDoneSubtitle(score, correctCount.toInt()),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.waitingForFriendsHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onFinishToLobby,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("view_challenge_standings_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.viewScoreboardLabel)
                }
            }
        }
        return
    }

    val q = questions[currentIndex]
    val answered = chosenIndex != null
    val isRight = chosenIndex == q.correctIndex.toInt()
    val isArticleQuestion = q.options.size == 3 && q.options == listOf("der", "die", "das")
    val topOpponent = room.playerStates.values
        .filter { it.uid != currentUid }
        .maxByOrNull { it.score }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live mini opponent strip
        if (topOpponent != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${topOpponent.displayName}: ${topOpponent.score} pts (${topOpponent.answeredCount}/${questions.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.youBadge}: $score",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.questionOf(currentIndex + 1, questions.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "$score pts",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (streak >= 2) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(13.dp))
                            Text(
                                text = "$streak",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Speed bonus timer bar
        val timerFraction = (remainingMs.toFloat() / SPEED_WINDOW_MS.toFloat()).coerceIn(0f, 1f)
        val timerColor by animateColorAsState(
            targetValue = when {
                timerFraction > 0.5f -> MaterialTheme.colorScheme.tertiary
                timerFraction > 0.2f -> Color(0xFFD99B00)
                else -> MaterialTheme.colorScheme.error
            },
            label = "timer_color"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
            LinearProgressIndicator(
                progress = { timerFraction },
                modifier = Modifier
                    .weight(1f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = timerColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFD99B00), modifier = Modifier.size(16.dp))
        }

        // Prompt card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = q.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = q.germanWord,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                    SpeakerButton(
                        onClick = { onSpeakGerman(q.germanWord) },
                        contentDescription = "Listen to ${q.germanWord}"
                    )
                }
            }
        }

        val onSelectAnswer: (Int) -> Unit = { idx ->
            if (!answered) {
                chosenIndex = idx
                val correct = idx == q.correctIndex.toInt()
                val bonus = if (correct) ((remainingMs.toFloat() / SPEED_WINDOW_MS.toFloat()) * 50f).toLong() else 0L
                lastSpeedBonus = bonus
                if (correct) {
                    score += 100L + bonus
                    correctCount += 1L
                    streak += 1L
                    bestStreak = maxOf(bestStreak, streak)
                    if (isArticleQuestion) onSpeakGerman("${q.options[idx]} ${q.germanWord}")
                } else {
                    streak = 0L
                }
                val nextAnswered = (currentIndex + 1).toLong()
                val doneNow = currentIndex == questions.lastIndex
                onSubmitProgress(score, correctCount, nextAnswered, streak, bestStreak, doneNow)
            }
        }

        if (isArticleQuestion) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                q.options.forEachIndexed { idx, opt ->
                    val artCol = articleColor(opt)
                    val isSelected = chosenIndex == idx
                    val isCorrectOpt = idx == q.correctIndex.toInt()
                    val bg = when {
                        !answered -> artCol.copy(alpha = 0.14f)
                        isCorrectOpt -> MaterialTheme.colorScheme.tertiary
                        isSelected -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val fg = when {
                        !answered -> artCol
                        isCorrectOpt || isSelected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("challenge_article_$opt")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !answered) { onSelectAnswer(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = bg,
                        border = BorderStroke(if (!answered) 1.5.dp else 0.dp, if (!answered) artCol.copy(alpha = 0.45f) else Color.Transparent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(opt, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = fg)
                            }
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                q.options.forEachIndexed { idx, opt ->
                    val isSelected = chosenIndex == idx
                    val isCorrectOpt = idx == q.correctIndex.toInt()
                    val bg = when {
                        !answered -> MaterialTheme.colorScheme.surfaceContainerLowest
                        isCorrectOpt -> MaterialTheme.colorScheme.tertiaryContainer
                        isSelected -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val fg = when {
                        !answered -> MaterialTheme.colorScheme.onSurface
                        isCorrectOpt -> MaterialTheme.colorScheme.onTertiaryContainer
                        isSelected -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("challenge_option_$idx")
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !answered) { onSelectAnswer(idx) },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            if (answered && isCorrectOpt) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyLarge, color = fg, modifier = Modifier.weight(1f))
                            if (answered && isCorrectOpt) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }
        }

        if (answered) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (isRight) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.68f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRight) {
                                when (strings.language) {
                                    AppLanguage.ARABIC -> "إجابة صحيحة! +100"
                                    AppLanguage.FRENCH -> "Correct ! +100"
                                    AppLanguage.ENGLISH -> "Correct! +100"
                                }
                            } else {
                                when (strings.language) {
                                    AppLanguage.ARABIC -> "ليس تماماً"
                                    AppLanguage.FRENCH -> "Pas tout à fait"
                                    AppLanguage.ENGLISH -> "Not quite"
                                }
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isRight) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (isRight && lastSpeedBonus > 0L) {
                            Text(
                                text = strings.speedBonus(lastSpeedBonus),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    if (q.explanation.isNotBlank()) {
                        Text(
                            text = q.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isRight) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            Button(
                onClick = {
                    if (currentIndex < questions.lastIndex) {
                        currentIndex++
                    } else {
                        finished = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("challenge_next_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (currentIndex < questions.lastIndex) strings.nextBtn else strings.finishBtn)
            }
        }
    }
}

private const val SPEED_WINDOW_MS = 10_000L
