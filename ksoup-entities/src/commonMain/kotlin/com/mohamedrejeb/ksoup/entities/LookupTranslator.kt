package com.mohamedrejeb.ksoup.entities

/**
 * Translates a value using a lookup table.
 *
 * @param lookupMap Map<String, String> table of translator
 * mappings
 */
internal class LookupTranslator(lookupMap: List<Pair<String, String>>) : StringTranslator() {
    /** The mapping to be used in translation.  */
    private val lookupMap: HashMap<String, String> = HashMap(lookupMap.size)

    /** Bit set of the first character of each key in the lookupMap.  */
    private val prefixSet: LongArray

    /** Bit set of the characters found after the first one in the keys: a match can't span other characters. */
    private val keyCharSet: LongArray

    /** The length of the shortest key in the lookupMap.  */
    private val shortest: Int

    /** The length of the longest key in the lookupMap.  */
    private val longest: Int

    init {
        var currentShortest = Int.MAX_VALUE
        var currentLongest = 0
        val prefixes = mutableSetOf<Char>()
        val keyChars = mutableSetOf<Char>()
        for ((key, value) in lookupMap) {
            this.lookupMap[key] = value
            prefixes.add(key[0])
            for (i in 1 until key.length) keyChars.add(key[i])
            currentShortest = minOf(currentShortest, key.length)
            currentLongest = maxOf(currentLongest, key.length)
        }
        prefixSet = prefixes.toBitSet()
        keyCharSet = keyChars.toBitSet()
        shortest = currentShortest
        longest = currentLongest
    }

    override fun translate(input: String, offset: Int, stringBuilder: StringBuilder): Int {
        // check if translation exists for the input at position offset
        if (!prefixSet.contains(input[offset])) return 0

        val limit = minOf(longest, input.length - offset)
        var max = 1
        while (max < limit && keyCharSet.contains(input[offset + max])) max++

        // implement greedy algorithm by trying maximum match first
        for (i in max downTo shortest) {
            val result = lookupMap[input.substring(offset, offset + i)]
            if (result != null) {
                stringBuilder.append(result)
                return i
            }
        }
        return 0
    }

    private fun Set<Char>.toBitSet(): LongArray {
        val bits = LongArray(((maxOrNull()?.code ?: 0) ushr 6) + 1)
        for (c in this) bits[c.code ushr 6] = bits[c.code ushr 6] or (1L shl c.code)
        return bits
    }

    private fun LongArray.contains(c: Char): Boolean {
        val i = c.code ushr 6
        return i < size && (this[i] ushr c.code) and 1L != 0L
    }
}
