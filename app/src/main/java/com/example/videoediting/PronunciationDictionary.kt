package com.example.videoediting

import java.io.File
import java.nio.charset.StandardCharsets

/** One ordered source-text to spoken-text replacement rule. */
internal data class PronunciationRule(
    val source: String,
    val spoken: String
)

/**
 * Parses the QuickEdit UTF-8 dictionary format:
 *
 *   source text=spoken pronunciation
 *
 * Blank lines and lines whose first non-whitespace character is '#' are ignored.
 * The first '=' separates the source from the pronunciation, so the pronunciation
 * may itself contain '=' characters. Rules are intentionally kept in file order.
 */
internal object PronunciationDictionary {
    fun parseUtf8(text: String): List<PronunciationRule> = buildList {
        text.lineSequence().forEach { rawLine ->
            val line = rawLine.removePrefix("\uFEFF").trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            val separator = line.indexOf('=')
            if (separator <= 0) return@forEach
            val source = line.substring(0, separator).trim()
            val spoken = line.substring(separator + 1).trim()
            if (source.isNotEmpty()) add(PronunciationRule(source, spoken))
        }
    }

    fun readUtf8(file: File): List<PronunciationRule> {
        if (!file.isFile || file.length() <= 0L) return emptyList()
        return parseUtf8(file.readText(StandardCharsets.UTF_8))
    }

    /** Apply rules from top to bottom; later rules see earlier replacements. */
    fun apply(text: String, rules: List<PronunciationRule>): String =
        rules.fold(text) { current, rule -> current.replace(rule.source, rule.spoken) }
}
