# Installation

[![Maven Central](https://img.shields.io/maven-central/v/com.mohamedrejeb.ksoup/ksoup-html)](https://search.maven.org/search?q=g:%22com.mohamedrejeb.ksoup%22%20AND%20a:%22ksoup-html%22)

Ksoup has two modules:

- `ksoup-html` parses HTML and XML.
- `ksoup-entities` encodes and decodes HTML entities with `KsoupEntities`. Add it yourself to use `KsoupEntities`, even if you already depend on `ksoup-html`.

## Version compatibility

| Kotlin version | Ksoup version |
|----------------|---------------|
| 2.5.x          | {{ ksoup_version }} |
| 2.1.2x         | 0.6.x         |
| 2.1.0          | 0.5.0         |
| 2.0.x          | 0.4.1         |
| 1.9.2x         | 0.3.x         |
| 1.9.x          | 0.2.1         |
| 1.8.x          | 0.1.4         |

## Gradle setup

Add the dependency to your module `build.gradle.kts` file:

```kotlin
// For parsing HTML
implementation("com.mohamedrejeb.ksoup:ksoup-html:{{ ksoup_version }}")

// Only for encoding and decoding HTML entities
implementation("com.mohamedrejeb.ksoup:ksoup-entities:{{ ksoup_version }}")
```

### Kotlin Multiplatform

For Kotlin Multiplatform projects, add the dependency to your `commonMain` source set:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("com.mohamedrejeb.ksoup:ksoup-html:{{ ksoup_version }}")
        }
    }
}
```

### Version catalog

If you use a version catalog (`libs.versions.toml`), add:

```toml
[versions]
ksoup = "{{ ksoup_version }}"

[libraries]
ksoup-html = { module = "com.mohamedrejeb.ksoup:ksoup-html", version.ref = "ksoup" }
ksoup-entities = { module = "com.mohamedrejeb.ksoup:ksoup-entities", version.ref = "ksoup" }
```

Then reference it in your `build.gradle.kts`:

```kotlin
implementation(libs.ksoup.html)
```
