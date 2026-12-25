package com.kodsantai.neobrutalism.iconpack.core

import java.text.Normalizer
import java.util.Locale

private val MARKS = Regex("\\p{M}+")
private val SPACES = Regex("[\\s_]+")

// Letters that Unicode does not decompose into a base letter and an accent.
private val LETTERS = mapOf(
    'ø' to "o", 'ł' to "l", 'đ' to "d", 'ß' to "ss", 'æ' to "ae", 'œ' to "oe", 'ı' to "i",
)

/** Lower case, no accents, and underscores treated as spaces. */
fun searchKey(text: String): String {
    val lower = text.lowercase(Locale.ROOT)
    val plain = if (lower.all { it.code < 128 }) lower else {
        Normalizer.normalize(lower, Normalizer.Form.NFD).replace(MARKS, "")
            .map { LETTERS[it] ?: it.toString() }.joinToString("")
    }
    return plain.replace(SPACES, " ").trim()
}

private const val NO_MATCH = 3

/** 0 prefix, 1 start of a word, 2 anywhere, [NO_MATCH] otherwise. */
private fun rank(key: String, query: String): Int {
    var at = key.indexOf(query)
    if (at < 0) return NO_MATCH
    if (at == 0) return 0
    while (at > 0) {
        if (!key[at - 1].isLetterOrDigit()) return 1
        at = key.indexOf(query, at + 1)
    }
    return 2
}

internal fun IconEntry.rank(query: String) = searchKeys.minOf { rank(it, query) }.takeIf { it < NO_MATCH }
