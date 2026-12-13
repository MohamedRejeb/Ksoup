package com.mohamedrejeb.ksoup.html.parser

public interface KsoupHtmlHandler {

    public fun onParserInit(ksoupHtmlParser: KsoupHtmlParser) {}

    /**
     * Reset the handler back to starting state
     */
    public fun onReset() {}

    /**
     * Signal that the parser is done parsing the document
     */
    public fun onEnd() {}

    public fun onError(error: Exception) {}

    public fun onCloseTag(name: String, isImplied: Boolean) {}

    /**
     * Called when a tag is closed, with the attributes of its opening tag.
     * By default, it calls [onCloseTag] without the attributes.
     *
     * @param name The name of the tag
     * @param attributes The attributes of the opening tag
     * @param isImplied Whether the tag is closed implicitly (e.g. a `<li>` closed by the next `<li>`)
     */
    public fun onCloseTag(name: String, attributes: Map<String, String>, isImplied: Boolean) {
        onCloseTag(name, isImplied)
    }

    public fun onOpenTagName(name: String) {}

    /**
     *
     * @param name The name of the attribute
     * @param value The value of the attribute
     * @param quote The quotes used around the attribute. `null` if the attribute has no quotes around the value or if the attribute has no value.
     */
    public fun onAttribute(
        name: String,
        value: String,
        quote: String? = null,
    ) {}

    public fun onOpenTag(
        name: String,
        attributes: Map<String, String>,
        isImplied: Boolean,
    ) {}

    public fun onText(text: String) {}

    public fun onComment(comment: String) {}

    public fun onCDataStart() {}

    public fun onCDataEnd() {}

    public fun onCommentEnd() {}

    public fun onProcessingInstruction(
        name: String,
        data: String,
    ) {}

    public object Default : KsoupHtmlHandler

    /**
     * Builds a [KsoupHtmlHandler] from lambdas. Setting the same callback twice keeps the last one.
     */
    public class Builder {

        private var onParserInit: ((KsoupHtmlParser) -> Unit)? = null
        private var onReset: (() -> Unit)? = null
        private var onEnd: (() -> Unit)? = null
        private var onError: ((Exception) -> Unit)? = null
        private var onCloseTag: ((String, Map<String, String>, Boolean) -> Unit)? = null
        private var onOpenTagName: ((String) -> Unit)? = null
        private var onAttribute: ((String, String, String?) -> Unit)? = null
        private var onOpenTag: ((String, Map<String, String>, Boolean) -> Unit)? = null
        private var onText: ((String) -> Unit)? = null
        private var onComment: ((String) -> Unit)? = null
        private var onCDataStart: (() -> Unit)? = null
        private var onCDataEnd: (() -> Unit)? = null
        private var onCommentEnd: (() -> Unit)? = null
        private var onProcessingInstruction: ((String, String) -> Unit)? = null

        public fun onParserInit(block: (ksoupHtmlParser: KsoupHtmlParser) -> Unit): Builder {
            onParserInit = block
            return this
        }

        public fun onReset(block: () -> Unit): Builder {
            onReset = block
            return this
        }

        public fun onEnd(block: () -> Unit): Builder {
            onEnd = block
            return this
        }

        public fun onError(block: (error: Exception) -> Unit): Builder {
            onError = block
            return this
        }

        public fun onCloseTag(block: (name: String, isImplied: Boolean) -> Unit): Builder {
            onCloseTag = { name, _, isImplied -> block(name, isImplied) }
            return this
        }

        public fun onCloseTag(block: (name: String, attributes: Map<String, String>, isImplied: Boolean) -> Unit): Builder {
            onCloseTag = block
            return this
        }

        public fun onOpenTagName(block: (name: String) -> Unit): Builder {
            onOpenTagName = block
            return this
        }

        public fun onAttribute(block: (name: String, value: String, quote: String?) -> Unit): Builder {
            onAttribute = block
            return this
        }

        public fun onOpenTag(block: (name: String, attributes: Map<String, String>, isImplied: Boolean) -> Unit): Builder {
            onOpenTag = block
            return this
        }

        public fun onText(block: (text: String) -> Unit): Builder {
            onText = block
            return this
        }

        public fun onComment(block: (comment: String) -> Unit): Builder {
            onComment = block
            return this
        }

        public fun onCDataStart(block: () -> Unit): Builder {
            onCDataStart = block
            return this
        }

        public fun onCDataEnd(block: () -> Unit): Builder {
            onCDataEnd = block
            return this
        }

        public fun onCommentEnd(block: () -> Unit): Builder {
            onCommentEnd = block
            return this
        }

        public fun onProcessingInstruction(block: (name: String, data: String) -> Unit): Builder {
            onProcessingInstruction = block
            return this
        }

        public fun build(): KsoupHtmlHandler {
            val onParserInit = onParserInit
            val onReset = onReset
            val onEnd = onEnd
            val onError = onError
            val onCloseTag = onCloseTag
            val onOpenTagName = onOpenTagName
            val onAttribute = onAttribute
            val onOpenTag = onOpenTag
            val onText = onText
            val onComment = onComment
            val onCDataStart = onCDataStart
            val onCDataEnd = onCDataEnd
            val onCommentEnd = onCommentEnd
            val onProcessingInstruction = onProcessingInstruction

            return object : KsoupHtmlHandler {
            override fun onParserInit(ksoupHtmlParser: KsoupHtmlParser) {
                onParserInit?.invoke(ksoupHtmlParser)
            }

            override fun onReset() {
                onReset?.invoke()
            }

            override fun onEnd() {
                onEnd?.invoke()
            }

            override fun onError(error: Exception) {
                onError?.invoke(error)
            }

            override fun onCloseTag(name: String, attributes: Map<String, String>, isImplied: Boolean) {
                onCloseTag?.invoke(name, attributes, isImplied)
            }

            override fun onOpenTagName(name: String) {
                onOpenTagName?.invoke(name)
            }

            override fun onAttribute(name: String, value: String, quote: String?) {
                onAttribute?.invoke(name, value, quote)
            }

            override fun onOpenTag(name: String, attributes: Map<String, String>, isImplied: Boolean) {
                onOpenTag?.invoke(name, attributes, isImplied)
            }

            override fun onText(text: String) {
                onText?.invoke(text)
            }

            override fun onComment(comment: String) {
                onComment?.invoke(comment)
            }

            override fun onCDataStart() {
                onCDataStart?.invoke()
            }

            override fun onCDataEnd() {
                onCDataEnd?.invoke()
            }

            override fun onCommentEnd() {
                onCommentEnd?.invoke()
            }

            override fun onProcessingInstruction(name: String, data: String) {
                onProcessingInstruction?.invoke(name, data)
            }
            }
        }

    }

}
