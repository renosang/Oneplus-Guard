package com.oneplusguard.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.ui.theme.AquamorphicColors
import com.oneplusguard.app.ui.theme.AquamorphicTheme

internal sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val text: String, val indentLevel: Int = 0) : MarkdownBlock
    data class OrderedItem(val number: String, val text: String, val indentLevel: Int = 0) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

internal object MarkdownParser {
    private val headingRegex = Regex("^(#{1,6})\\s+(.*)$")
    private val dividerRegex = Regex("^([-*_])\\s*\\1\\s*\\1[-*_\\s]*$")
    private val bulletRegex = Regex("^(\\s*)[-*+]\\s+(.*)$")
    private val orderedRegex = Regex("^(\\s*)(\\d+)\\.\\s+(.*)$")
    private val tableSepRegex = Regex("^\\|?\\s*:?-{3,}:?\\s*(\\|\\s*:?-{3,}:?\\s*)+\\|?$")

    /**
     * When a GitHub release changelog contains both a Vietnamese section (`## ... Tiếng Việt`)
     * and an English section (`## ... English`), filters to the section matching [language]
     * while preserving common header/footer blocks (e.g., Download & Verification, Full Changelog).
     * Non-bilingual changelogs are returned unchanged.
     */
    fun filterBilingualChangelog(raw: String, language: AppLanguage): String {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isBlank()) return ""

        val lines = normalized.lines()
        val viHeadingIdx = lines.indexOfFirst { line ->
            val t = line.trim()
            t.startsWith("## ") && t.contains("Tiếng Việt", ignoreCase = true)
        }
        val enHeadingIdx = lines.indexOfFirst { line ->
            val t = line.trim()
            t.startsWith("## ") && t.contains("English", ignoreCase = true)
        }
        if (viHeadingIdx == -1 || enHeadingIdx == -1) return normalized

        // Find every H2 (`## `) boundary so we can cleanly drop only the opposite language section.
        val h2Indices = lines.mapIndexedNotNull { idx, line ->
            if (line.trim().startsWith("## ")) idx else null
        }

        val dropStart = if (language == AppLanguage.VI) enHeadingIdx else viHeadingIdx
        val dropEnd = h2Indices.firstOrNull { it > dropStart } ?: lines.size

        val filtered = buildList {
            for (i in lines.indices) {
                if (i in dropStart until dropEnd) continue
                add(lines[i])
            }
        }.joinToString("\n").trim()

        // Collapse consecutive horizontal rules left after dropping a section
        return filtered.replace(Regex("(\\n---\\s*){2,}"), "\n---\n")
    }

    fun parse(markdown: String): List<MarkdownBlock> {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').lines()
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val rawLine = lines[i]
            val trimmed = rawLine.trim()

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Fenced code block
            if (trimmed.startsWith("```")) {
                val lang = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++ // consume closing ```
                blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                continue
            }

            // Horizontal rule
            if (dividerRegex.matches(trimmed)) {
                blocks.add(MarkdownBlock.Divider)
                i++
                continue
            }

            // Heading
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                val level = headingMatch.groupValues[1].length
                val text = headingMatch.groupValues[2].trim()
                blocks.add(MarkdownBlock.Heading(level, text))
                i++
                continue
            }

            // GFM Table (header row + separator row)
            if (trimmed.contains('|') && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
                val headers = parseTableRow(trimmed)
                i += 2 // skip header + separator
                val rows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val rowTrimmed = lines[i].trim()
                    if (rowTrimmed.isEmpty() || !rowTrimmed.contains('|')) break
                    rows.add(parseTableRow(rowTrimmed))
                    i++
                }
                blocks.add(MarkdownBlock.Table(headers, rows))
                continue
            }

            // Blockquote
            if (trimmed.startsWith(">")) {
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines.add(lines[i].trim().removePrefix(">").trim())
                    i++
                }
                blocks.add(MarkdownBlock.Quote(quoteLines.joinToString("\n")))
                continue
            }

            // Bullet list item
            val bulletMatch = bulletRegex.matchEntire(rawLine)
            if (bulletMatch != null) {
                val indent = (bulletMatch.groupValues[1].length / 2).coerceAtMost(2)
                blocks.add(MarkdownBlock.BulletItem(bulletMatch.groupValues[2].trim(), indent))
                i++
                continue
            }

            // Ordered list item
            val orderedMatch = orderedRegex.matchEntire(rawLine)
            if (orderedMatch != null) {
                val indent = (orderedMatch.groupValues[1].length / 2).coerceAtMost(2)
                blocks.add(
                    MarkdownBlock.OrderedItem(
                        number = orderedMatch.groupValues[2],
                        text = orderedMatch.groupValues[3].trim(),
                        indentLevel = indent
                    )
                )
                i++
                continue
            }

            // Paragraph (group consecutive plain text lines)
            val paraLines = mutableListOf(trimmed)
            i++
            while (i < lines.size) {
                val next = lines[i]
                val nextTrimmed = next.trim()
                if (nextTrimmed.isEmpty() ||
                    nextTrimmed.startsWith("```") ||
                    nextTrimmed.startsWith(">") ||
                    dividerRegex.matches(nextTrimmed) ||
                    headingRegex.matches(nextTrimmed) ||
                    bulletRegex.matches(next) ||
                    orderedRegex.matches(next) ||
                    (nextTrimmed.contains('|') && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim()))
                ) {
                    break
                }
                paraLines.add(nextTrimmed)
                i++
            }
            blocks.add(MarkdownBlock.Paragraph(paraLines.joinToString(" ")))
        }

        return blocks
    }

    private fun parseTableRow(line: String): List<String> {
        val stripped = line.trim().removePrefix("|").removeSuffix("|")
        return stripped.split("|").map { it.trim() }
    }
}

/**
 * Renders GitHub Flavored Markdown in ColorOS 17 Aquamorphic style.
 */
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    language: AppLanguage? = null
) {
    val colors = AquamorphicTheme.colors
    val uriHandler = LocalUriHandler.current

    val effectiveMarkdown = remember(markdown, language) {
        if (language != null) {
            MarkdownParser.filterBilingualChangelog(markdown, language)
        } else {
            markdown
        }
    }
    val blocks = remember(effectiveMarkdown) {
        MarkdownParser.parse(effectiveMarkdown)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val topGap = if (index > 0) {
                        when (block.level) {
                            1, 2 -> 6.dp
                            else -> 4.dp
                        }
                    } else 0.dp

                    if (block.level == 3) {
                        val accentColor = headingAccentColor(block.text, colors)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.12f),
                            modifier = Modifier.padding(top = topGap)
                        ) {
                            Text(
                                text = parseInlineMarkdown(block.text, colors, accentColor),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        val fontSize = when (block.level) {
                            1 -> 16.sp
                            2 -> 14.5.sp
                            else -> 13.sp
                        }
                        Text(
                            text = parseInlineMarkdown(block.text, colors, colors.textPrimary),
                            fontSize = fontSize,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            lineHeight = (fontSize.value + 5f).sp,
                            modifier = Modifier.padding(top = topGap)
                        )
                    }
                }

                is MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        color = colors.cardBorder,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = if (block.indentLevel == 0) "•" else "◦",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            lineHeight = 19.sp,
                            modifier = Modifier.width(14.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text, colors, colors.textSecondary, uriHandler),
                            fontSize = 12.5.sp,
                            color = colors.textSecondary,
                            lineHeight = 19.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.OrderedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${block.number}.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.primary,
                            lineHeight = 19.sp,
                            modifier = Modifier.width(22.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text, colors, colors.textSecondary, uriHandler),
                            fontSize = 12.5.sp,
                            color = colors.textSecondary,
                            lineHeight = 19.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primaryContainer.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(colors.primary)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text, colors, colors.textSecondary, uriHandler),
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.terminalBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = block.code,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFE5E7EB),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                is MarkdownBlock.Table -> {
                    MarkdownTable(block = block, colors = colors)
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text, colors, colors.textSecondary, uriHandler),
                        fontSize = 12.5.sp,
                        color = colors.textSecondary,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownTable(
    block: MarkdownBlock.Table,
    colors: AquamorphicColors
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp)
        ) {
            if (block.headers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .background(colors.primaryContainer.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    block.headers.forEachIndexed { idx, header ->
                        Text(
                            text = parseInlineMarkdown(header, colors, colors.textPrimary),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.widthIn(min = if (idx == 0) 110.dp else 72.dp)
                        )
                    }
                }
                HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
            }

            block.rows.forEachIndexed { rowIdx, row ->
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val colCount = maxOf(block.headers.size, row.size)
                    for (col in 0 until colCount) {
                        val cell = row.getOrElse(col) { "" }
                        Text(
                            text = parseInlineMarkdown(cell, colors, colors.textSecondary),
                            fontSize = 11.5.sp,
                            color = colors.textSecondary,
                            lineHeight = 16.sp,
                            modifier = Modifier.widthIn(min = if (col == 0) 110.dp else 72.dp)
                        )
                    }
                }
                if (rowIdx < block.rows.lastIndex) {
                    HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f), thickness = 1.dp)
                }
            }
        }
    }
}

private fun headingAccentColor(text: String, colors: AquamorphicColors): Color {
    val lower = text.lowercase()
    return when {
        lower.contains("bổ sung") || lower.contains("added") || lower.contains("new") || lower.contains("✨") -> colors.success
        lower.contains("sửa lỗi") || lower.contains("fixed") || lower.contains("bug") || lower.contains("🐛") -> colors.danger
        lower.contains("tối ưu") || lower.contains("improved") || lower.contains("changed") || lower.contains("⚡") -> colors.primary
        else -> colors.primary
    }
}

/**
 * Parses inline Markdown tokens:
 * - `[label](url)` markdown links
 * - bare `https://...` / `http://...` URLs
 * - `` `inline code` ``
 * - `**bold**` and `__bold__`
 * - `~~strikethrough~~`
 * - `*italic*`
 */
private val inlineTokenRegex = Regex(
    """\[([^\]]+)\]\((https?://[^)\s]+)\)|(https?://[^\s)]+)|`([^`]+)`|\*\*([^*]+)\*\*|__([^_]+)__|~~([^~]+)~~|\*([^*\s][^*]*?)\*"""
)

private fun parseInlineMarkdown(
    text: String,
    colors: AquamorphicColors,
    baseColor: Color,
    uriHandler: androidx.compose.ui.platform.UriHandler? = null
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = colors.primary,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline
        )
    )

    for (match in inlineTokenRegex.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }

        val linkLabel = match.groupValues[1]
        val linkUrl = match.groupValues[2]
        val bareUrl = match.groupValues[3]
        val codeText = match.groupValues[4]
        val boldStar = match.groupValues[5]
        val boldUnder = match.groupValues[6]
        val strikeText = match.groupValues[7]
        val italicText = match.groupValues[8]

        when {
            linkLabel.isNotEmpty() && linkUrl.isNotEmpty() -> {
                if (uriHandler != null) {
                    withLink(LinkAnnotation.Url(url = linkUrl, styles = linkStyles)) {
                        append(linkLabel)
                    }
                } else {
                    withStyle(linkStyles.style!!) { append(linkLabel) }
                }
            }

            bareUrl.isNotEmpty() -> {
                if (uriHandler != null) {
                    withLink(LinkAnnotation.Url(url = bareUrl, styles = linkStyles)) {
                        append(bareUrl)
                    }
                } else {
                    withStyle(linkStyles.style!!) { append(bareUrl) }
                }
            }

            codeText.isNotEmpty() -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = colors.primary,
                        background = colors.primaryContainer.copy(alpha = 0.65f)
                    )
                ) {
                    append(" $codeText ")
                }
            }

            boldStar.isNotEmpty() || boldUnder.isNotEmpty() -> {
                val content = boldStar.ifEmpty { boldUnder }
                val boldColor = if (baseColor == colors.textSecondary) colors.textPrimary else baseColor
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        color = boldColor
                    )
                ) {
                    append(parseInlineMarkdown(content, colors, boldColor, uriHandler))
                }
            }

            strikeText.isNotEmpty() -> {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    append(parseInlineMarkdown(strikeText, colors, baseColor, uriHandler))
                }
            }

            italicText.isNotEmpty() -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(parseInlineMarkdown(italicText, colors, baseColor, uriHandler))
                }
            }
        }

        cursor = match.range.last + 1
    }

    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}
