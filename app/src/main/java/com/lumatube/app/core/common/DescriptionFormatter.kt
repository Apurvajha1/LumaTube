package com.lumatube.app.core.common

import android.net.Uri
import androidx.core.text.HtmlCompat

data class DescriptionLink(
    val url: String,
    val domain: String,
    val displayPath: String
)

/**
 * Cleans raw YouTube / NewPipe HTML descriptions into readable plain text
 * and extracts valid URLs (with clean domain/path labels), paragraphs, and seekable timestamps.
 */
object DescriptionFormatter {
    private val BR_REGEX = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
    private val ANCHOR_REGEX = Regex(
        """<a\s+[^>]*href=["']([^"']+)["'][^>]*>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val URL_REGEX = Regex("""https?://[^\s"'<>]+""")
    private val TIMESTAMP_REGEX = Regex("""\b(?:(\d{1,2}):)?(\d{1,2}):(\d{2})\b""")
    private val MULTI_NEWLINE_REGEX = Regex("""\n{3,}""")

    fun clean(raw: String): String {
        if (raw.isBlank()) return ""
        val anchorsNormalized = ANCHOR_REGEX.replace(raw) { match ->
            val href = match.groupValues[1].trim()
            val label = match.groupValues[2].trim()
            if (href.startsWith("http://") || href.startsWith("https://")) {
                if (label.isBlank() || label.contains("...") || label.contains("\u2026") || label.startsWith("http")) {
                    href
                } else {
                    "\$label (\$href)"
                }
            } else {
                label
            }
        }
        val withLineBreaks = BR_REGEX.replace(anchorsNormalized, "\n")
        val decoded = runCatching {
            HtmlCompat.fromHtml(withLineBreaks, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
        }.getOrElse {
            withLineBreaks
        }
        return decoded
            .replace("\u00A0", " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }

    fun extractLinks(cleanText: String, limit: Int = 15): List<String> =
        URL_REGEX.findAll(cleanText)
            .map { it.value.trimEnd('.', ',', ')', ']', ';', ':') }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
            .take(limit)
            .toList()

    fun formatLink(url: String): DescriptionLink {
        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        val host = parsed?.host?.removePrefix("www.")?.removePrefix("m.").orEmpty().ifBlank { "Link" }
        val rawPath = parsed?.path?.trim('/').orEmpty()
        val displayPath = when {
            rawPath.isBlank() -> host
            rawPath.length > 36 -> "\$host/\${rawPath.take(33)}…"
            else -> "\$host/\$rawPath"
        }
        return DescriptionLink(
            url = url,
            domain = host,
            displayPath = displayPath
        )
    }

    fun splitParagraphs(cleanText: String): List<String> =
        cleanText
            .split(Regex("""\n{2,}"""))
            .map { block ->
                URL_REGEX.replace(block) { match ->
                    formatLink(match.value.trimEnd('.', ',', ')', ']', ';', ':')).displayPath
                }.trim()
            }
            .filter { it.isNotBlank() }

    fun extractTimestamps(cleanText: String, limit: Int = 24): List<Pair<String, Long>> =
        TIMESTAMP_REGEX.findAll(cleanText)
            .map { m ->
                val h = m.groupValues[1].toLongOrNull() ?: 0L
                val min = m.groupValues[2].toLongOrNull() ?: 0L
                val sec = m.groupValues[3].toLongOrNull() ?: 0L
                val ms = (h * 3600L + min * 60L + sec) * 1000L
                m.value to ms
            }
            .distinctBy { it.second }
            .take(limit)
            .toList()
}
