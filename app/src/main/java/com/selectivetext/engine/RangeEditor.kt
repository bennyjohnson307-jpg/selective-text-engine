package com.selectivetext.engine

/** Safe range-based replacement: only [start, end) is touched; everything else is copied as-is. */
object RangeEditor {
    sealed class Result {
        data class Ok(val text: String, val original: String) : Result()
        data class Error(val reason: String) : Result()
    }

    fun replaceRange(text: String, start: Int, end: Int, transform: (String) -> String): Result {
        if (start < 0 || end > text.length || start >= end) {
            return Result.Error("Invalid selection range ($start, $end) for text of length ${text.length}")
        }
        val selected = text.substring(start, end)
        val processed = transform(selected)
        return Result.Ok(text.substring(0, start) + processed + text.substring(end), text)
    }
}
