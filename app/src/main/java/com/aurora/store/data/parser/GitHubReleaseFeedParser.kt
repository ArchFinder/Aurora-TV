/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.parser

import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

object GitHubReleaseFeedParser {

    data class ReleaseEntry(
        val tag: String,
        val releaseUrl: String,
        val changelog: String,
        val published: String = ""
    )

    private const val TAG_MARKER = "/tag/"

    private val LINE_BREAK =
        Regex("</?(?:p|li|ul|ol|h[1-6]|div|blockquote|tr)\\s*>", RegexOption.IGNORE_CASE)
    private val BR = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val STRONG_OPEN = Regex("<strong\\s*>", RegexOption.IGNORE_CASE)
    private val STRONG_CLOSE = Regex("</strong\\s*>", RegexOption.IGNORE_CASE)
    private val ANY_TAG = Regex("<[^>]*>")
    private val ALLOWED_TAG = Regex("<(?:br\\s*/?|/?b)>", RegexOption.IGNORE_CASE)
    private val HORIZONTAL_SPACE = Regex("[ \\t]+")
    private val NUMERIC_ENTITY = Regex("&#(x[0-9a-fA-F]+|[0-9]+);")

    private val NAMED_ENTITIES = listOf(
        "nbsp" to " ",
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "hellip" to "…",
        "mdash" to "—",
        "ndash" to "–"
    )

    fun parse(xml: String, maxEntries: Int = 5, maxChangelogChars: Int = 3000): List<ReleaseEntry> {
        val parser = XmlPullParserFactory.newInstance()
            .apply { isNamespaceAware = false }
            .newPullParser()
        parser.setInput(StringReader(xml))

        val entries = mutableListOf<ReleaseEntry>()
        var depth = 0
        var inEntry = false
        var capture: String? = null
        var releaseUrl: String? = null
        var content: String? = null
        var published: String? = null

        while (entries.size < maxEntries && parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> {
                    depth++
                    if (depth == 2 && parser.name.equals("entry", ignoreCase = true)) {
                        inEntry = true
                        releaseUrl = null
                        content = null
                        published = null
                    } else if (inEntry && depth == 3) {
                        when {
                            parser.name.equals("link", ignoreCase = true) &&
                                parser.getAttributeValue(null, "rel")
                                    ?.equals("alternate", ignoreCase = true) == true -> {
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                if (href.startsWith("https://github.com/") &&
                                    href.contains(TAG_MARKER)
                                ) {
                                    releaseUrl = href
                                }
                            }

                            parser.name.equals("content", ignoreCase = true) -> capture = "content"
                            parser.name.equals("updated", ignoreCase = true) ->
                                capture = "published"
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    when (capture) {
                        "content" -> content = (content.orEmpty()) + parser.text
                        "published" -> published = (published.orEmpty()) + parser.text
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (capture == "content" && parser.name.equals("content", ignoreCase = true)) {
                        capture = null
                    }
                    if (capture == "published" &&
                        parser.name.equals("updated", ignoreCase = true)
                    ) {
                        capture = null
                    }
                    if (inEntry && depth == 2 && parser.name.equals("entry", ignoreCase = true)) {
                        val url = releaseUrl.orEmpty()
                        val tag = tagFrom(url)
                        val notes = sanitizeChangelog(content.orEmpty(), maxChangelogChars)
                        if (tag.isNotBlank() && notes.isNotBlank()) {
                            entries += ReleaseEntry(
                                tag = tag,
                                releaseUrl = url,
                                changelog = notes,
                                published = formatPublished(published.orEmpty())
                            )
                        }
                        inEntry = false
                    }
                    depth--
                }

                XmlPullParser.END_DOCUMENT -> Unit
                else -> Unit
            }
        }

        return entries
    }

    private fun formatPublished(raw: String): String {
        val value = raw.trim().substringBefore(".")
        if (!value.endsWith("Z")) return ""
        val sourceFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
        val timestamp = runCatching { sourceFormat.parse(value) }.getOrNull() ?: return ""
        val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
        return displayFormat.format(timestamp)
    }

    private fun tagFrom(releaseUrl: String): String {
        val marker = releaseUrl.indexOf(TAG_MARKER)
        if (marker < 0) return ""
        return decodeEntities(
            releaseUrl.substring(marker + TAG_MARKER.length)
                .substringBefore("?")
                .substringBefore("#")
                .trim()
        )
    }

    fun sanitizeChangelog(raw: String, maxChars: Int = 3000): String {
        var text = BR.replace(raw, "\n")
        text = LINE_BREAK.replace(text, "\n")
        text = STRONG_OPEN.replace(text, "<b>")
        text = STRONG_CLOSE.replace(text, "</b>")
        text = ANY_TAG.replace(text) { match ->
            if (ALLOWED_TAG.matches(match.value)) match.value else ""
        }
        text = decodeEntities(text)

        val lines = text.lineSequence()
            .map { HORIZONTAL_SPACE.replace(it, " ").trim() }
            .filter { it.isNotBlank() }
            .take(12)
            .toList()

        var result = lines.joinToString("<br>")
        if (result.length > maxChars) {
            var trimmed = result.take(maxChars - 1)
            val lastTag = trimmed.lastIndexOf('<')
            if (lastTag >= 0 && !trimmed.substring(lastTag).contains('>')) {
                trimmed = trimmed.substring(0, lastTag)
            }
            result = trimmed.trimEnd() + "…"
        }
        return result
    }

    private fun decodeEntities(input: String): String {
        var output = input
        NAMED_ENTITIES.forEach { (name, value) ->
            output = output.replace("&$name;", value, ignoreCase = true)
        }
        output = NUMERIC_ENTITY.replace(output) { match ->
            val body = match.groupValues[1]
            val codePoint = if (body.startsWith("x", ignoreCase = true)) {
                body.substring(1).toIntOrNull(16)
            } else {
                body.toIntOrNull()
            }
            codePoint?.let { String(Character.toChars(it)) }.orEmpty()
        }
        return output
    }
}
