package benchmark

import com.mohamedrejeb.ksoup.entities.KsoupEntities
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlHandler
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlParser
import kotlinx.benchmark.*

@State(Scope.Benchmark)
@Measurement(iterations = 3, time = 1, timeUnit = BenchmarkTimeUnit.SECONDS)
@OutputTimeUnit(BenchmarkTimeUnit.MILLISECONDS)
@BenchmarkMode(Mode.AverageTime)
class CommonBenchmark {
    private lateinit var handler: KsoupHtmlHandler
    private lateinit var parser: KsoupHtmlParser

    @Setup
    fun setUp() {
        handler = KsoupHtmlHandler
            .Builder()
            .onOpenTag { _, _, _ -> }
            .onCloseTag { _, _ -> }
            .onText { }
            .build()
        parser = KsoupHtmlParser(handler = handler)
    }

    @Benchmark
    fun parseSmallHtml() {
        parser.parseComplete(SMALL_HTML)
    }

    @Benchmark
    fun parseLargeHtml() {
        parser.parseComplete(LARGE_HTML)
    }

    @Benchmark
    fun encodeHtml(): String = KsoupEntities.encodeHtml(ENTITY_TEXT)

    @Benchmark
    fun decodeHtml(): String = KsoupEntities.decodeHtml(ENCODED_ENTITY_TEXT)

    private companion object {
        const val SMALL_HTML = "<html><head><title>Test</title></head><body><h1>Test</h1></body></html>"

        val LARGE_HTML = buildString {
            append("<!DOCTYPE html><html><head><title>Bench &amp; mark</title>")
            append("<style>body { color: red; }</style><script>if (a < b) console.log('x')</script></head><body>")
            repeat(500) { i ->
                append("<!-- item $i --><article class=\"post\" id=\"p$i\" data-x='1'>")
                append("<h2><a href=\"/posts/$i?a=1&amp;b=2\">Post title number $i</a></h2>")
                append("<p>Lorem ipsum dolor sit amet, consectetur adipiscing elit &mdash; sed do eiusmod ")
                append("tempor incididunt ut labore et dolore magna aliqua &copy; 2026 &#8364; &#x1F600;.</p>")
                append("<img src=\"/img/$i.png\" alt=\"Image $i\"><br/><ul><li>One<li>Two<li>Three</ul></article>")
            }
            append("</body></html>")
        }

        val ENTITY_TEXT = "Prices: 5€ < 10€ & \"quoted\" café — naïve résumé © 2026 😀 ".repeat(200)

        val ENCODED_ENTITY_TEXT = KsoupEntities.encodeHtml(ENTITY_TEXT)
    }
}
