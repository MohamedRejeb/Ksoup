# Handling events

A `KsoupHtmlHandler` receives the events of the parser. Every callback has an empty default, so you only implement the ones you need.

## Create a handler

Implement the interface:

```kotlin
val handler = object : KsoupHtmlHandler {
    override fun onOpenTag(name: String, attributes: Map<String, String>, isImplied: Boolean) {
        println("Open tag: $name")
    }
}
```

Or use the builder, which takes a lambda for each callback:

```kotlin
val handler = KsoupHtmlHandler
    .Builder()
    .onOpenTag { name, attributes, isImplied ->
        println("Open tag: $name")
    }
    .build()
```

If you set the same callback twice on a builder, the last one wins.

## Callbacks

| Callback | Called when |
|----------|-------------|
| `onOpenTagName(name)` | The name of an opening tag has been read, before its attributes. |
| `onAttribute(name, value, quote)` | An attribute has been read. `quote` is `"\""`, `"'"` or `null` when the value isn't quoted or there is no value. |
| `onOpenTag(name, attributes, isImplied)` | An opening tag and all its attributes have been read. `isImplied` is `true` for a tag the parser opened on its own, like the `p` of a lone `</p>`. |
| `onCloseTag(name, attributes, isImplied)` | A tag is closed. `attributes` are the ones of its opening tag. `isImplied` is `true` when there was no closing tag, see [how HTML is closed](parsing.md#how-html-is-closed). |
| `onText(text)` | Text has been read. Consecutive text can arrive in several calls. |
| `onComment(comment)` | A comment has been read, without `<!--` and `-->`. |
| `onCommentEnd()` | Called after `onComment`. |
| `onCDataStart()`, `onCDataEnd()` | Around the text of a `<![CDATA[...]]>` section, see [`recognizeCDATA`](options.md). |
| `onProcessingInstruction(name, data)` | A `<!DOCTYPE ...>` declaration or a `<?xml ...?>` instruction has been read. |
| `onEnd()` | `end` has been called and every open tag is closed. |
| `onError(error)` | `write` or `end` was called after `end`. |
| `onReset()` | `reset` has been called. |
| `onParserInit(parser)` | The parser has been reset and is ready. |

## Event order

For this HTML:

```html
<a href="/menu">Soup &amp; bread</a>
```

the handler receives:

```
onOpenTagName  a
onAttribute    href, /menu, "
onOpenTag      a, {href=/menu}, false
onText         Soup 
onText         &
onText          bread
onCloseTag     a, {href=/menu}, false
onEnd
```

## Attributes on close tags

`onCloseTag` receives the attributes of the opening tag, so you can tell which element ends without keeping your own stack:

```kotlin
val handler = KsoupHtmlHandler
    .Builder()
    .onCloseTag { name, attributes, isImplied ->
        if (name == "div" && attributes["class"] == "article") {
            println("Article ended")
        }
    }
    .build()
```

There is also an `onCloseTag(name, isImplied)` without the attributes. The parser calls the version with attributes, which calls the one without by default, so override only one of them.

!!! note
    When a tag has the same attribute twice, `attributes` keeps the first value like browsers do. `onAttribute` is still called for both.
