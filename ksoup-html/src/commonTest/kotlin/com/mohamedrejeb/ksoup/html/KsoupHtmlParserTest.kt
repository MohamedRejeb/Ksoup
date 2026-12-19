package com.mohamedrejeb.ksoup.html

import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlHandler
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlParser
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KsoupHtmlParserTest {

    private fun runHtmlTest(
        input: String,
        options: KsoupHtmlOptions = KsoupHtmlOptions.Default,
        expectedString: String? = null,
        expectedOpenTags: List<String>,
        expectedComment: String? = null
    ) {
        val openTagsList = mutableListOf<String>()
        val unclosedTagList = mutableListOf<String>()
        var string = ""
        var comment = ""
        val handler = KsoupHtmlHandler
            .Builder()
            .onOpenTag { name, _, _ ->
                openTagsList.add(name)
                unclosedTagList.add(name)
            }
            .onText {  text ->
                if (text.isBlank()) return@onText
                if (unclosedTagList.lastOrNull() == "style") return@onText
                if (unclosedTagList.lastOrNull() == "script") return@onText
                if (unclosedTagList.lastOrNull() == "link") return@onText
                if (unclosedTagList.lastOrNull() == "meta") return@onText

                string += text
            }
            .onCloseTag { name, _ ->
                unclosedTagList.removeLastOrNull()?.let {
                    assertEquals(
                        it,
                        name
                    )
                }
            }
            .onComment {
                comment += it
            }
            .build()

        val ksoupHtmlParser = KsoupHtmlParser(
            handler = handler,
            options = options,
        )
        ksoupHtmlParser.write(input)
        ksoupHtmlParser.end()


        assertEquals(
            expectedOpenTags,
            openTagsList
        )
        expectedString?.let {
            assertEquals(
                it,
                string
            )
        }
        expectedComment?.let {
            assertEquals(
                it,
                comment
            )
        }
    }

    @Test
    fun testEmptyHTML() {
        runHtmlTest(
            input = "",
            expectedOpenTags = emptyList(),
        )
    }

    @Test
    fun testSelfClosingTag() {
        runHtmlTest(
            input = "<img src=\"image.jpg\" alt=\"Image\">",
            expectedString = "",
            expectedOpenTags = listOf("img"),
        )
    }

    @Test
    fun testSimpleParagraph() {
        runHtmlTest(
            input = "<p>Hello, world!</p>",
            expectedString = "Hello, world!",
            expectedOpenTags = listOf("p"),
        )
    }

    @Test
    fun testNestedElements() {
        runHtmlTest(
            input =
                """
                    <div>
                        <p>Nested paragraph</p>
                        <ul>
                            <li>Item 1</li>
                            <li>Item 2</li>
                        </ul>
                    </div>
                """.trimIndent(),
            expectedString = "Nested paragraphItem 1Item 2",
            expectedOpenTags = listOf("div", "p", "ul", "li", "li"),
        )
    }

    @Test
    fun testParallelElements() {
        runHtmlTest(
            input =
                """
                    <div>
                        <h1>Title</h1>
                        <p>Paragraph 1</p>
                        <p>Paragraph 2</p>
                    </div>
                """.trimIndent(),
            expectedString = "TitleParagraph 1Paragraph 2",
            expectedOpenTags = listOf("div", "h1", "p", "p"),
        )
    }

    @Test
    fun testComplexStructureWithVariousElements() {
        runHtmlTest(
            input =
                """
                    <div>
                        <header>
                            <h1>Title</h1>
                        </header>
                        <nav>
                            <ul>
                                <li>Home</li>
                                <li>About</li>
                                <li>Contact</li>
                            </ul>
                        </nav>
                        <section>
                            <h2>Content Section</h2>
                            <p>Lorem ipsum dolor sit amet, consectetur adipiscing elit.</p>
                            <div>
                                <h3>Subsection</h3>
                                <p>Subsection content</p>
                            </div>
                        </section>
                        <footer>
                            <p>&copy; 2023 My Website</p>
                        </footer>
                    </div>
                """.trimIndent(),
            expectedString = "TitleHomeAboutContactContent SectionLorem ipsum dolor sit amet, consectetur adipiscing elit.SubsectionSubsection content© 2023 My Website",
            expectedOpenTags = listOf(
                "div", "header", "h1", "nav", "ul", "li", "li", "li", "section", "h2",
                "p", "div", "h3", "p", "footer", "p",
            ),
        )
    }

    @Test
    fun testMultipleNestedElements() {
        runHtmlTest(
            input = """
            <div>
                <header>
                    <h1>Title</h1>
                    <p>Subtitle</p>
                </header>
                <main>
                    <section>
                        <h2>Section Title</h2>
                        <p>Section Content</p>
                    </section>
                    <section>
                        <h2>Another Section</h2>
                        <p>More Content</p>
                    </section>
                </main>
                <footer>
                    <p>&copy; 2023 My Website</p>
                </footer>
            </div>
        """.trimIndent(),
            expectedString = "TitleSubtitleSection TitleSection ContentAnother SectionMore Content© 2023 My Website",
            expectedOpenTags = listOf(
                "div", "header", "h1", "p", "main", "section", "h2", "p",
                "section", "h2", "p", "footer", "p"
            ),
        )
    }

    @Test
    fun testHTMLWithInlineJavaScriptAndCSS() {
        runHtmlTest(
            input = """
            <html>
                <head>
                    <title>My Web Page</title>
                    <style>
                        .my-class {
                            color: blue;
                            font-weight: bold;
                        }
                    </style>
                </head>
                <body>
                    <h1 class="my-class">Welcome!</h1>
                    <p>This is my web page.</p>
                    <script>
                        function showMessage() {
                            alert('Hello, world!');
                        }
                    </script>
                </body>
            </html>
        """.trimIndent(),
            expectedString = "My Web PageWelcome!This is my web page.",
            expectedOpenTags = listOf(
                "html", "head", "title", "style", "body", "h1", "p", "script"
            ),
        )
    }

    @Test
    fun entityTest1() {
        runHtmlTest(
            input = "<p>&ampa hhh &amp fsdfsdf &amp <!--Test Comment--></p>",
            expectedOpenTags = listOf("p"),
            expectedString = "&ampa hhh &amp fsdfsdf &amp ",
            expectedComment = "Test Comment"
        )
    }

    @Test
    fun testWrongHtml1() {
        runHtmlTest(
            input = "<p>&ampa hhh</p><a>dude<a/",
            expectedOpenTags = listOf("p", "a"),
            expectedString = "&ampa hhhdude",
        )
    }

    @Test
    fun testWrongHtml2() {
        runHtmlTest(
            input = "<p>&ampa hhh</p><a>dude</a> test<br/",
            expectedOpenTags = listOf("p", "a"),
            expectedString = "&ampa hhhdude test",
        )
    }

    @Test
    fun testWrongHtml3() {
        runHtmlTest(
            input = """<html><body>First line<br/>Second line</body></html>""",
            expectedOpenTags = listOf("html", "body", "br"),
            expectedString = "First lineSecond line",
        )
    }

    @Test
    fun testBigHtml() {
        val handler = KsoupHtmlHandler
            .Builder()
            .build()

        val ksoupHtmlParser = KsoupHtmlParser(
            handler = handler,
        )
        ksoupHtmlParser.write(TestData.htmlString)
        ksoupHtmlParser.end()
    }

    /**
     * Parses [chunks] one `write` at a time and records the events, merging consecutive text events
     * so the result doesn't depend on how the text was split.
     */
    private fun events(
        vararg chunks: String,
        options: KsoupHtmlOptions = KsoupHtmlOptions.Default,
        parser: (KsoupHtmlHandler) -> KsoupHtmlParser = { KsoupHtmlParser(handler = it, options = options) },
    ): List<String> {
        val events = mutableListOf<String>()
        val handler = object : KsoupHtmlHandler {
            override fun onOpenTag(name: String, attributes: Map<String, String>, isImplied: Boolean) {
                events += "open:$name$attributes"
            }

            override fun onCloseTag(name: String, attributes: Map<String, String>, isImplied: Boolean) {
                events += "close:$name$attributes"
            }

            override fun onText(text: String) {
                if (events.lastOrNull()?.startsWith("text:") == true) events[events.lastIndex] += text
                else events += "text:$text"
            }

            override fun onComment(comment: String) {
                events += "comment:$comment"
            }
        }
        val ksoupHtmlParser = parser(handler)
        chunks.forEach { ksoupHtmlParser.write(it) }
        ksoupHtmlParser.end()
        return events
    }

    @Test
    fun testCloseTagHasAttributes() {
        assertEquals(
            listOf("open:a{href=x}", "text:t", "close:a{href=x}"),
            events("<a href=\"x\">t</a>"),
        )
        // Implied close, void element and close at end of input.
        assertEquals(
            listOf(
                "open:ul{}", "open:li{class=a}", "text:x", "close:li{class=a}",
                "open:li{}", "open:img{src=i}", "close:img{src=i}", "close:li{}", "close:ul{}",
                "open:b{id=1}", "close:b{id=1}",
            ),
            events("<ul><li class=a>x<li><img src=i></ul><b id=1>"),
        )
    }

    @Test
    fun testDuplicateAttributeKeepsFirst() {
        assertEquals(listOf("open:a{id=1}", "close:a{id=1}"), events("<a id=1 ID=2>"))
    }

    @Test
    fun testBuilderCloseTagWithAndWithoutAttributes() {
        val closed = mutableListOf<String>()
        val parser = KsoupHtmlParser(
            handler = KsoupHtmlHandler.Builder()
                .onCloseTag { name, attributes, _ -> closed += "$name$attributes" }
                .build()
        )
        parser.parseComplete("<p class=c>x</p>")
        assertEquals(listOf("p{class=c}"), closed)

        val names = mutableListOf<String>()
        KsoupHtmlParser(
            handler = KsoupHtmlHandler.Builder()
                .onCloseTag { name, _ -> names += name }
                .onOpenTag { name, _, _ -> names += "+$name" }
                .build()
        ).parseComplete("<p><b>x</b></p>")
        assertEquals(listOf("+p", "+b", "b", "p"), names)
    }

    @Test
    fun testForeignContextEndsWithSvg() {
        // Self-closing syntax is only honoured inside svg/math in HTML mode.
        assertEquals(
            listOf(
                "open:svg{}", "open:path{}", "close:path{}", "close:svg{}",
                "open:div{}", "text:text", "close:div{}",
            ),
            events("<svg><path/></svg><div/>text"),
        )
        assertEquals(listOf("text:text"), events("</svg>text"))
    }

    @Test
    fun testResetClearsState() {
        val recorded = mutableListOf<String>()
        val parser = KsoupHtmlParser(
            handler = KsoupHtmlHandler.Builder()
                .onOpenTag { name, _, _ -> recorded += "open:$name" }
                .onText { recorded += "text:$it" }
                .onCloseTag { name, _ -> recorded += "close:$name" }
                .build()
        )
        parser.parseComplete("<svg><script>")
        recorded.clear()
        parser.parseComplete("<div/><b>x</b>")
        assertEquals(listOf("open:div", "open:b", "text:x", "close:b", "close:div"), recorded)
    }

    @Test
    fun testCommentsWithoutContent() {
        for (comment in listOf("<!-->", "<!--->", "<!---->")) {
            assertEquals(listOf("comment:", "text:x"), events("${comment}x"), comment)
            assertEquals(listOf("comment:", "text:x"), events(*"${comment}x".chunked(1).toTypedArray()), comment)
        }
    }

    @Test
    fun testClosingTagWithoutNameIsComment() {
        assertEquals(
            listOf("open:p{}", "text:I ", "comment:3 you", "text:rest", "close:p{}"),
            events("<p>I </3 you>rest</p>"),
        )
        assertEquals(
            listOf("open:script{}", "text:a", "close:script{}", "comment:3", "open:b{}", "text:x", "close:b{}"),
            events("<script>a</script></3><b>x</b>"),
        )
    }

    @Test
    fun testEntitiesInText() {
        assertEquals(listOf("open:p{}", "text:a &foo; &ampx; b", "close:p{}"), events("<p>a &foo; &ampx; b</p>"))
        assertEquals(listOf("text:€ 😀 ≂̸ \uFFFD"), events("&#8364; &#x1F600; &NotEqualTilde; &#99999999;"))
        assertEquals(listOf("text:&#; &# &#x;"), events("&#; &# &#x;"))
    }

    @Test
    fun testEntitiesInRawTextElements() {
        assertEquals(
            listOf(
                "open:title{}", "text:a & b", "close:title{}",
                "open:textarea{}", "text:<b> & c", "close:textarea{}",
                "open:script{}", "text:a &amp; b", "close:script{}",
            ),
            events("<title>a &amp; b</title><textarea><b> &amp; c</textarea><script>a &amp; b</script>"),
        )
    }

    @Test
    fun testEntitiesInAttributes() {
        assertEquals(
            listOf("open:p{title=€😀&foo;}", "close:p{title=€😀&foo;}"),
            events("<p title=\"&#8364;&#x1F600;&foo;\">"),
        )
    }

    @Test
    fun testEntitySplitAcrossWrites() {
        assertEquals(listOf("open:p{}", "text:a & b", "close:p{}"), events("<p>a &am", "p; b</p>"))
        assertEquals(listOf("open:a{title=x&y}", "close:a{title=x&y}"), events("<a title=\"x&am", "p;y\">"))
        assertEquals(listOf("text:a &am"), events("a &am"))
    }

    @Test
    fun testChunkedWritesMatchSingleWrite() {
        val html = "<!DOCTYPE html><div class=\"a&amp;b\" id=x>Hello &amp; &#169; &lt;world&gt;<br/>" +
            "<!-- c --><script>if (a<b) x()</script><title>T &amp; t</title><svg><path/></svg>&unknown; done</div>"
        val expected = events(html)
        assertTrue("text:Hello & © <world>" in expected, expected.toString())
        assertTrue("text:T & t" in expected, expected.toString())
        assertTrue("text:&unknown; done" in expected, expected.toString())
        for (size in 1..7) {
            assertEquals(expected, events(*html.chunked(size).toTypedArray()), "chunk size $size")
        }
    }
}
