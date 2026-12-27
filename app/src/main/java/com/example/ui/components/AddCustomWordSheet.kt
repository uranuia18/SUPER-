package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.VocabItem
import com.example.ui.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomWordSheet(
    onDismiss: () -> Unit,
    onSave: (VocabItem) -> Unit
) {
    val isAr = LocalAppStrings.current.language == AppLanguage.ARABIC
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var article by remember { mutableStateOf<String?>("der") }
    var german by remember { mutableStateOf("") }
    var plural by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var partOfSpeech by remember { mutableStateOf(if (isAr) "اسم" else "noun") }

    val articleOptions = listOf("der", "die", "das", null)
    val canSave = german.isNotBlank() && translation.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isAr) "إضافة كلمة مخصصة" else "Add custom word",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Article selector (der / die / das / none)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                articleOptions.forEach { opt ->
                    val selected = article == opt
                    val color = articleColor(opt)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("add_word_article_${opt ?: "none"}")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                article = opt
                                partOfSpeech = if (opt == null) {
                                    if (isAr) "كلمة" else "word"
                                } else {
                                    if (isAr) "اسم" else "noun"
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) color else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) color else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt ?: (if (isAr) "بدون" else "None"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = german,
                onValueChange = { german = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_word_german_input"),
                label = { Text(if (isAr) "الكلمة بالألمانية" else "German word") },
                placeholder = { Text(if (isAr) "مثال: Bahnhof" else "e.g., Bahnhof") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            UmlautKeyBar(onInsert = { german += it })

            OutlinedTextField(
                value = translation,
                onValueChange = { translation = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_word_translation_input"),
                label = { Text(if (isAr) "المعنى بالعربية" else "Translation") },
                placeholder = { Text(if (isAr) "مثال: محطة قطار" else "e.g., train station") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            if (article != null) {
                OutlinedTextField(
                    value = plural,
                    onValueChange = { plural = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isAr) "الجمع (اختياري)" else "Plural (optional)") },
                    placeholder = { Text("die Bahnhöfe") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            OutlinedTextField(
                value = example,
                onValueChange = { example = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (isAr) "جملة مثال (اختياري)" else "Example sentence (optional)") },
                placeholder = { Text("Der Zug fährt vom Bahnhof ab.") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp)
            )

            Button(
                onClick = {
                    onSave(
                        VocabItem(
                            german = german.trim(),
                            article = article,
                            plural = plural.trim().ifBlank { null },
                            english = translation.trim(),
                            partOfSpeech = partOfSpeech,
                            exampleSentence = example.trim()
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("add_word_save_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (isAr) "حفظ في بطاقات المفردات" else "Save to Flashcards",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
