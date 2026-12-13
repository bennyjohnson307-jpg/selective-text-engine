package com.selectivetext.engine

import java.text.Normalizer
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private val input = "Gskakdjsksisjsushwiakal widow aisjaojs www.googl.com"

    @Test
    fun selectionOnlyChangesSelectedPart_urlUntouched() {
        val sel = "Gskakdjsksisjsushwiakal widow aisjaojs"
        val r = RangeEditor.replaceRange(input, 0, sel.length) { it.uppercase() } as RangeEditor.Result.Ok
        assertEquals("GSKAKDJSKSISJSUSHWIAKAL WIDOW AISJAOJS www.googl.com", r.text)
        assertTrue(r.text.endsWith("www.googl.com"))
    }

    @Test
    fun middleSelectionKeepsSurroundingSpaces() {
        val t = "  keep this, change THAT, keep end.  "
        val s = t.indexOf("THAT")
        val r = RangeEditor.replaceRange(t, s, s + 4) { it.lowercase() } as RangeEditor.Result.Ok
        assertEquals("  keep this, change that, keep end.  ", r.text)
        assertEquals(t, r.original)
    }

    @Test
    fun invalidRangeIsRejected() {
        assertTrue(RangeEditor.replaceRange("abc", 2, 9) { it } is RangeEditor.Result.Error)
        assertTrue(RangeEditor.replaceRange("abc", 2, 2) { it } is RangeEditor.Result.Error)
        assertTrue(RangeEditor.replaceRange("abc", -1, 2) { it } is RangeEditor.Result.Error)
    }

    @Test
    fun normalizationDiffers() {
        val composed = "\u00E9"
        val decomposed = Methods.normalize(composed, Normalizer.Form.NFD)
        assertEquals(2, decomposed.length)
        assertEquals(composed, Methods.normalize(decomposed, Normalizer.Form.NFC))
    }

    @Test
    fun detectsInvisibleCharacters() {
        val info = Methods.inspect("a\u200Bb")
        assertEquals(3, info.size)
        assertTrue(info[1].invisible)
        assertFalse(info[0].invisible)
    }

    @Test
    fun encodingsRoundTrip() {
        val s = "Hello wörld 123"
        assertEquals(s, Methods.base64Decode(Methods.base64Encode(s)))
        assertEquals(s, Methods.hexDecode(Methods.hexEncode(s)))
        assertEquals(s, Methods.urlDecode(Methods.urlEncode(s)))
    }
}

class PhraseTest {
    private fun p(id: Long, t: String, m: MatchMode, on: Boolean = true) = Phrase(id, t, "", on, m)

    @Test
    fun exactCaseVsIgnoreCase() {
        val text = "Hello hello HELLO"
        assertEquals(1, PhraseMatcher.findMatches(text, listOf(p(1, "Hello", MatchMode.EXACT_CASE))).size)
        assertEquals(3, PhraseMatcher.findMatches(text, listOf(p(1, "hello", MatchMode.IGNORE_CASE))).size)
    }

    @Test
    fun wholeWordSkipsInsideWords() {
        val m = PhraseMatcher.findMatches("cat concatenate cat.", listOf(p(1, "cat", MatchMode.WHOLE_WORD)))
        assertEquals(listOf(0, 16), m.map { it.start })
    }

    @Test
    fun disabledPhraseIsIgnored() {
        assertTrue(PhraseMatcher.findMatches("abc", listOf(p(1, "abc", MatchMode.EXACT_CASE, on = false))).isEmpty())
    }

    @Test
    fun overlapsResolvedLongestFirst() {
        val m = PhraseMatcher.findMatches("new york city", listOf(p(1, "new york", MatchMode.IGNORE_CASE), p(2, "new", MatchMode.IGNORE_CASE)))
        assertEquals(1, m.size)
        assertEquals(8, m[0].end)
    }

    @Test
    fun replaceRangesLeavesEverythingElse() {
        val text = "aa bb aa www.x.com"
        val ranges = PhraseMatcher.findMatches(text, listOf(p(1, "aa", MatchMode.EXACT_CASE))).map { it.start to it.end }
        val r = RangeEditor.replaceRanges(text, ranges) { it.uppercase() } as RangeEditor.Result.Ok
        assertEquals("AA bb AA www.x.com", r.text)
    }

    @Test
    fun overlappingRangesRejected() {
        assertTrue(RangeEditor.replaceRanges("abcdef", listOf(0 to 3, 2 to 5)) { it } is RangeEditor.Result.Error)
    }
}
