package com.mohamedrejeb.ksoup.entities.text.translate

import com.mohamedrejeb.ksoup.entities.StringTranslator

/**
 * Helper subclass to StringTranslator to allow for translations that
 * will replace up to one character at a time.
 */
internal abstract class CodePointTranslator : StringTranslator() {
    override fun translate(input: String, offset: Int, stringBuilder: StringBuilder): Int {
        // Combine a surrogate pair into a single code point so that valid
        // supplementary characters (e.g. emoji) are treated as one code point
        // instead of two lone surrogates. Mirrors Character.codePointAt.
        val high = input[offset]
        val isSurrogatePair = high.isHighSurrogate() &&
            offset + 1 < input.length &&
            input[offset + 1].isLowSurrogate()
        val codePoint: Int = if (isSurrogatePair) {
            val low = input[offset + 1]
            0x10000 + ((high.code - 0xD800) shl 10) + (low.code - 0xDC00)
        } else {
            high.code
        }
        val consumed = translate(codePoint, stringBuilder)
        // Report the number of UTF-16 code units consumed so the driver loop
        // advances past the whole surrogate pair.
        return if (consumed) (if (isSurrogatePair) 2 else 1) else 0
    }

    /**
     * Translates the specified code point into another.
     *
     * @param codePoint Int character input to translate
     * @param stringBuilder StringBuilder to optionally push the translated output to
     * @return boolean as to whether translation occurred or not
     */
    abstract fun translate(codePoint: Int, stringBuilder: StringBuilder): Boolean
}