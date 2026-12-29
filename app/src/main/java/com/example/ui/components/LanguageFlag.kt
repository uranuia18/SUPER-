package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp vector-drawn country flag badge for each supported UI language:
 * - English -> American (US) flag
 * - French  -> French (FR) flag
 * - Arabic  -> Algerian (DZ) flag
 */
@Composable
fun LanguageFlag(
    language: AppLanguage,
    modifier: Modifier = Modifier,
    width: Dp = 24.dp,
    height: Dp = 16.dp
) {
    Surface(
        modifier = modifier.size(width = width, height = height),
        shape = RoundedCornerShape(3.dp),
        color = Color.White,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Canvas(modifier = Modifier.size(width = width, height = height)) {
            when (language) {
                AppLanguage.ENGLISH -> drawAmericanFlag()
                AppLanguage.FRENCH -> drawFrenchFlag()
                AppLanguage.ARABIC -> drawAlgerianFlag()
            }
        }
    }
}

private fun DrawScope.drawAmericanFlag() {
    val w = size.width
    val h = size.height
    val red = Color(0xFFB22234)
    val blue = Color(0xFF3C3B6E)
    val stripeH = h / 13f

    drawRect(color = Color.White, size = size)
    for (i in 0 until 13 step 2) {
        drawRect(
            color = red,
            topLeft = Offset(0f, i * stripeH),
            size = Size(w, stripeH + 0.5f)
        )
    }

    val cantonW = w * 0.42f
    val cantonH = stripeH * 7f
    drawRect(color = blue, topLeft = Offset.Zero, size = Size(cantonW, cantonH))

    // Clean staggered star pattern that stays sharp at compact badge sizes
    val dotR = (cantonH / 16f).coerceAtLeast(0.7f)
    val cols = 5
    val rows = 4
    val stepX = cantonW / (cols + 0.6f)
    val stepY = cantonH / (rows + 0.5f)
    for (r in 0 until rows) {
        val offsetX = if (r % 2 == 1) stepX * 0.4f else 0f
        val rowCols = if (r % 2 == 1) cols - 1 else cols
        for (c in 0 until rowCols) {
            drawCircle(
                color = Color.White,
                radius = dotR,
                center = Offset(
                    x = stepX * 0.65f + c * stepX + offsetX,
                    y = stepY * 0.7f + r * stepY
                )
            )
        }
    }
}

private fun DrawScope.drawFrenchFlag() {
    val third = size.width / 3f
    val h = size.height
    drawRect(color = Color(0xFF002654), topLeft = Offset(0f, 0f), size = Size(third + 0.5f, h))
    drawRect(color = Color.White, topLeft = Offset(third, 0f), size = Size(third + 0.5f, h))
    drawRect(color = Color(0xFFCE1126), topLeft = Offset(third * 2f, 0f), size = Size(third + 0.5f, h))
}

private fun DrawScope.drawAlgerianFlag() {
    val w = size.width
    val h = size.height
    val green = Color(0xFF006233)
    val red = Color(0xFFD21034)

    drawRect(color = green, topLeft = Offset(0f, 0f), size = Size(w / 2f + 0.5f, h))
    drawRect(color = Color.White, topLeft = Offset(w / 2f, 0f), size = Size(w / 2f, h))

    val cx = w / 2f
    val cy = h / 2f
    val outerR = h * 0.27f
    val innerR = h * 0.21f

    val outerCircle = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = cx - outerR,
                top = cy - outerR,
                right = cx + outerR,
                bottom = cy + outerR
            )
        )
    }
    val innerCircle = Path().apply {
        val offsetCx = cx + outerR * 0.30f
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = offsetCx - innerR,
                top = cy - innerR,
                right = offsetCx + innerR,
                bottom = cy + innerR
            )
        )
    }
    val crescent = Path.combine(PathOperation.Difference, outerCircle, innerCircle)
    drawPath(path = crescent, color = red)

    // 5-pointed star nestled in the open side of the crescent
    val starCx = cx + outerR * 0.45f
    val starOuterR = h * 0.145f
    val starInnerR = starOuterR * 0.40f
    val starPath = Path().apply {
        val startAngle = -PI / 2.0 + 0.18
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) starOuterR else starInnerR
            val angle = startAngle + i * (PI / 5.0)
            val px = starCx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(path = starPath, color = red)
}

/**
 * Compact pill selector showing the active language flag + badge.
 * Opens a dropdown with English (US flag), Français (FR flag), and العربية (DZ flag).
 */
@Composable
fun LanguageSelectorButton(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("language_toggle_button")
                .clip(CircleShape)
                .clickable { expanded = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LanguageFlag(
                    language = selectedLanguage,
                    width = 21.dp,
                    height = 14.dp
                )
                Text(
                    text = selectedLanguage.shortBadge,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                DropdownMenuItem(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("language_option_${lang.code}"),
                    leadingIcon = {
                        LanguageFlag(
                            language = lang,
                            width = 28.dp,
                            height = 19.dp
                        )
                    },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    }
                )
            }
        }
    }
}
