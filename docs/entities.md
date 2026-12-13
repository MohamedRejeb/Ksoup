# HTML entities

`KsoupEntities` encodes and decodes HTML and XML entities. It is in the `ksoup-entities` module, see [installation](installation.md).

```kotlin
KsoupEntities.encodeHtml("Soup & bread") // Soup &amp; bread
KsoupEntities.decodeHtml("Soup &amp; bread") // Soup & bread
```

## Encode

| Function | Encodes |
|----------|---------|
| `encodeHtml(input)` | Every character that has an HTML5 named entity, and control characters as numeric entities. Same as `encodeHtml5`. |
| `encodeHtml4(input)` | Every character that has an HTML 4 named entity. |
| `encodeXml(input)` | `<`, `>`, `&`, `"` and `'`, plus the control characters XML 1.1 can't contain as text. Invalid characters like unpaired surrogates are removed. |

```kotlin
KsoupEntities.encodeHtml("café <b>") // caf&eacute; &lt;b&gt;
KsoupEntities.encodeXml("café <b>") // café &lt;b&gt;
```

`encodeXml` only escapes what XML requires, so the result stays readable. Use it when you write HTML or XML yourself and only need the markup characters escaped.

## Decode

| Function | Decodes |
|----------|---------|
| `decodeHtml(input)` | HTML5 named entities and numeric entities. Same as `decodeHtml5`. |
| `decodeHtml4(input)` | HTML 4 named entities and numeric entities. |
| `decodeXml(input)` | The five XML entities (`&lt;`, `&gt;`, `&amp;`, `&quot;`, `&apos;`) and numeric entities. |

```kotlin
KsoupEntities.decodeHtml("&lt;p&gt; &copy; &#8364; &#x1F600;") // <p> © € 😀
KsoupEntities.decodeHtml("&zzzz; stays") // &zzzz; stays
```

Unknown entities are kept as they are. Numeric entities that aren't valid characters, like `&#0;` or a value above `&#x10FFFF;`, decode to the replacement character `�`.

!!! tip
    You don't need `KsoupEntities` to read parsed HTML: the parser already decodes entities in text and attribute values. See [`decodeEntities`](options.md).
