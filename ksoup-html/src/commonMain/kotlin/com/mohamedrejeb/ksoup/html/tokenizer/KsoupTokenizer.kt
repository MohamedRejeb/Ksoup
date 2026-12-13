package com.mohamedrejeb.ksoup.html.tokenizer

import com.mohamedrejeb.ksoup.entities.KsoupEntities
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlOptions
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlParser

/**
 * KsoupTokenizer is an HTML Tokenizer which is able to receive HTML string,
 * breaks it up into individual tokens, and return those tokens with the [KsoupTokenizerCallbacks]
 *
 * @param options KsoupHtmlOptions
 *
 */
internal class KsoupTokenizer(
    options: KsoupHtmlOptions,
    private val callbacks: KsoupTokenizerCallbacks
) {
    private val xmlMode = options.xmlMode
    private val decodeEntities = options.decodeEntities

    /** The current state the tokenizer is in. */
    private var state = State.Text
    /** The read buffer. */
    private var buffer = ""
    /** The beginning of the section that is currently being read. */
    private var sectionStart = 0
    /** The index within the buffer that we are currently looking at. */
    private var index = 0
    /** The start of the last entity. */
    private var entityStart = 0
    /**
     * Some behavior, e.g., When decoding entities, is done while we are in another state.
     * This keeps track of the other state type.
     */
    private var baseState = State.Text
    /** For special parsing behavior inside script and style tags. */
    private var isSpecial = false
    /** Indicates whether the tokenizer has been paused. */
    public var running: Boolean = true
    /** The offset of the current buffer. */
    private var offset = 0

    fun reset() {
        this.state = State.Text
        this.buffer = ""
        this.sectionStart = 0
        this.index = 0
        this.baseState = State.Text
        this.currentSequence = null
        this.sequenceIndex = 0
        this.isSpecial = false
        this.running = true
        this.offset = 0
    }

    fun write(chunk: String) {
        if (this.state == State.InEntity) {
            // Keep the partial entity, it may be completed by this chunk.
            val entityOffset = this.entityStart - this.offset
            this.buffer = this.buffer.substring(entityOffset) + chunk
            this.offset = this.entityStart
        } else {
            this.offset += this.buffer.length
            this.buffer = chunk
        }
        this.parse()
    }

    fun end() {
        if (this.running) this.finish()
    }

    fun pause() {
        this.running = false
    }

    fun resume() {
        this.running = true
        if (this.index < this.buffer.length + this.offset) {
            this.parse()
        }
    }

    private fun stateText(c: Int) {
        val amp = if (this.decodeEntities) CharCodes.Amp else CharCodes.Lt
        val found = if (c == CharCodes.Lt || c == amp) c else this.fastForwardTo(CharCodes.Lt, amp)

        if (found == CharCodes.Lt) {
            if (this.index > this.sectionStart) {
                this.callbacks.onText(this.sectionStart, this.index)
            }
            this.state = State.BeforeTagName
            this.sectionStart = this.index
        } else if (found == CharCodes.Amp) {
            this.startEntity()
        }
    }

    private var currentSequence: IntArray? = null
    private var sequenceIndex = 0
    private fun stateSpecialStartSequence(c: Int) {
        val currentSequence = this.currentSequence ?: return

        val isEnd = this.sequenceIndex == currentSequence.size
        val isMatch = if (isEnd) {
            // If we are at the end of the sequence, make sure the tag name has ended
            isEndOfTagSection(c)
        } else {
            // Otherwise, do a case-insensitive comparison
            (c or 0x20) == currentSequence[this.sequenceIndex]
        }

        if (!isMatch) {
            this.isSpecial = false
        } else if (!isEnd) {
            this.sequenceIndex++
            return
        }

        this.sequenceIndex = 0
        this.state = State.InTagName

        this.stateInTagName(c)
    }

    /** Look for an end tag. For <title> tags, also decode entities. */
    private fun stateInSpecialTag(c: Int) {
        val currentSequence = this.currentSequence ?: return

        if (this.sequenceIndex == currentSequence.size) {
            if (c == CharCodes.Gt || isWhitespace(c)) {
                val endOfText = this.index - currentSequence.size

                if (this.sectionStart < endOfText) {
                    // Spoof the index so that reported locations match up.
                    val actualIndex = this.index
                    this.index = endOfText
                    this.callbacks.onText(this.sectionStart, endOfText)
                    this.index = actualIndex
                }

                this.isSpecial = false
                this.sectionStart = endOfText + 2 // Skip over the `</`
                this.stateInClosingTagName(c)
                return // We are done skip the rest of the function.
            }

            this.sequenceIndex = 0
        }

        if ((c or 0x20) == currentSequence[this.sequenceIndex]) {
            this.sequenceIndex += 1
        } else if (this.sequenceIndex == 0) {
            if (currentSequence === Sequences.TitleEnd || currentSequence === Sequences.TextareaEnd) {
                // We have to parse entities in <title> and <textarea> tags.
                if (this.decodeEntities && c == CharCodes.Amp) {
                    this.startEntity()
                }
            } else if (this.fastForwardTo(CharCodes.Lt)) {
                // Outside <title> tags, we can fast-forward.
                this.sequenceIndex = 1
            }
        } else {
            // If we see a `<`, set the sequence index to 1 useful for eg. `<</script>`.
            this.sequenceIndex = if (c == CharCodes.Lt) 1 else 0
        }
    }

    private fun stateCDATASequence(c: Int) {
        if (c == Sequences.Cdata[sequenceIndex]) {
            if (++sequenceIndex == Sequences.Cdata.size) {
                this.state = State.InCommentLike
                this.currentSequence = Sequences.CdataEnd
                this.sequenceIndex = 0
                this.sectionStart = index + 1
            }
        } else {
            this.sequenceIndex = 0
            this.state = State.InDeclaration
            this.stateInDeclaration(c) // Re-Consume the character
        }
    }

    /**
     * When we wait for one specific character, we can speed things up
     * by skipping through the buffer until we find it.
     *
     * @returns Whether the character was found.
     */
    private fun fastForwardTo(c: Int): Boolean = fastForwardTo(c, c) != -1

    /**
     * Like [fastForwardTo], but stops at either [a] or [b].
     *
     * @returns The character found, or -1.
     */
    private fun fastForwardTo(a: Int, b: Int): Int {
        val buffer = this.buffer
        val offset = this.offset
        while (this.index < buffer.length + offset) {
            val c = buffer[this.index - offset].code
            if (c == a || c == b) {
                return c
            }
            index++
        }

        /*
         * We increment the index at the end of the `parse` loop,
         * so set it to `buffer.length - 1` here.
         *
         * TODO: Refactor `parse` to increment index before calling states.
         */
        this.index = this.buffer.length + this.offset - 1

        return -1
    }

    /**
     * Comments and CDATA end with `-->` and `]]>`.
     *
     * Their common qualities are:
     * - Their end sequences have a distinct character they start with.
     * - That character is then repeated, so we have to check multiple repeats.
     * - All characters but the start character of the sequence can be skipped.
     */
    private fun stateInCommentLike(c: Int) {
        val currentSequence = this.currentSequence ?: return

        if (c == currentSequence[sequenceIndex]) {
            if (++sequenceIndex == currentSequence.size) {
                if (currentSequence === Sequences.CdataEnd) {
                    callbacks.onCData(sectionStart, index, 2)
                } else {
                    callbacks.onComment(sectionStart, index, 2)
                }

                sequenceIndex = 0
                sectionStart = index + 1
                state = State.Text
            }
        } else if (sequenceIndex == 0) {
            // Fast-forward to the first character of the sequence
            if (fastForwardTo(currentSequence[0])) {
                sequenceIndex = 1
            }
        } else if (c != currentSequence[sequenceIndex - 1]) {
            // Allow long sequences, e.g., --->, ]]>
            sequenceIndex = 0
        }
    }

    /**
     * HTML only allows ASCII alpha characters (a-z and A-Z) at the beginning of a tag name.
     *
     * XML allows a lot more characters here (@see https://www.w3.org/TR/REC-xml/#NT-NameStartChar).
     * We allow anything that wouldn't end the tag.
     */
    private fun isTagStartChar(c: Int): Boolean {
        return if (xmlMode) !isEndOfTagSection(c) else isASCIIAlpha(c)
    }

    /**
     * Check if `c` is a valid character of an HTML Entity.
     */
    private fun isInEntityChar(c: Int): Boolean {
        return isASCIIAlpha(c) || isDigit(c) || c == CharCodes.Semi ||
            (c == CharCodes.Number && this.index == this.entityStart + 1)
    }

    private fun startSpecial(sequence: IntArray, offset: Int) {
        this.isSpecial = true
        this.currentSequence = sequence
        this.sequenceIndex = offset
        this.state = State.SpecialStartSequence
    }

    private fun stateBeforeTagName(c: Int) {
        if (c == CharCodes.ExclamationMark) {
            state = State.BeforeDeclaration
            sectionStart = index + 1
        } else if (c == CharCodes.QuestionMark) {
            state = State.InProcessingInstruction
            sectionStart = index + 1
        } else if (isTagStartChar(c)) {
            // Lowercase the character
            val lower = c or 0x20
            sectionStart = index

            if (xmlMode) {
                state = State.InTagName
            } else if (lower == Sequences.ScriptEnd[2]) {
                this.state = State.BeforeSpecialS
            } else if (lower == Sequences.TitleEnd[2]) {
                this.state = State.BeforeSpecialT
            } else {
                this.state = State.InTagName
            }
        } else if (c == CharCodes.Slash) {
            state = State.BeforeClosingTagName
        } else {
            state = State.Text
            stateText(c)
        }
    }

    private fun stateInTagName(c: Int) {
        if (isEndOfTagSection(c)) {
            callbacks.onOpenTagName(sectionStart, index)
            sectionStart = -1
            state = State.BeforeAttributeName
            stateBeforeAttributeName(c)
        }
    }

    private fun stateBeforeClosingTagName(c: Int) {
        if (isWhitespace(c)) {
            // Ignore
        } else if (c == CharCodes.Gt) {
            state = State.Text
        } else {
            state = if (isTagStartChar(c)) {
                State.InClosingTagName
            } else {
                State.InSpecialComment
            }
            sectionStart = index
        }
    }

    private fun stateInClosingTagName(c: Int) {
        if (c == CharCodes.Gt || isWhitespace(c)) {
            callbacks.onCloseTag(sectionStart, index)
            sectionStart = -1
            state = State.AfterClosingTagName
            this.stateAfterClosingTagName(c)
        }
    }

    private fun stateAfterClosingTagName(c: Int) {
        // Skip everything until ">"
        if (c == CharCodes.Gt || this.fastForwardTo(CharCodes.Gt)) {
            this.state = State.Text
            this.sectionStart = this.index + 1
        }
    }

    private fun stateBeforeAttributeName(c: Int) {
        if (c == CharCodes.Gt) {
            this.callbacks.onOpenTagEnd(this.index)
            if (this.isSpecial) {
                this.state = State.InSpecialTag
                this.sequenceIndex = 0
            } else {
                this.state = State.Text
            }
            this.sectionStart = this.index + 1
        } else if (c == CharCodes.Slash) {
            this.state = State.InSelfClosingTag
        } else if (!isWhitespace(c)) {
            this.state = State.InAttributeName
            this.sectionStart = this.index
        }
    }

    private fun stateInSelfClosingTag(c: Int) {
        if (c == CharCodes.Gt) {
            this.callbacks.onSelfClosingTag(this.index)
            this.state = State.Text
            this.sectionStart = this.index + 1
            this.isSpecial = false // Reset special state, in case of self-closing special tags
        } else if (!isWhitespace(c)) {
            this.state = State.BeforeAttributeName
            this.stateBeforeAttributeName(c)
        }
    }

    private fun stateInAttributeName(c: Int) {
        if (c == CharCodes.Eq || isEndOfTagSection(c)) {
            this.callbacks.onAttribName(this.sectionStart, this.index)
            this.sectionStart = this.index
            this.state = State.AfterAttributeName
            this.stateAfterAttributeName(c)
        }
    }

    private fun stateAfterAttributeName(c: Int) {
        if (c == CharCodes.Eq) {
            this.state = State.BeforeAttributeValue
        } else if (c == CharCodes.Slash || c == CharCodes.Gt) {
            this.callbacks.onAttribEnd(KsoupHtmlParser.QuoteType.NoValue, this.sectionStart)
            this.sectionStart = -1
            this.state = State.BeforeAttributeName
            this.stateBeforeAttributeName(c)
        } else if (!isWhitespace(c)) {
            this.callbacks.onAttribEnd(KsoupHtmlParser.QuoteType.NoValue, this.sectionStart)
            this.state = State.InAttributeName
            this.sectionStart = this.index
        }
    }

    private fun stateBeforeAttributeValue(c: Int) {
        if (c == CharCodes.DoubleQuote) {
            this.state = State.InAttributeValueDq
            this.sectionStart = this.index + 1
        } else if (c == CharCodes.SingleQuote) {
            this.state = State.InAttributeValueSq
            this.sectionStart = this.index + 1
        } else if (!isWhitespace(c)) {
            this.sectionStart = this.index
            this.state = State.InAttributeValueNq
            this.stateInAttributeValueNoQuotes(c) // Re-Consume token
        }
    }

    private fun handleInAttributeValue(c: Int, quote: Int) {
        val amp = if (this.decodeEntities) CharCodes.Amp else quote
        val found = if (c == quote || c == amp) c else this.fastForwardTo(quote, amp)

        if (found == quote) {
            this.callbacks.onAttribData(this.sectionStart, this.index)
            this.sectionStart = -1
            this.callbacks.onAttribEnd(
                if (quote == CharCodes.DoubleQuote)
                    KsoupHtmlParser.QuoteType.Double
                else
                    KsoupHtmlParser.QuoteType.Single,
                this.index + 1
            )
            this.state = State.BeforeAttributeName
        } else if (found == CharCodes.Amp) {
            this.startEntity()
        }
    }
    private fun stateInAttributeValueDoubleQuotes(c: Int) {
        this.handleInAttributeValue(c, CharCodes.DoubleQuote)
    }
    private fun stateInAttributeValueSingleQuotes(c: Int) {
        this.handleInAttributeValue(c, CharCodes.SingleQuote)
    }
    private fun stateInAttributeValueNoQuotes(c: Int) {
        if (isWhitespace(c) || c == CharCodes.Gt) {
            this.callbacks.onAttribData(this.sectionStart, this.index)
            this.sectionStart = -1
            this.callbacks.onAttribEnd(KsoupHtmlParser.QuoteType.Unquoted, this.index)
            this.state = State.BeforeAttributeName
            this.stateBeforeAttributeName(c)
        } else if (this.decodeEntities && c == CharCodes.Amp) {
            this.startEntity()
        }
    }

    private fun stateBeforeDeclaration(c: Int) {
        if (c == CharCodes.OpeningSquareBracket) {
            this.state = State.CDATASequence
            this.sequenceIndex = 0
        } else {
            this.state = if (c == CharCodes.Dash)
                State.BeforeComment
            else
                State.InDeclaration
        }
    }

    private fun stateInDeclaration(c: Int) {
        if (c == CharCodes.Gt || this.fastForwardTo(CharCodes.Gt)) {
            this.callbacks.onDeclaration(this.sectionStart, this.index)
            this.state = State.Text
            this.sectionStart = this.index + 1
        }
    }

    private fun stateInProcessingInstruction(c: Int) {
        if (c == CharCodes.Gt || this.fastForwardTo(CharCodes.Gt)) {
            this.callbacks.onProcessingInstruction(this.sectionStart, this.index)
            this.state = State.Text
            this.sectionStart = this.index + 1
        }
    }

    private fun stateBeforeComment(c: Int) {
        if (c == CharCodes.Dash) {
            this.state = State.InCommentLike
            this.currentSequence = Sequences.CommentEnd
            // Allow short comments (eg. <!-->)
            this.sequenceIndex = 2
            this.sectionStart = this.index + 1
        } else {
            this.state = State.InDeclaration
        }
    }

    private fun stateInSpecialComment(c: Int) {
        currentSequence?.let { currentSequence ->
            if (c == CharCodes.Gt) {
                if (sequenceIndex == currentSequence.size - 1) {
                    callbacks.onComment(sectionStart, index - currentSequence.size + 1, 3)
                    sectionStart = -1
                    state = State.Text
                }
            } else if (c != currentSequence[sequenceIndex]) {
                state = State.InTagName
                stateInTagName(c) // Re-Consume the character
            }
        }
    }

    private fun stateBeforeSpecialS(c: Int) {
        when (c or 0x20) {
            Sequences.ScriptEnd[3] -> {
                this.startSpecial(Sequences.ScriptEnd, 4)
            }
            Sequences.StyleEnd[3] -> {
                this.startSpecial(Sequences.StyleEnd, 4)
            }
            else -> {
                this.state = State.InTagName
                this.stateInTagName(c) // Consume the token again
            }
        }
    }

    private fun stateBeforeSpecialT(c: Int) {
        when (c or 0x20) {
            Sequences.TitleEnd[3] -> {
                this.startSpecial(Sequences.TitleEnd, 4)
            }
            Sequences.TextareaEnd[3] -> {
                this.startSpecial(Sequences.TextareaEnd, 4)
            }
            else -> {
                this.state = State.InTagName
                this.stateInTagName(c) // Consume the token again
            }
        }
    }

    private fun startEntity() {
        this.baseState = this.state
        this.state = State.InEntity
        this.entityStart = this.index
    }

    private fun stateInEntity(c: Int) {
        if (c == CharCodes.Semi) {
            val entity = this.buffer.substring(this.entityStart - this.offset, this.index - this.offset + 1)
            val decoded = KsoupEntities.decodeHtml(entity)

            this.state = this.baseState
            // A known entity decodes to at most 2 chars, anything longer is an unknown entity
            // or a prefix match like `&ampx;`: keep it as text.
            if (decoded.length > 2 || decoded == entity) {
                this.index = this.entityStart
            } else {
                val consumed = this.index + 1 - this.entityStart
                var i = 0
                while (i < decoded.length) {
                    val high = decoded[i++]
                    if (high.isHighSurrogate() && i < decoded.length && decoded[i].isLowSurrogate()) {
                        emitCodePoint(0x10000 + ((high.code - 0xD800) shl 10) + (decoded[i++].code - 0xDC00), consumed)
                    } else {
                        emitCodePoint(high.code, consumed)
                    }
                }
            }
        }

        if (
            this.index + 1 - this.entityStart > LONGEST_HTML_ENTITY_LENGTH ||
            !isInEntityChar(c)
        ) {
            this.state = this.baseState
            this.index = this.entityStart
        }
    }

    /**
     * Remove data that has already been consumed from the buffer.
     */
    private fun cleanup() {
        // If we are inside text or attributes, emit what we already have.
        if (this.running && this.sectionStart != this.index) {
            if (
                this.state == State.Text ||
                (this.state == State.InSpecialTag && this.sequenceIndex == 0)
            ) {
                this.callbacks.onText(this.sectionStart, this.index)
                this.sectionStart = this.index
            } else if (
                this.state == State.InAttributeValueDq ||
                this.state == State.InAttributeValueSq ||
                this.state == State.InAttributeValueNq
            ) {
                this.callbacks.onAttribData(this.sectionStart, this.index)
                this.sectionStart = this.index
            }
        }
    }

    private fun shouldContinue(): Boolean {
        return this.index < this.buffer.length + this.offset && this.running
    }

    /**
     * Iterates through the buffer, calling the function corresponding to the current state.
     *
     * States that are more likely to be hit are higher up, as a performance improvement.
     */
    private fun parse() {
        while (this.shouldContinue()) {
            val c = this.buffer[this.index - this.offset].code
            when (this.state) {
                State.Text ->
                    this.stateText(c)
                State.SpecialStartSequence ->
                    this.stateSpecialStartSequence(c)
                State.InSpecialTag ->
                    this.stateInSpecialTag(c)
                State.CDATASequence ->
                    this.stateCDATASequence(c)
                State.InAttributeValueDq ->
                    this.stateInAttributeValueDoubleQuotes(c)
                State.InAttributeName ->
                    this.stateInAttributeName(c)
                State.InCommentLike ->
                    this.stateInCommentLike(c)
                State.InSpecialComment ->
                    this.stateInSpecialComment(c)
                State.BeforeAttributeName ->
                    this.stateBeforeAttributeName(c)
                State.InTagName ->
                    this.stateInTagName(c)
                State.InClosingTagName ->
                    this.stateInClosingTagName(c)
                State.BeforeTagName ->
                    this.stateBeforeTagName(c)
                State.AfterAttributeName ->
                    this.stateAfterAttributeName(c)
                State.InAttributeValueSq ->
                    this.stateInAttributeValueSingleQuotes(c)
                State.BeforeAttributeValue ->
                    this.stateBeforeAttributeValue(c)
                State.BeforeClosingTagName ->
                    this.stateBeforeClosingTagName(c)
                State.AfterClosingTagName ->
                    this.stateAfterClosingTagName(c)
                State.BeforeSpecialS ->
                    this.stateBeforeSpecialS(c)
                State.BeforeSpecialT ->
                    this.stateBeforeSpecialT(c)
                State.InAttributeValueNq ->
                    this.stateInAttributeValueNoQuotes(c)
                State.InSelfClosingTag ->
                    this.stateInSelfClosingTag(c)
                State.InDeclaration ->
                    this.stateInDeclaration(c)
                State.BeforeDeclaration ->
                    this.stateBeforeDeclaration(c)
                State.BeforeComment ->
                    this.stateBeforeComment(c)
                State.InProcessingInstruction ->
                    this.stateInProcessingInstruction(c)
                State.InEntity ->
                    this.stateInEntity(c)
            }
            this.index++
        }
        this.cleanup()
    }

    private fun finish() {
        if (this.state == State.InEntity) {
            // Todo remove entityDecoder
//            this.entityDecoder.end()
            this.state = this.baseState
        }

        this.handleTrailingData()

        this.callbacks.onEnd()
    }

    /** Handle any trailing data. */
    private fun handleTrailingData() {
        val endIndex = this.buffer.length + this.offset

        // If there is no remaining data, we are done.
        if (this.sectionStart >= endIndex) {
            return
        }

        if (this.state == State.InCommentLike) {
            if (this.currentSequence === Sequences.CdataEnd) {
                this.callbacks.onCData(this.sectionStart, endIndex, 0)
            } else {
                this.callbacks.onComment(this.sectionStart, endIndex, 0)
            }
        } else if (
            this.state == State.InTagName ||
            this.state == State.BeforeAttributeName ||
            this.state == State.BeforeAttributeValue ||
            this.state == State.AfterAttributeName ||
            this.state == State.InAttributeName ||
            this.state == State.InAttributeValueSq ||
            this.state == State.InAttributeValueDq ||
            this.state == State.InAttributeValueNq ||
            this.state == State.InClosingTagName ||
            this.state == State.InSelfClosingTag
        ) {
            /*
             * If we are currently in an opening or closing tag, us not calling the
             * respective callback signals that the tag should be ignored.
             */
        } else {
            this.callbacks.onText(this.sectionStart, endIndex)
        }
    }

    private fun emitCodePoint(cp: Int, consumed: Int) {
        if (
            this.baseState != State.Text &&
            this.baseState != State.InSpecialTag
        ) {
            if (this.sectionStart < this.entityStart) {
                this.callbacks.onAttribData(this.sectionStart, this.entityStart)
            }
            this.sectionStart = this.entityStart + consumed
            this.index = this.sectionStart - 1

            this.callbacks.onAttribEntity(cp)
        } else {
            if (this.sectionStart < this.entityStart) {
                this.callbacks.onText(this.sectionStart, this.entityStart)
            }
            this.sectionStart = this.entityStart + consumed
            this.index = this.sectionStart - 1

            this.callbacks.onTextEntity(cp, this.sectionStart)
        }
    }

    private object CharCodes {
        const val Tab = 0x9 // "\t"
        const val NewLine = 0xa // "\n"
        const val FormFeed = 0xc // "\f"
        const val CarriageReturn = 0xd // "\r"
        const val Space = 0x20 // " "
        const val ExclamationMark = 0x21 // "!"
        const val Number = 0x23 // "#"
        const val Amp = 0x26 // "&"
        const val SingleQuote = 0x27 // "'"
        const val DoubleQuote = 0x22 // '"'
        const val Dash = 0x2d // "-"
        const val Slash = 0x2f // "/"
        const val Zero = 0x30 // "0"
        const val Nine = 0x39 // "9"
        const val Semi = 0x3b // ";"
        const val Lt = 0x3c // "<"
        const val Eq = 0x3d // "="
        const val Gt = 0x3e // ">"
        const val QuestionMark = 0x3f // "?"
        const val UpperA = 0x41 // "A"
        const val LowerA = 0x61 // "a"
        const val UpperF = 0x46 // "F"
        const val LowerF = 0x66 // "f"
        const val UpperZ = 0x5a // "Z"
        const val LowerZ = 0x7a // "z"
        const val LowerX = 0x78 // "x"
        const val OpeningSquareBracket = 0x5b // "["
    }

    /** All the states the tokenizer can be in. */
    internal enum class State {
        Text,
        BeforeTagName, // After <
        InTagName,
        InSelfClosingTag,
        BeforeClosingTagName,
        InClosingTagName,
        AfterClosingTagName,

        // Attributes
        BeforeAttributeName,
        InAttributeName,
        AfterAttributeName,
        BeforeAttributeValue,
        InAttributeValueDq, // "
        InAttributeValueSq, // '
        InAttributeValueNq,

        // Declarations
        BeforeDeclaration, // !
        InDeclaration,

        // Processing instructions
        InProcessingInstruction, // ?

        // Comments & CDATA
        BeforeComment,
        CDATASequence,
        InSpecialComment,
        InCommentLike,

        // Special tags
        BeforeSpecialS, // Decide if we deal with `<script` or `<style`
        BeforeSpecialT, // Decide if we deal with `<title` or `<textarea`
        SpecialStartSequence,
        InSpecialTag,

        InEntity,
    }

    private object Sequences {
        val Cdata = intArrayOf(67, 68, 65, 84, 65, 91) // CDATA[

        val CdataEnd = intArrayOf(93, 93, 62) // ]]>

        val CommentEnd = intArrayOf(45, 45, 62) // `-->`

        val ScriptEnd = intArrayOf(60, 47, 115, 99, 114, 105, 112, 116) // `</script`

        val StyleEnd = intArrayOf(60, 47, 115, 116, 121, 108, 101) // `</style`

        val TitleEnd = intArrayOf(60, 47, 116, 105, 116, 108, 101) // `</title`

        val TextareaEnd = intArrayOf(60, 47, 116, 101, 120, 116, 97, 114, 101, 97) // `</textarea`
    }

    private companion object {
        const val LONGEST_HTML_ENTITY_LENGTH = "&CounterClockwiseContourIntegral;".length

        /**
         * Returns true if the given code point is a whitespace character.
         * [See this link](https://html.spec.whatwg.org/multipage/syntax.html#whitespace) for reference.
         *
         * @param c The code point to check.
         * @return True if the code point is a whitespace character.
         */
        fun isWhitespace(c: Int): Boolean {
            return (
                c == CharCodes.Space ||
                c == CharCodes.NewLine ||
                c == CharCodes.Tab ||
                c == CharCodes.FormFeed ||
                c == CharCodes.CarriageReturn
            )
        }

        fun isEndOfTagSection(c: Int): Boolean {
            return c == CharCodes.Slash || c == CharCodes.Gt || isWhitespace(c)
        }

        /**
         * Returns true if the given code point is a valid character for a tag name.
         * [See this link](https://html.spec.whatwg.org/multipage/syntax.html#tag-name-state) for reference.
         *
         * @param c The code point to check.
         * @return True if the code point is a valid character for a tag name.
         */
        fun isASCIIAlpha(c: Int): Boolean {
            return (
                (c >= CharCodes.LowerA && c <= CharCodes.LowerZ) ||
                (c >= CharCodes.UpperA && c <= CharCodes.UpperZ)
            )
        }

        /**
         * Returns true if the given code point is a valid character for a tag name.
         * [See this link](https://html.spec.whatwg.org/multipage/syntax.html#tag-name-state) for reference.
         *
         * @param c The code point to check.
         * @return True if the code point is a valid digit.
         */
        fun isDigit(c: Int): Boolean {
            return c >= CharCodes.Zero && c <= CharCodes.Nine
        }
    }

}
