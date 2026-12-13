<p align="center"><img src="docs/images/logo.svg" width="128" alt="Ksoup logo: a bowl of soup whose steam forms an HTML tag" /></p>

# Ksoup

A lightweight Kotlin Multiplatform library to parse HTML and XML, and to encode and decode HTML entities.

[![Kotlin](https://img.shields.io/badge/kotlin-2.5.0-blue.svg?logo=kotlin)](http://kotlinlang.org)
[![MohamedRejeb](https://raw.githubusercontent.com/MohamedRejeb/MohamedRejeb/main/badges/mohamedrejeb.svg)](https://github.com/MohamedRejeb)
[![Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-green.svg)](https://opensource.org/licenses/Apache-2.0)
[![BuildPassing](https://shields.io/badge/build-passing-brightgreen)](https://github.com/MohamedRejeb/Ksoup/actions)
[![Maven Central](https://img.shields.io/maven-central/v/com.mohamedrejeb.ksoup/ksoup-html)](https://search.maven.org/search?q=g:%22com.mohamedrejeb.ksoup%22%20AND%20a:%22ksoup-html%22)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/thumbnail-dark.png">
  <img src="docs/images/thumbnail-light.png" alt="A line of HTML and the events Ksoup sends to your handler for it: onOpenTag, onText and onCloseTag" width="880">
</picture>

**[Documentation](https://mohamedrejeb.github.io/Ksoup/)** · **[Recipes](https://mohamedrejeb.github.io/Ksoup/recipes/)** · **[Changelog](https://mohamedrejeb.github.io/Ksoup/changelog/)**

- **Streaming** -- Ksoup calls your handler for every tag, attribute and piece of text as it reads, without building a document tree. Feed it a whole page or chunks as they download.
- **Forgiving** -- real-world HTML works: unclosed tags, implied closes, void elements, scripts and styles.
- **Entities** -- named and numeric entities are decoded while parsing, and `KsoupEntities` encodes and decodes HTML5, HTML4 and XML entities on its own.
- **No dependencies** -- only the Kotlin standard library, on JVM, Android, iOS, macOS, Linux, Windows, JS and Wasm.

The name comes from the "soup" family of HTML parsers: [Beautiful Soup](https://www.crummy.com/software/BeautifulSoup/) (Python) and [jsoup](https://jsoup.org/) (Java).

<div align="center"><a href="https://github.com/Safouene1/support-palestine-banner/blob/master/Markdown-pages/Support.md"><img src="https://raw.githubusercontent.com/Safouene1/support-palestine-banner/master/banner-project.svg" alt="Support Palestine" width="100%"></a></div>

## Installation

[![Maven Central](https://img.shields.io/maven-central/v/com.mohamedrejeb.ksoup/ksoup-html)](https://search.maven.org/search?q=g:%22com.mohamedrejeb.ksoup%22%20AND%20a:%22ksoup-html%22)

| Kotlin version | Ksoup version |
|----------------|---------------|
| 2.5.x          | 0.7.x         |
| 2.1.2x         | 0.6.x         |
| 2.1.0          | 0.5.0         |
| 2.0.x          | 0.4.1         |
| 1.9.2x         | 0.3.x         |
| 1.9.x          | 0.2.1         |
| 1.8.x          | 0.1.4         |

Add the dependency to your module `build.gradle.kts` file (`commonMain` in a multiplatform project):

```kotlin
val version = "0.7.0"

// For parsing HTML
implementation("com.mohamedrejeb.ksoup:ksoup-html:$version")

// Only for encoding and decoding HTML entities
implementation("com.mohamedrejeb.ksoup:ksoup-entities:$version")
```

## Usage

### Parse HTML

Create a handler with the callbacks you need, then give the HTML to a `KsoupHtmlParser`:

```kotlin
val handler = KsoupHtmlHandler
    .Builder()
    .onOpenTag { name, attributes, isImplied ->
        println("<$name> $attributes")
    }
    .onText { text ->
        println("text: $text")
    }
    .onCloseTag { name, attributes, isImplied ->
        println("</$name>")
    }
    .build()

val parser = KsoupHtmlParser(handler = handler)
parser.write("<a href=\"/menu\">Soup &amp; bread</a>")
parser.end()
```

`write` can be called many times with parts of the document, and `end` closes the tags that are still open. To parse a whole document at once, use `parser.parseComplete(html)`.

Learn more about [the parser](https://mohamedrejeb.github.io/Ksoup/parsing/), [the handler callbacks](https://mohamedrejeb.github.io/Ksoup/handler/) and [the options](https://mohamedrejeb.github.io/Ksoup/options/), like XML mode.

### Encode and decode entities

```kotlin
KsoupEntities.encodeHtml("Soup & bread") // Soup &amp; bread
KsoupEntities.decodeHtml("Soup &amp; bread") // Soup & bread
```

`KsoupEntities` is in the `ksoup-entities` module. It also encodes and decodes HTML4 and XML entities, see [HTML entities](https://mohamedrejeb.github.io/Ksoup/entities/).

## Contribution

If you have found an error in this library, please file an [issue](https://github.com/MohamedRejeb/Ksoup/issues).

Feel free to help out by sending a pull request :heart:.

[Code of Conduct](CODE_OF_CONDUCT.md)

## Find this library useful? :heart:

Support it by joining __[stargazers](https://github.com/MohamedRejeb/Ksoup/stargazers)__ for this repository. :star:

Also, __[follow me](https://github.com/MohamedRejeb)__ on GitHub for more libraries! 🤩

You can always <a href="https://www.buymeacoffee.com/MohamedRejeb"><img src="https://img.buymeacoffee.com/button-api/?text=Buy me a coffee&emoji=&slug=MohamedRejeb&button_colour=FFDD00&font_colour=000000&font_family=Cookie&outline_colour=000000&coffee_colour=ffffff"></a>

## License

```markdown
Copyright 2023 Mohamed Rejeb

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
