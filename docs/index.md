# Ksoup

A lightweight Kotlin Multiplatform library to parse HTML and XML, and to encode and decode HTML entities.

[![Kotlin](https://img.shields.io/badge/kotlin-2.5.0-blue.svg?logo=kotlin)](http://kotlinlang.org)
[![Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-green.svg)](https://opensource.org/licenses/Apache-2.0)
[![Maven Central](https://img.shields.io/maven-central/v/com.mohamedrejeb.ksoup/ksoup-html)](https://search.maven.org/search?q=g:%22com.mohamedrejeb.ksoup%22%20AND%20a:%22ksoup-html%22)

![Ksoup turns HTML into handler events](images/thumbnail-light.png#only-light)
![Ksoup turns HTML into handler events](images/thumbnail-dark.png#only-dark)

Ksoup reads HTML and calls your handler for every tag, attribute and piece of text it finds, in document order. It doesn't build a document tree, so it uses little memory and works on input of any size, even when it arrives in chunks.

## Features

- **Streaming parser** -- feed the whole document at once or chunk by chunk, as it downloads.
- **Forgiving** -- handles real-world HTML: unclosed tags, implied closes like `<li>` after `<li>`, void elements, `<script>` and `<style>` content.
- **Attributes everywhere** -- `onOpenTag` and `onCloseTag` both receive the tag's attributes.
- **Entities** -- decodes named and numeric entities while parsing, and `KsoupEntities` encodes and decodes HTML5, HTML4 and XML entities on its own.
- **XML mode** -- parse XML with case-sensitive names, self-closing tags and CDATA sections.
- **No dependencies** -- the library only uses the Kotlin standard library.

## Platform support

| Platform | Targets |
|----------|---------|
| JVM and Android | `jvm` |
| iOS | `iosArm64`, `iosSimulatorArm64` |
| macOS | `macosArm64` |
| tvOS and watchOS | `tvosArm64`, `tvosSimulatorArm64`, `watchosArm64`, `watchosDeviceArm64`, `watchosSimulatorArm64` |
| Linux and Windows | `linuxX64`, `linuxArm64`, `mingwX64` |
| Android Native | `androidNativeArm32`, `androidNativeArm64`, `androidNativeX86`, `androidNativeX64` |
| Web | `js`, `wasmJs`, `wasmWasi` |

## Quick start

Add the dependency to your module `build.gradle.kts`:

```kotlin
implementation("com.mohamedrejeb.ksoup:ksoup-html:{{ ksoup_version }}")
```

Then parse some HTML:

```kotlin
val handler = KsoupHtmlHandler
    .Builder()
    .onOpenTag { name, attributes, _ ->
        println("<$name> $attributes")
    }
    .onText { text ->
        println("text: $text")
    }
    .build()

val parser = KsoupHtmlParser(handler = handler)
parser.write("<a href=\"/menu\">Soup &amp; bread</a>")
parser.end()
```

This prints:

```
<a> {href=/menu}
text: Soup 
text: &
text:  bread
```

Text can arrive in several pieces, here because the parser decodes `&amp;` on its own. Read [Parsing HTML](parsing.md) to learn more, or jump to the [recipes](recipes.md).

## Contribution

If you have found an error in this library, please file an [issue](https://github.com/MohamedRejeb/Ksoup/issues).

Feel free to help out by sending a pull request.

[Code of Conduct](code_of_conduct.md)

## Find this library useful?

Support it by joining [stargazers](https://github.com/MohamedRejeb/Ksoup/stargazers) for this repository.

Also, [follow Mohamed Rejeb](https://github.com/MohamedRejeb) on GitHub for more libraries.

## License

```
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
