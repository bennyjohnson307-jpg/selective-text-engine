package com.selectivetext.engine

import java.net.URLDecoder
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Base64

data class CodePointInfo(
    val codePoint: Int,
    val hex: String,
    val name: String,
    val category: String,
    val invisible: Boolean,
)

object Methods {
    fun normalize(s: String, form: Normalizer.Form): String = Normalizer.normalize(s, form)

    fun inspect(s: String): List<CodePointInfo> =
        s.codePoints().toArray().map { cp ->
            val type = Character.getType(cp)
            CodePointInfo(
                codePoint = cp,
                hex = "U+%04X".format(cp),
                name = Character.getName(cp) ?: "UNNAMED",
                category = categoryName(type),
                invisible = type == Character.FORMAT.toInt() ||
                    type == Character.CONTROL.toInt() ||
                    type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.SPACE_SEPARATOR.toInt() && cp != 0x20,
            )
        }

    private fun categoryName(type: Int): String = when (type) {
        Character.UPPERCASE_LETTER.toInt() -> "Letter, uppercase"
        Character.LOWERCASE_LETTER.toInt() -> "Letter, lowercase"
        Character.OTHER_LETTER.toInt() -> "Letter, other"
        Character.DECIMAL_DIGIT_NUMBER.toInt() -> "Number, digit"
        Character.SPACE_SEPARATOR.toInt() -> "Space"
        Character.FORMAT.toInt() -> "Format (invisible)"
        Character.CONTROL.toInt() -> "Control"
        Character.NON_SPACING_MARK.toInt() -> "Combining mark"
        Character.OTHER_PUNCTUATION.toInt() -> "Punctuation"
        else -> "Other (type $type)"
    }

    fun base64Encode(s: String): String = Base64.getEncoder().encodeToString(s.toByteArray(Charsets.UTF_8))
    fun base64Decode(s: String): String = String(Base64.getDecoder().decode(s.trim()), Charsets.UTF_8)

    fun hexEncode(s: String): String = s.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
    fun hexDecode(s: String): String {
        val clean = s.filter { !it.isWhitespace() }
        require(clean.length % 2 == 0) { "Hex text must have an even number of digits" }
        val bytes = ByteArray(clean.length / 2) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        return String(bytes, Charsets.UTF_8)
    }

    fun urlEncode(s: String): String = URLEncoder.encode(s, "UTF-8")
    fun urlDecode(s: String): String = URLDecoder.decode(s, "UTF-8")

    fun collapseSpaces(s: String): String = s.replace(Regex(" {2,}"), " ")
}
