package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ExploreSection
import com.example.ui.components.ExploreHomeSection
import com.example.ui.components.LevelBadge
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.i18n.exploreStringsFor

@Composable
fun ExploreScreen(
    selectedLevel: CefrLevel,
    appLanguage: AppLanguage,
    isOnline: Boolean,
    savedOfflineCount: Int,
    onOpenSection: (ExploreSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = appLanguage == AppLanguage.ARABIC
    val exStrings = exploreStringsFor(appLanguage)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = exStrings.exploreHeader,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = exStrings.exploreSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LevelBadge(selectedLevel)
            }
        }

        if (!isOnline) {
            item { OfflineNoticeBanner() }
        }

        // Quick tip about interactive tap-a-word reading & offline packs
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OfflinePin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "اضغط على أي كلمة أثناء القراءة لحفظها في بطاقاتك"
                                AppLanguage.FRENCH -> "Touchez n'importe quel mot en lisant pour le traduire et l'enregistrer"
                                AppLanguage.ENGLISH -> "Tap any German word while reading to look up & save"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (savedOfflineCount > 0) {
                            Text(
                                text = when (appLanguage) {
                                    AppLanguage.ARABIC -> "$savedOfflineCount عناصر محفوظة متاحة دون إنترنت"
                                    AppLanguage.FRENCH -> "$savedOfflineCount élément(s) enregistré(s) hors ligne"
                                    AppLanguage.ENGLISH -> "$savedOfflineCount saved items ready offline"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        item {
            ExploreHomeSection(
                appLanguage = appLanguage,
                onOpenSection = onOpenSection,
                showHeader = false
            )
        }
    }
}
