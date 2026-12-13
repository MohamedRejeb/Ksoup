# Recipes

Short, complete examples for common tasks. Each one is a function you can copy into your project.

## Extract the text of a page

Skip the content of `<script>` and `<style>`, which is code and not text:

```kotlin
fun extractText(html: String): String {
    val text = StringBuilder()
    var inCode = false

    val handler = KsoupHtmlHandler
        .Builder()
        .onOpenTag { name, _, _ -> if (name == "script" || name == "style") inCode = true }
        .onCloseTag { name, _ -> if (name == "script" || name == "style") inCode = false }
        .onText { if (!inCode) text.append(it) }
        .build()

    KsoupHtmlParser(handler = handler).parseComplete(html)
    return text.toString()
}
```

## Collect the links

```kotlin
fun extractLinks(html: String): List<String> {
    val links = mutableListOf<String>()

    val handler = KsoupHtmlHandler
        .Builder()
        .onOpenTag { name, attributes, _ ->
            val href = attributes["href"]
            if (name == "a" && href != null) links.add(href)
        }
        .build()

    KsoupHtmlParser(handler = handler).parseComplete(html)
    return links
}
```

## Read Open Graph metadata

Link previews use the `og:` meta tags of a page, like `og:title` and `og:image`:

```kotlin
fun extractOpenGraph(html: String): Map<String, String> {
    val metadata = mutableMapOf<String, String>()

    val handler = KsoupHtmlHandler
        .Builder()
        .onOpenTag { name, attributes, _ ->
            val property = attributes["property"]
            val content = attributes["content"]
            if (name == "meta" && property != null && content != null && property.startsWith("og:")) {
                metadata[property] = content
            }
        }
        .build()

    KsoupHtmlParser(handler = handler).parseComplete(html)
    return metadata
}
```

## Get the text of elements with a class

`onCloseTag` receives the attributes of the opening tag, so a counter is enough to know when you are inside a matching element, even when they are nested:

```kotlin
fun extractTextByClass(html: String, className: String): List<String> {
    val results = mutableListOf<String>()
    val current = StringBuilder()
    var depth = 0

    fun Map<String, String>.hasClass() = this["class"]?.split(' ')?.contains(className) == true

    val handler = KsoupHtmlHandler
        .Builder()
        .onOpenTag { _, attributes, _ -> if (attributes.hasClass()) depth++ }
        .onText { if (depth > 0) current.append(it) }
        .onCloseTag { _, attributes, _ ->
            if (attributes.hasClass() && --depth == 0) {
                results.add(current.toString())
                current.clear()
            }
        }
        .build()

    KsoupHtmlParser(handler = handler).parseComplete(html)
    return results
}
```

## Read the titles of an RSS feed

Parse XML with [`xmlMode`](options.md#xml-mode). CDATA sections are reported as text:

```kotlin
fun extractRssTitles(xml: String): List<String> {
    val titles = mutableListOf<String>()
    val title = StringBuilder()
    var inTitle = false

    val handler = KsoupHtmlHandler
        .Builder()
        .onOpenTag { name, _, _ -> if (name == "title") inTitle = true }
        .onText { if (inTitle) title.append(it) }
        .onCloseTag { name, _ ->
            if (name == "title") {
                titles.add(title.toString())
                title.clear()
                inTitle = false
            }
        }
        .build()

    KsoupHtmlParser(handler = handler, options = KsoupHtmlOptions(xmlMode = true)).parseComplete(xml)
    return titles
}
```

## Parse while downloading

Write each chunk as it arrives, then call `end`. Here with a `Flow<String>` from your network or file layer:

```kotlin
suspend fun parse(chunks: Flow<String>, handler: KsoupHtmlHandler) {
    val parser = KsoupHtmlParser(handler = handler)
    chunks.collect { parser.write(it) }
    parser.end()
}
```

Chunks can be split anywhere, see [parse in chunks](parsing.md#parse-in-chunks).
