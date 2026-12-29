package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.VocabItem

sealed interface WordLookupUiState {
    data object Idle : WordLookupUiState
    data class Loading(val word: String, val contextSentence: String) : WordLookupUiState
    data class Success(
        val tappedWord: String,
        val vocab: VocabItem,
        val isFromOfflineCache: Boolean = false
    ) : WordLookupUiState
    data class Error(val word: String, val message: String) : WordLookupUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordLookupBottomSheet(
    state: WordLookupUiState,
    appLanguage: AppLanguage,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onPracticeSpeaking: (String) -> Unit,
    onSaveWord: (VocabItem) -> Unit
) {
    if (state is WordLookupUiState.Idle) return
    val isAr = appLanguage == AppLanguage.ARABIC
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (state) {
                is WordLookupUiState.Loading -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = state.word,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "جاري البحث عن المعنى…"
                                AppLanguage.FRENCH -> "Recherche de la traduction…"
                                AppLanguage.ENGLISH -> "Looking up meaning…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { onSpeak(state.word, false) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when (appLanguage) {
                                AppLanguage.ARABIC -> "استمع"
                                AppLanguage.FRENCH -> "Écouter"
                                AppLanguage.ENGLISH -> "Listen"
                            }
                        )
                    }
                }

                is WordLookupUiState.Error -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = state.word,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = state.message,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSpeak(state.word, false) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "استمع"
                                    AppLanguage.FRENCH -> "Écouter"
                                    AppLanguage.ENGLISH -> "Listen"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = { onPracticeSpeaking(state.word) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "تدرّب"
                                    AppLanguage.FRENCH -> "Parler"
                                    AppLanguage.ENGLISH -> "Speak"
                                }
                            )
                        }
                    }
                }

                is WordLookupUiState.Success -> {
                    val v = state.vocab
                    val accent = articleColor(v.article)
                    val fullSpeak = listOfNotNull(v.article?.trim()?.takeIf { it.isNotEmpty() }, v.german).joinToString(" ")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (!v.article.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = v.article,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = accent
                                        )
                                    }
                                }
                                Text(
                                    text = v.german,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (state.isFromOfflineCache) {
                                    when (appLanguage) {
                                        AppLanguage.ARABIC -> "محفوظ"
                                        AppLanguage.FRENCH -> "Hors ligne"
                                        AppLanguage.ENGLISH -> "Offline"
                                    }
                                } else v.partOfSpeech,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!v.plural.isNullOrBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${
                                    when (appLanguage) {
                                        AppLanguage.ARABIC -> "الجمع"
                                        AppLanguage.FRENCH -> "Pluriel"
                                        AppLanguage.ENGLISH -> "Plural"
                                    }
                                }: ${v.plural}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = v.english,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (v.exampleSentence.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = v.exampleSentence,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                SpeakerButton(
                                    onClick = { onSpeak(v.exampleSentence, false) },
                                    contentDescription = when (appLanguage) {
                                        AppLanguage.ARABIC -> "استمع"
                                        AppLanguage.FRENCH -> "Écouter"
                                        AppLanguage.ENGLISH -> "Listen"
                                    }
                                )
                            }
                        }
                    }

                    // Audio & Speaking row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSpeak(fullSpeak, false) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "استمع"
                                    AppLanguage.FRENCH -> "Écouter"
                                    AppLanguage.ENGLISH -> "Listen"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = { onSpeak(fullSpeak, true) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "ببطء"
                                    AppLanguage.FRENCH -> "Lent"
                                    AppLanguage.ENGLISH -> "Slow"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onPracticeSpeaking(v.exampleSentence.ifBlank { fullSpeak })
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "تحدّث"
                                    AppLanguage.FRENCH -> "Parler"
                                    AppLanguage.ENGLISH -> "Speak"
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Save to Flashcards CTA
                    Button(
                        onClick = { if (!isSaved) onSaveWord(v) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("lookup_save_flashcard_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = if (isSaved) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSaved) {
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "محفوظ في بطاقات المفردات ✓"
                                    AppLanguage.FRENCH -> "Enregistré dans les cartes ✓"
                                    AppLanguage.ENGLISH -> "Saved to Flashcards"
                                }
                            } else {
                                when (appLanguage) {
                                    AppLanguage.ARABIC -> "احفظ في بطاقات المفردات"
                                    AppLanguage.FRENCH -> "Ajouter aux cartes mémo"
                                    AppLanguage.ENGLISH -> "Save to Flashcards"
                                }
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                WordLookupUiState.Idle -> Unit
            }
        }
    }
}
