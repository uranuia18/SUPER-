package com.example.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.LayoutDirection

private val WordTokenRegex = Regex("[A-Za-zÄÖÜäöüß-]+")

/**
 * Renders German prose naturally (always LTR) where tapping any individual word
 * triggers instant dictionary lookup and one-tap saving to Flashcards.
 */
@Composable
fun TappableGermanText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    highlightedWord: String? = null,
    savedWords: Set<String> = emptySet(),
    onWordTap: (word: String, contextSentence: String) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    val savedBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    val normalizedHighlight = highlightedWord?.trim()?.lowercase()

    val annotated = remember(text, normalizedHighlight, savedWords, primaryColor, highlightBg, savedBg, color) {
        buildAnnotatedString {
            var cursor = 0
            WordTokenRegex.findAll(text).forEach { match ->
                if (match.range.first > cursor) {
                    append(text.substring(cursor, match.range.first))
                }
                val rawWord = match.value
                val cleanWord = rawWord.trim('-')
                if (cleanWord.length >= 2) {
                    val lower = cleanWord.lowercase()
                    val isSelected = normalizedHighlight != null && lower == normalizedHighlight
                    val isSaved = lower in savedWords
                    val sentence = extractSurroundingSentence(text, match.range.first, match.range.last)

                    val spanStyle = when {
                        isSelected -> SpanStyle(
                            color = primaryColor,
                            background = highlightBg,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                        isSaved -> SpanStyle(
                            color = color,
                            background = savedBg,
                            textDecoration = TextDecoration.Underline
                        )
                        else -> SpanStyle(color = color)
                    }

                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "word_${match.range.first}",
                            styles = TextLinkStyles(
                                style = spanStyle,
                                pressedStyle = SpanStyle(
                                    color = primaryColor,
                                    background = highlightBg,
                                    fontWeight = FontWeight.Bold
                                )
                            ),
                            linkInteractionListener = {
                                onWordTap(cleanWord, sentence)
                            }
                        )
                    ) {
                        append(rawWord)
                    }
                } else {
                    append(rawWord)
                }
                cursor = match.range.last + 1
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = annotated,
            modifier = modifier,
            style = style.copy(color = color)
        )
    }
}

private fun extractSurroundingSentence(text: String, start: Int, end: Int): String {
    val leftBound = text.lastIndexOfAny(charArrayOf('.', '!', '?', '\n'), startIndex = (start - 1).coerceAtLeast(0))
    val rightBound = text.indexOfAny(charArrayOf('.', '!', '?', '\n'), startIndex = end.coerceAtLeast(0))
    val from = if (leftBound >= 0) leftBound + 1 else 0
    val to = if (rightBound >= 0) (rightBound + 1).coerceAtMost(text.length) else text.length
    return text.substring(from, to).trim().take(280)
}
