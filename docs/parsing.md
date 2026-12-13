# Parsing HTML

`KsoupHtmlParser` reads HTML and calls a [`KsoupHtmlHandler`](handler.md) for everything it finds. Create one with a handler and, optionally, [options](options.md):

```kotlin
val parser = KsoupHtmlParser(
    handler = handler,
    options = KsoupHtmlOptions.Default,
)
```

Both parameters have defaults. A parser without a handler does nothing useful, so you will almost always pass one.

## Parse a complete document

When you already have the whole document in a `String`, use `parseComplete`:

```kotlin
parser.parseComplete(html)
```

It resets the parser, parses `html`, closes the tags that are still open and calls `onEnd`.

## Parse in chunks

The parser is streaming: you can give it the document piece by piece, for example while it downloads. Call `write` for every chunk, then `end` once there is nothing left:

```kotlin
val parser = KsoupHtmlParser(handler = handler)

parser.write("<p>Soup &am")
parser.write("p; bread</p>")
parser.end()
```

Chunks can be split anywhere, even in the middle of a tag or an entity: the events are the same as if you had written the whole document at once. Text is the exception, it can arrive in more pieces, so join consecutive `onText` calls if you need whole strings.

`end` also takes an optional last chunk: `parser.end(lastChunk)` is the same as `parser.write(lastChunk)` followed by `parser.end()`.

After `end`, any `write` or `end` call is reported to `onError` and ignored. Call `reset` to parse another document with the same parser.

## Pause and resume

`pause` stops the parser from emitting events. Chunks written while it is paused are kept, and `resume` parses them:

```kotlin
lateinit var parser: KsoupHtmlParser
parser = KsoupHtmlParser(
    handler = KsoupHtmlHandler.Builder()
        .onOpenTag { name, _, _ ->
            if (name == "img") {
                parser.pause()
                loadImageThenResume() // calls parser.resume() when done
            }
        }
        .build()
)
```

## Reuse a parser

`reset` puts the parser back in its initial state, ready to parse a new document. It calls `onReset` and then `onParserInit` on the handler. `parseComplete` calls `reset` for you.

```kotlin
parser.parseComplete(firstPage)
parser.parseComplete(secondPage)
```

## How HTML is closed

Ksoup follows the HTML rules browsers use for tags you don't close yourself. Each of these closes is reported to `onCloseTag` with `isImplied = true`:

- **Void elements** such as `<br>`, `<img>`, `<input>` and `<meta>` close right away.
- **Implied closes**: opening a tag can close another one, for example a `<li>` closes the previous `<li>`, and a `<div>` closes an open `<p>`.
- **End of input**: `end` closes every tag that is still open.

A closing tag closes every tag opened after its matching opening tag. A closing tag without an opening tag is ignored, except `</p>` and `</br>` which produce an empty `<p></p>` and a `<br>` like in browsers.

In HTML mode, the self-closing syntax is ignored like in browsers: `<div/>` opens a `div` that stays open. Inside `<svg>` and `<math>` it closes the tag. Set [`recognizeSelfClosing`](options.md) to honour it everywhere.

## Script, style, title and textarea

The content of `<script>`, `<style>`, `<title>` and `<textarea>` is read as text up to the matching closing tag, so a `<` in a script doesn't start a tag. Entities are decoded in `<title>` and `<textarea>` but not in `<script>` and `<style>`.
