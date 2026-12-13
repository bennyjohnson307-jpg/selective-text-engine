package com.selectivetext.engine

/** Safe range-based replacement: only the given ranges are touched; everything else is copied as-is. */
object RangeEditor {
    sealed class Result {
        data class Ok(val text: String, val original: String) : Result()
        data class Error(val reason: String) : Result()
    }

    fun replaceRange(text: String, start: Int, end: Int, transform: (String) -> String): Result =
        replaceRanges(text, listOf(start to end), transform)

    /** Ranges are [start, end) pairs; they must be inside the text and must not overlap. */
    fun replaceRanges(text: String, ranges: List<Pair<Int, Int>>, transform: (String) -> String): Result {
        if (ranges.isEmpty()) return Result.Error("Nothing to process")
        val sorted = ranges.sortedBy { it.first }
        var lastEnd = 0
        for ((s, e) in sorted) {
            if (s < 0 || e > text.length || s >= e) {
                return Result.Error("Invalid range ($s, $e) for text of length ${text.length}")
            }
            if (s < lastEnd) return Result.Error("Overlapping ranges")
            lastEnd = e
        }
        val sb = StringBuilder()
        var pos = 0
        for ((s, e) in sorted) {
            sb.append(text, pos, s)
            sb.append(transform(text.substring(s, e)))
            pos = e
        }
        sb.append(text, pos, text.length)
        return Result.Ok(sb.toString(), text)
    }
}
