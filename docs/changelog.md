# Changelog

## 0.7.0

### New

- `onCloseTag(name, attributes, isImplied)` receives the attributes of the opening tag. It calls `onCloseTag(name, isImplied)` by default, so existing handlers keep working. `KsoupHtmlHandler.Builder` has a matching `onCloseTag { name, attributes, isImplied -> }`.

### Fixes

- Numeric entities like `&#8364;` and `&#x1F600;` are decoded in text and attribute values.
- Unknown entities like `&foo;` are kept as text instead of losing everything after the `&`.
- Emoji and entities made of two characters, like `&NotEqualTilde;`, are no longer cut.
- Entities are decoded in `<textarea>`, like in `<title>`.
- Chunks written with `write` can be split anywhere, even inside a tag or an entity, without crashing.
- After `</svg>` or `</math>`, `<tag/>` is no longer treated as self-closing in HTML mode.
- `reset` clears all the state of the previous document.
- When an attribute appears twice, the first value is kept, like in browsers.
- `encodeXml` and `decodeXml` swapped `<` and `>`.
- `encodeXml` no longer removes emoji and other characters outside the Basic Multilingual Plane.
- Invalid numeric entities like `&#0;` decode to `�` instead of throwing.

### Performance

- Decoding entities is about 6 times faster, and parsing is up to a third faster.

### Breaking changes

- Kotlin 2.5 no longer supports the `macosX64`, `iosX64`, `tvosX64`, `watchosX64` and `watchosArm32` targets, so Ksoup doesn't publish them anymore. Stay on 0.6.x if you need them.
- The parser now calls `onCloseTag(name, attributes, isImplied)`. If you wrap a handler with Kotlin delegation (`object : KsoupHtmlHandler by other`) and override `onCloseTag(name, isImplied)`, override the version with attributes instead: delegation forwards it to the wrapped handler, which skips your override.

## Older versions

See the [GitHub releases](https://github.com/MohamedRejeb/Ksoup/releases).
