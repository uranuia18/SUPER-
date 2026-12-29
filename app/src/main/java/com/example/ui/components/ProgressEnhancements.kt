package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.PronunciationTrendSnapshot
import com.example.ui.i18n.LocalAppStrings
import com.example.util.StudyReminderScheduler

@Composable
fun DailyGoalAndReminderCard(
    todayActions: Int,
    goalTarget: Int,
    reminderEnabled: Boolean,
    reminderHour: Int,
    onSelectGoalTarget: (Int) -> Unit,
    onSetReminder: (enabled: Boolean, hour: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = LocalAppStrings.current.language
    var permissionDeniedHint by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedHint = false
            onSetReminder(true, reminderHour)
        } else {
            permissionDeniedHint = true
            onSetReminder(false, reminderHour)
        }
    }

    val safeTarget = goalTarget.coerceAtLeast(1)
    val goalHit = todayActions >= safeTarget
    val progressRatio = (todayActions.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "daily_goal_ring"
    )
    val ringColor = if (goalHit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val goalOptions = listOf(3, 5, 10, 15)
    val hourOptions = listOf(9, 13, 18, 20)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (goalHit) 1.5.dp else 1.dp,
            color = if (goalHit) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Goal Ring + Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(72.dp)) {
                        val strokeWidth = 8.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedRatio,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$todayActions/$safeTarget",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "الهدف اليومي"
                                AppLanguage.FRENCH -> "Objectif quotidien"
                                AppLanguage.ENGLISH -> "Daily Study Goal"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (goalHit) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = if (goalHit) {
                            when (language) {
                                AppLanguage.ARABIC -> "ممتاز! أنجزت هدفك اليوم."
                                AppLanguage.FRENCH -> "Objectif atteint ! Bravo pour votre régularité."
                                AppLanguage.ENGLISH -> "Goal reached! Great consistency today."
                            }
                        } else {
                            val remaining = safeTarget - todayActions
                            when (language) {
                                AppLanguage.ARABIC -> "تبقّى $remaining أنشطة لإكمال هدفك."
                                AppLanguage.FRENCH -> "Encore $remaining activité${if (remaining == 1) "" else "s"} pour atteindre votre objectif."
                                AppLanguage.ENGLISH -> "$remaining more action${if (remaining == 1) "" else "s"} to complete today's goal."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Target selector pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "الهدف:"
                        AppLanguage.FRENCH -> "Objectif :"
                        AppLanguage.ENGLISH -> "Target:"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                goalOptions.forEach { target ->
                    val selected = target == safeTarget
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("daily_goal_option_$target")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectGoalTarget(target) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$target",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Study Reminder toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = if (reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = when (language) {
                                        AppLanguage.ARABIC -> "تذكير يومي"
                                        AppLanguage.FRENCH -> "Rappel quotidien"
                                        AppLanguage.ENGLISH -> "Daily reminder"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (reminderEnabled) {
                                        when (language) {
                                            AppLanguage.ARABIC -> "كل يوم الساعة %02d:00".format(reminderHour)
                                            AppLanguage.FRENCH -> "Tous les jours à %02d:00".format(reminderHour)
                                            AppLanguage.ENGLISH -> "Every day at %02d:00".format(reminderHour)
                                        }
                                    } else {
                                        when (language) {
                                            AppLanguage.ARABIC -> "إشعار محلي للحفاظ على سلسلتك"
                                            AppLanguage.FRENCH -> "Rappel local pour garder votre série"
                                            AppLanguage.ENGLISH -> "Local nudge to keep your streak"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            modifier = Modifier.testTag("daily_reminder_switch"),
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !StudyReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        permissionDeniedHint = false
                                        onSetReminder(true, reminderHour)
                                    }
                                } else {
                                    permissionDeniedHint = false
                                    onSetReminder(false, reminderHour)
                                }
                            }
                        )
                    }

                    AnimatedVisibility(visible = reminderEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            hourOptions.forEach { h ->
                                val selected = h == reminderHour
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reminder_hour_$h")
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSetReminder(true, h) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "%02d:00".format(h),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) MaterialTheme.colorScheme.onSecondary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (permissionDeniedHint) {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "يرجى السماح بالإشعارات من إعدادات الجهاز لتفعيل التذكير اليومي."
                                AppLanguage.FRENCH -> "Veuillez autoriser les notifications dans les paramètres de l'appareil."
                                AppLanguage.ENGLISH -> "Please enable notification permission in device settings to receive daily reminders."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PronunciationTrendsCard(
    stats: PronunciationTrendSnapshot,
    modifier: Modifier = Modifier
) {
    val language = LocalAppStrings.current.language
    val accColor = MaterialTheme.colorScheme.primary
    val intColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "تقدّم النطق والنبرة"
                        AppLanguage.FRENCH -> "Tendances de prononciation"
                        AppLanguage.ENGLISH -> "Pronunciation Trends"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (stats.totalRecordings == 0) {
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "سجّل صوتك في تبويب \"تحدّث\" ليظهر هنا تطوّر الدقة والنبرة بمرور الوقت."
                        AppLanguage.FRENCH -> "Enregistrez des phrases dans l'onglet Parler pour suivre votre précision et votre intonation."
                        AppLanguage.ENGLISH -> "Record sentences in the Speak tab to track your accuracy and intonation trends over time."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Summary KPI row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendKpiPill(
                        label = when (language) {
                            AppLanguage.ARABIC -> "التسجيلات"
                            AppLanguage.FRENCH -> "Sessions"
                            AppLanguage.ENGLISH -> "Sessions"
                        },
                        value = "${stats.totalRecordings}",
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TrendKpiPill(
                        label = when (language) {
                            AppLanguage.ARABIC -> "متوسط الدقة"
                            AppLanguage.FRENCH -> "Précision"
                            AppLanguage.ENGLISH -> "Accuracy"
                        },
                        value = stats.averageAccuracy?.let { "$it%" } ?: "—",
                        color = accColor,
                        modifier = Modifier.weight(1f)
                    )
                    TrendKpiPill(
                        label = when (language) {
                            AppLanguage.ARABIC -> "متوسط النبرة"
                            AppLanguage.FRENCH -> "Intonation"
                            AppLanguage.ENGLISH -> "Intonation"
                        },
                        value = stats.averageIntonation?.let { "$it%" } ?: "—",
                        color = intColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Dual-series trend line chart (chronological left->right)
                val chartPoints = remember(stats.recentAttempts) { stats.recentAttempts.reversed() }
                if (chartPoints.size >= 2) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        val h = size.height
                        val w = size.width
                        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, h * frac),
                                end = Offset(w, h * frac),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        val stepX = w / (chartPoints.size - 1).coerceAtLeast(1)

                        val accPath = Path()
                        chartPoints.forEachIndexed { idx, p ->
                            val x = idx * stepX
                            val y = h - (p.accuracyScore.coerceIn(0, 100) / 100f) * h
                            if (idx == 0) accPath.moveTo(x, y) else accPath.lineTo(x, y)
                            drawCircle(color = accColor, radius = 4.dp.toPx(), center = Offset(x, y))
                        }
                        drawPath(accPath, color = accColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

                        val intPoints = chartPoints.mapIndexedNotNull { idx, p ->
                            if (p.intonationScore > 0) idx to p.intonationScore else null
                        }
                        if (intPoints.size >= 2) {
                            val intPath = Path()
                            intPoints.forEachIndexed { i, (idx, score) ->
                                val x = idx * stepX
                                val y = h - (score.coerceIn(0, 100) / 100f) * h
                                if (i == 0) intPath.moveTo(x, y) else intPath.lineTo(x, y)
                                drawCircle(color = intColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
                            }
                            drawPath(intPath, color = intColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LegendDot(
                            label = when (language) {
                                AppLanguage.ARABIC -> "الدقة"
                                AppLanguage.FRENCH -> "Précision"
                                AppLanguage.ENGLISH -> "Accuracy"
                            },
                            color = accColor
                        )
                        LegendDot(
                            label = when (language) {
                                AppLanguage.ARABIC -> "النبرة"
                                AppLanguage.FRENCH -> "Intonation"
                                AppLanguage.ENGLISH -> "Intonation"
                            },
                            color = intColor
                        )
                    }
                }

                // Recent scored recordings (up to 4)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    stats.recentAttempts.take(4).forEach { attempt ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = attempt.sentence,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${attempt.level.code} · ${attempt.fluencyLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ScoreMiniPill("${attempt.accuracyScore}%", accColor)
                                    if (attempt.intonationScore > 0) {
                                        ScoreMiniPill("${attempt.intonationScore}%", intColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendKpiPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = color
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
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScoreMiniPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}
