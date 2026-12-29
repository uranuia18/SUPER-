package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiUsageSnapshot
import com.example.data.model.AppLanguage

sealed interface PersonalKeyUiState {
    data object Idle : PersonalKeyUiState
    data object Validating : PersonalKeyUiState
    data class Success(val message: String) : PersonalKeyUiState
    data class Error(val message: String) : PersonalKeyUiState
}

/**
 * Compact status pill on HomeScreen showing whether lesson generation uses
 * the shared app Gemini backend or the learner's own personal Gemini key.
 */
@Composable
fun PersonalGeminiStatusPill(
    appLanguage: AppLanguage,
    maskedKey: String?,
    usageSnapshot: AiUsageSnapshot = AiUsageSnapshot(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = maskedKey != null
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_key_settings_button")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.Key else Icons.Outlined.Key,
                contentDescription = when (appLanguage) {
                    AppLanguage.ARABIC -> "إعدادات مفتاح Gemini"
                    AppLanguage.FRENCH -> "Paramètres de la clé Gemini"
                    AppLanguage.ENGLISH -> "Gemini API key settings"
                },
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (isActive) {
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "مفتاح Gemini الخاص بك نشط"
                            AppLanguage.FRENCH -> "Votre clé Gemini est active"
                            AppLanguage.ENGLISH -> "Your personal Gemini is active"
                        }
                    } else {
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "استخدم مفتاح Gemini الخاص بك"
                            AppLanguage.FRENCH -> "Utiliser votre clé Gemini"
                            AppLanguage.ENGLISH -> "Use your own Gemini key"
                        }
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val usageSuffix = when {
                    usageSnapshot.tokensToday > 0 && usageSnapshot.cacheHitsToday > 0 ->
                        " • ${usageSnapshot.tokensToday} tok • ${usageSnapshot.cacheHitsToday} cached"
                    usageSnapshot.tokensToday > 0 -> " • ${usageSnapshot.tokensToday} tok"
                    usageSnapshot.cacheHitsToday > 0 -> " • ${usageSnapshot.cacheHitsToday} cached"
                    else -> ""
                }
                Text(
                    text = if (isActive) {
                        maskedKey.orEmpty() + usageSuffix
                    } else {
                        (when (appLanguage) {
                            AppLanguage.ARABIC -> "وضع توفير الرموز نشط"
                            AppLanguage.FRENCH -> "Mode éco-tokens actif"
                            AppLanguage.ENGLISH -> "Token-saver mode active"
                        }) + usageSuffix
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = if (isActive) FontFamily.Monospace else FontFamily.Default
                    ),
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalGeminiKeySheet(
    appLanguage: AppLanguage,
    maskedKey: String?,
    preferredModel: String?,
    usageSnapshot: AiUsageSnapshot = AiUsageSnapshot(),
    uiState: PersonalKeyUiState,
    onValidateAndSave: (String) -> Unit,
    onClearKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uriHandler = LocalUriHandler.current
    var keyDraft by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    val isValidating = uiState is PersonalKeyUiState.Validating
    val hasSavedKey = maskedKey != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = when (appLanguage) {
                        AppLanguage.ARABIC -> "مفتاح Gemini الشخصي"
                        AppLanguage.FRENCH -> "Clé Gemini personnelle"
                        AppLanguage.ENGLISH -> "Personal Gemini Key"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Current Status Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (hasSavedKey) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (hasSavedKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (hasSavedKey) {
                            when (appLanguage) {
                                AppLanguage.ARABIC -> "الحالة: مفتاحك الشخصي نشط"
                                AppLanguage.FRENCH -> "Statut : votre clé personnelle est active"
                                AppLanguage.ENGLISH -> "Status: Personal key active"
                            }
                        } else {
                            when (appLanguage) {
                                AppLanguage.ARABIC -> "الحالة: الوضع الافتراضي (Gemini المشترك)"
                                AppLanguage.FRENCH -> "Statut : mode par défaut (Gemini partagé)"
                                AppLanguage.ENGLISH -> "Status: Default (shared app Gemini)"
                            }
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasSavedKey) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                    if (hasSavedKey) {
                        Text(
                            text = buildString {
                                append(maskedKey)
                                if (!preferredModel.isNullOrBlank()) {
                                    append("  •  ")
                                    append(preferredModel)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    } else {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "أضف مفتاح Google AI Studio الخاص بك لتوليد الدروس والتمارين باستخدام حصتك الخاصة."
                                AppLanguage.FRENCH -> "Ajoutez votre propre clé Google AI Studio pour générer les leçons avec votre quota."
                                AppLanguage.ENGLISH -> "Add your own Google AI Studio key to generate lessons and exercises using your own quota."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Token-Saver Stats Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "الرموز اليوم"
                                AppLanguage.FRENCH -> "Tokens aujourd'hui"
                                AppLanguage.ENGLISH -> "Tokens today"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${usageSnapshot.tokensToday}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "محفوظة بالكاش"
                                AppLanguage.FRENCH -> "Économisées (cache)"
                                AppLanguage.ENGLISH -> "Zero-token hits"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "${usageSnapshot.cacheHitsToday}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // How to get a free key
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "احصل على مفتاح مجاني من:"
                                AppLanguage.FRENCH -> "Obtenez une clé gratuite sur :"
                                AppLanguage.ENGLISH -> "Get a free key at:"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "aistudio.google.com/apikey",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = {
                            runCatching { uriHandler.openUri("https://aistudio.google.com/apikey") }
                        },
                        modifier = Modifier.testTag("open_aistudio_apikey_btn")
                    ) {
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.ARABIC -> "فتح"
                                AppLanguage.FRENCH -> "Ouvrir"
                                AppLanguage.ENGLISH -> "Open"
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // API key input (always LTR for keys)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_gemini_key_input"),
                    singleLine = true,
                    enabled = !isValidating,
                    label = {
                        Text(
                            when (appLanguage) {
                                AppLanguage.ARABIC -> "Gemini API Key"
                                AppLanguage.FRENCH -> "Clé API Gemini"
                                AppLanguage.ENGLISH -> "Gemini API Key"
                            }
                        )
                    },
                    placeholder = { Text("AIza...") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.testTag("toggle_key_visibility_btn")
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showKey) {
                                    when (appLanguage) {
                                        AppLanguage.ARABIC -> "إخفاء المفتاح"
                                        AppLanguage.FRENCH -> "Masquer la clé"
                                        AppLanguage.ENGLISH -> "Hide API key"
                                    }
                                } else {
                                    when (appLanguage) {
                                        AppLanguage.ARABIC -> "إظهار المفتاح"
                                        AppLanguage.FRENCH -> "Afficher la clé"
                                        AppLanguage.ENGLISH -> "Show API key"
                                    }
                                }
                            )
                        }
                    }
                )
            }

            // Inline feedback banner
            AnimatedVisibility(visible = uiState is PersonalKeyUiState.Error || uiState is PersonalKeyUiState.Success) {
                val isError = uiState is PersonalKeyUiState.Error
                val message = when (uiState) {
                    is PersonalKeyUiState.Error -> uiState.message
                    is PersonalKeyUiState.Success -> uiState.message
                    else -> ""
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isError) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Primary action: Test & Save
            Button(
                onClick = {
                    onValidateAndSave(keyDraft.trim())
                },
                enabled = !isValidating && keyDraft.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_personal_gemini_key_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isValidating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "جاري التحقق…"
                            AppLanguage.FRENCH -> "Vérification…"
                            AppLanguage.ENGLISH -> "Verifying key…"
                        }
                    )
                } else {
                    Text(
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "تحقق وحفظ المفتاح"
                            AppLanguage.FRENCH -> "Tester et enregistrer"
                            AppLanguage.ENGLISH -> "Test & Save Key"
                        }
                    )
                }
            }

            // Remove key (back to default)
            if (hasSavedKey) {
                OutlinedButton(
                    onClick = {
                        keyDraft = ""
                        onClearKey()
                    },
                    enabled = !isValidating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clear_personal_gemini_key_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "إزالة المفتاح (العودة للافتراضي)"
                            AppLanguage.FRENCH -> "Retirer la clé (utiliser par défaut)"
                            AppLanguage.ENGLISH -> "Remove Key (Use Default)"
                        }
                    )
                }
            }

            // Privacy reassurance
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when (appLanguage) {
                        AppLanguage.ARABIC -> "يُحفظ مفتاحك مشفّراً على هذا الجهاز فقط ولا يُرفع إلى أي خادم."
                        AppLanguage.FRENCH -> "Votre clé est stockée chiffrée uniquement sur cet appareil et n'est jamais partagée."
                        AppLanguage.ENGLISH -> "Stored encrypted on this device only. Never uploaded or shared."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
