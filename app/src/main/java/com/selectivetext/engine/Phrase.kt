package com.selectivetext.engine

enum class MatchMode(val label: String) {
    EXACT_CASE("Exact (case-sensitive)"),
    IGNORE_CASE("Ignore case"),
    WHOLE_WORD("Whole word"),
}

data class Phrase(
    val id: Long,
    val text: String,
    val category: String,
    val enabled: Boolean,
    val mode: MatchMode,
)

data class Match(val start: Int, val end: Int, val phraseId: Long)

object PhraseMatcher {
    /** Finds non-overlapping matches of enabled phrases. Earlier start wins; on a tie the longer match wins. */
    fun findMatches(text: String, phrases: List<Phrase>): List<Match> {
        val all = mutableListOf<Match>()
        for (p in phrases) {
            if (!p.enabled || p.text.isEmpty()) continue
            val ignoreCase = p.mode != MatchMode.EXACT_CASE
            var from = 0
            while (true) {
                val i = text.indexOf(p.text, from, ignoreCase)
                if (i < 0) break
                val e = i + p.text.length
                if (p.mode != MatchMode.WHOLE_WORD || isWholeWord(text, i, e)) all += Match(i, e, p.id)
                from = i + 1
            }
        }
        val sorted = all.sortedWith(compareBy<Match> { it.start }.thenByDescending { it.end })
        val result = mutableListOf<Match>()
        var lastEnd = -1
        for (m in sorted) {
            if (m.start >= lastEnd) {
                result += m
                lastEnd = m.end
            }
        }
        return result
    }

    private fun isWholeWord(text: String, s: Int, e: Int): Boolean {
        val before = s == 0 || !text[s - 1].isLetterOrDigit()
        val after = e == text.length || !text[e].isLetterOrDigit()
        return before && after
    }
}
