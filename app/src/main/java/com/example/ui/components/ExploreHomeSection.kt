package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ExploreSection
import com.example.ui.i18n.exploreStringsFor

@Composable
fun ExploreHomeSection(
    appLanguage: AppLanguage,
    onOpenSection: (ExploreSection) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val exStrings = exploreStringsFor(appLanguage)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showHeader) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = exStrings.exploreHeader,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = exStrings.exploreSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Featured Live Card: Today's News
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_card_news")
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenSection(ExploreSection.NEWS) },
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF141413), Color(0xFF5D1313), Color(0xFFC81E1E))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x33FFCE00)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Newspaper,
                                contentDescription = exStrings.cardNewsTitle,
                                tint = Color(0xFFFFCE00),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = exStrings.cardNewsTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFFFCE00)
                            ) {
                                Text(
                                    text = exStrings.cardNewsBadge,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF141413)
                                )
                            }
                        }
                        Text(
                            text = exStrings.cardNewsDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Featured Multiplayer Card: Play with Friends
        val chStrings = com.example.ui.i18n.challengeStringsFor(appLanguage)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_card_friends")
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenSection(ExploreSection.FRIENDS) },
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF1F1C14), Color(0xFF5A4500), Color(0xFFB38600))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x33FFFFFF)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = chStrings.cardTitle,
                                tint = Color(0xFFFFCE00),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = chStrings.cardTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFFFCE00)
                            ) {
                                Text(
                                    text = chStrings.cardBadge,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF141413)
                                )
                            }
                        }
                        Text(
                            text = chStrings.cardDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2x2 Grid: Reading Texts, General Culture, Quiz Games, Topic Words
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExploreMiniCard(
                title = exStrings.cardReadingTitle,
                desc = exStrings.cardReadingDesc,
                icon = Icons.Rounded.MenuBook,
                accent = Color(0xFF1A5A9C),
                offlineLabel = exStrings.offlineReadyBadge,
                testTag = "explore_card_reading",
                modifier = Modifier.weight(1f),
                onClick = { onOpenSection(ExploreSection.READING) }
            )
            ExploreMiniCard(
                title = exStrings.cardCultureTitle,
                desc = exStrings.cardCultureDesc,
                icon = Icons.Outlined.Public,
                accent = Color(0xFFC58E00),
                offlineLabel = exStrings.offlineReadyBadge,
                testTag = "explore_card_culture",
                modifier = Modifier.weight(1f),
                onClick = { onOpenSection(ExploreSection.CULTURE) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExploreMiniCard(
                title = exStrings.cardQuizTitle,
                desc = exStrings.cardQuizDesc,
                icon = Icons.Rounded.SportsEsports,
                accent = MaterialTheme.colorScheme.primary,
                offlineLabel = exStrings.offlineReadyBadge,
                testTag = "explore_card_quiz",
                modifier = Modifier.weight(1f),
                onClick = { onOpenSection(ExploreSection.QUIZ) }
            )
            ExploreMiniCard(
                title = exStrings.cardTopicsTitle,
                desc = exStrings.cardTopicsDesc,
                icon = Icons.Rounded.Category,
                accent = Color(0xFF1F6E4A),
                offlineLabel = exStrings.offlineReadyBadge,
                testTag = "explore_card_topics",
                modifier = Modifier.weight(1f),
                onClick = { onOpenSection(ExploreSection.TOPICS) }
            )
        }
    }
}

@Composable
private fun ExploreMiniCard(
    title: String,
    desc: String,
    icon: ImageVector,
    accent: Color,
    offlineLabel: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(21.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = offlineLabel,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
