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
