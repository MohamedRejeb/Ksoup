# Parser options

`KsoupHtmlOptions` changes how the parser reads the document. Pass it to the parser:

```kotlin
val parser = KsoupHtmlParser(
    handler = handler,
    options = KsoupHtmlOptions(
        decodeEntities = false,
    ),
)
```

| Option | Default | Description |
|--------|---------|-------------|
| `xmlMode` | `false` | Parse the document as XML. See [XML mode](#xml-mode). |
| `decodeEntities` | `true` | Decode entities like `&amp;` and `&#169;` in text and attribute values. When `false`, they are kept as written. |
| `lowerCaseTags` | `!xmlMode` | Lowercase tag names, so `<DIV>` is reported as `div`. |
| `lowerCaseAttributeNames` | `!xmlMode` | Lowercase attribute names, so `onClick` is reported as `onclick`. |
| `recognizeCDATA` | `xmlMode` | Report `<![CDATA[...]]>` sections as text between `onCDataStart` and `onCDataEnd`. When `false`, they are reported as comments. |
| `recognizeSelfClosing` | `xmlMode` | Close tags written as `<tag/>`. When `false`, the slash is ignored like in browsers, except inside `<svg>` and `<math>`. |

You can also use the builder:

```kotlin
val options = KsoupHtmlOptions.Builder()
    .decodeEntities(false)
    .lowerCaseTags(false)
    .build()
```

## XML mode

With `xmlMode = true` the parser follows XML instead of HTML:

- Tag and attribute names keep their case, and CDATA sections and self-closing tags are recognized, through the defaults of the other options.
- There are no void elements and no implied closes: a tag is only closed by its closing tag, by `<tag/>` or at the end of the document.
- `<script>`, `<style>`, `<title>` and `<textarea>` are normal tags.

```kotlin
val parser = KsoupHtmlParser(
    handler = handler,
    options = KsoupHtmlOptions(xmlMode = true),
)

parser.write("<feed><entry id=\"1\"/><Title><![CDATA[Soup & bread]]></Title></feed>")
parser.end()
```

!!! note
    The defaults of the other options are computed from `xmlMode` only when you use the constructor. With the builder, call each method you need, for example `.xmlMode(true).recognizeSelfClosing(true)`.
