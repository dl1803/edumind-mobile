package com.edumind.app.ui.ai.summary

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

internal sealed interface SummaryBlock {
    data class Bullet(val text: String) : SummaryBlock
    data class Paragraph(val text: String) : SummaryBlock
}

private val BulletPrefix = Regex("""^(?:[-*•]|\d+[.)])(?:\s+|$)""")
private val HeadingPrefix = Regex("""^#{1,6}\s+""")
private val InlineTokenPattern = Regex("""\*\*(.+?)\*\*|`([^`]+?)`|\[(\d{1,2}:\d{2}(?::\d{2})?)\]""")

internal fun parseSummaryBlocks(raw: String): List<SummaryBlock> =
    raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull<String, SummaryBlock> { line ->
            when {
                HeadingPrefix.containsMatchIn(line) ->
                    line.replace(HeadingPrefix, "").trim()
                        .takeIf { it.isNotEmpty() }
                        ?.let { SummaryBlock.Paragraph(it) }
                BulletPrefix.containsMatchIn(line) ->
                    line.replace(BulletPrefix, "").trim()
                        .takeIf { it.isNotEmpty() }
                        ?.let { SummaryBlock.Bullet(it) }
                else -> SummaryBlock.Paragraph(line)
            }
        }
        .toList()

internal fun formatSummaryInlineText(text: String, colors: ColorScheme): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in InlineTokenPattern.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val boldGroup = match.groups[1]?.value
        val codeGroup = match.groups[2]?.value
        val timeGroup = match.groups[3]?.value
        when {
            boldGroup != null -> withStyle(
                SpanStyle(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
            ) {
                append(boldGroup)
            }
            codeGroup != null -> withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = colors.onPrimaryContainer,
                    background = colors.primaryContainer
                )
            ) {
                append(" $codeGroup ")
            }
            timeGroup != null -> withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.secondary
                )
            ) {
                append("[$timeGroup]")
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

internal fun stripSummaryMarkdown(text: String): String =
    InlineTokenPattern.replace(text) { match ->
        match.groups[1]?.value
            ?: match.groups[2]?.value
            ?: "[${match.groups[3]?.value.orEmpty()}]"
    }
