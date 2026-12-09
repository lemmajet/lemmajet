# LemmaJet (Pure Java 8+ & Apache Lucene 9.x)

Ultra-fast, zero-dependency Pure Java 8+ micro-stemmers and micro-lemmatizers across 6 Tier-1 languages:

- Polish (`pl`)
- English (`en`)
- German (`de`)
- Spanish (`es`)
- French (`fr`)
- Czech (`cs`)

Packaged as modular per-language Maven packs (`lemmajet-lang-*`), a one-line aggregator (`lemmajet-lang-all`), a `ServiceLoader` router (`lemmajet-models`), and an Apache Lucene 9.x / Solr 9 `TokenFilter` (`lemmajet-lucene`).

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](../../LICENSE)
[![Website: lemmajet.org](https://img.shields.io/badge/Website-lemmajet.org-green.svg)](https://lemmajet.org)

---

## Key Features

- **Modular Language Packs**: Pick only the language pack(s) you need (`org.lemmajet:lemmajet-lang-{pl,en,de,es,fr,cs}`) or pull all 6 languages at once with `org.lemmajet:lemmajet-lang-all`. Each language pack ships **36 compiled models**: **6 sizes** (`XXS`, `XS`, `SM`, `MD`, `LG`, `XL`) × **3 optimization variants** (`precision`, `balanced`, `recall`) = **18 profiles** (default `MD_BALANCED` / `Profile.DEFAULT`), each available in **2 modes** (`stem` → `Stemmer`, `lemma` → `Lemmatizer`). Class and factory names follow `<Lang><Size><Variant><Stemmer|Lemmatizer>` (e.g., `Profile.XL_BALANCED` + `Mode.LEMMA` → `PolishModels.xlBalancedLemmatizer()` → `PolishXlBalancedLemmatizer`).
- **Zero External Runtime Dependencies**: `lemmajet-core`, `lemmajet-models`, `lemmajet-lang-*`, and `lemmajet-lang-all` compile cleanly under `--release 8` (classfile v52, running on Java 8–25+, Android API 26+, GraalVM Native Image, and Spark/Hadoop) with zero JAR dependencies, zero `Class.forName` arbitrary reflection, zero JNI, and zero file/network I/O.
- **Lazy Initialization-on-Demand Dispatch**: Each `<Lang>Models` facade routes via `switch (profile)` into nested `Holder` singletons (`PolishXlBalancedLemmatizer.xlBalanced()`), so requesting one profile never initializes the static tables of the other 35 models in the pack.
- **Two-Tier Stateless API**:
  - **Ergonomic `String` tier**: `stem(String)` / `lemmatize(String)` returns the **exact original `String` reference (`==`)** on identity stems (case-for-case), avoiding unnecessary heap allocations.
  - **Zero-allocation `char[]` hot path**: `stem(char[], int, int, char[], int)` operates directly on UTF-16 `char[]` slices, returning `Stemmer.UNCHANGED` (`-1`) when unmodified and `~requiredLen` (`-(requiredLen + 1)`, decoded via `Stemmer.requiredLength(code)`) if the destination buffer is too small.
- **Compact Double-Array Trie & JVM 64KB Compliance**: Compiled models store UTF-16 Double-Array Tries and open-addressed FNV-1a exception tables inside Modified-UTF-8-bounded pure-ASCII `String[]` chunks (`<= 48,000` bytes per literal), verified across all 12 full-corpus `xl-balanced` models under `javac --release 8`.
- **Locale-Safe & Surrogate-Safe**: Case-folding uses `Locale.ROOT` / BMP mapping (safe under `tr_TR`), and suffix cuts count Unicode code points without splitting UTF-16 surrogate pairs.

---

## Quickstart

### Repository Configuration (GitHub Packages)

LemmaJet Maven artifacts are published to GitHub Packages (`https://maven.pkg.github.com/lemmajet/lemmajet`). Note that GitHub Packages requires a GitHub personal access token (`read:packages` scope) even for public repositories.

#### Maven (`pom.xml` + `~/.m2/settings.xml`)

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/lemmajet/lemmajet</url>
    </repository>
</repositories>
```

```xml
<!-- ~/.m2/settings.xml -->
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_GITHUB_PAT_WITH_READ_PACKAGES</password>
        </server>
    </servers>
</settings>
```

#### Gradle (Kotlin DSL)

```kotlin
repositories {
    mavenCentral()
    maven {
        url = uri("https://maven.pkg.github.com/lemmajet/lemmajet")
        credentials {
            username = providers.gradleProperty("gpr.user").orElse(System.getenv("GITHUB_ACTOR")).orNull
            password = providers.gradleProperty("gpr.key").orElse(System.getenv("GITHUB_TOKEN")).orNull
        }
    }
}
```

### Option 1: All Tier-1 Languages (`lemmajet-lang-all`)

Use `org.lemmajet:lemmajet-lang-all` for a single-line dependency bundling `lemmajet-core`, `lemmajet-models`, and all 6 language packs (`pl`, `en`, `de`, `es`, `fr`, `cs`):

#### Maven

```xml
<dependency>
    <groupId>org.lemmajet</groupId>
    <artifactId>lemmajet-lang-all</artifactId>
    <version>0.9.0</version>
</dependency>
```

#### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("org.lemmajet:lemmajet-lang-all:0.9.0")
}
```

### Option 2: Individual Per-Language Packs (`lemmajet-lang-<iso>`)

For microservices, Android apps, or search plugins targeting specific languages, depend on `lemmajet-models` (for `LemmaJetModels` `ServiceLoader` discovery) plus only the language pack(s) you need—or depend on a `lemmajet-lang-<iso>` pack directly for static `<Lang>Models` access without `ServiceLoader`:

#### Maven

```xml
<!-- ServiceLoader router (discovers whichever lemmajet-lang-* packs are on the classpath) -->
<dependency>
    <groupId>org.lemmajet</groupId>
    <artifactId>lemmajet-models</artifactId>
    <version>0.9.0</version>
</dependency>

<!-- Pick only the language pack(s) your application needs -->
<dependency>
    <groupId>org.lemmajet</groupId>
    <artifactId>lemmajet-lang-pl</artifactId>
    <version>0.9.0</version>
</dependency>
<dependency>
    <groupId>org.lemmajet</groupId>
    <artifactId>lemmajet-lang-en</artifactId>
    <version>0.9.0</version>
</dependency>

<!-- Optional: Apache Lucene 9.x / Solr 9 TokenFilter & SPI (--release 11) -->
<dependency>
    <groupId>org.lemmajet</groupId>
    <artifactId>lemmajet-lucene</artifactId>
    <version>0.9.0</version>
</dependency>
```

#### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("org.lemmajet:lemmajet-models:0.9.0")
    implementation("org.lemmajet:lemmajet-lang-pl:0.9.0")
    implementation("org.lemmajet:lemmajet-lang-en:0.9.0")
    // implementation("org.lemmajet:lemmajet-lucene:0.9.0")
}
```

---

## Usage Examples

### 1. `ServiceLoader` Facade (`LemmaJetModels`) & Static `<Lang>Models` API

```java
import org.lemmajet.Language;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.lang.pl.PolishModels;
import org.lemmajet.models.LemmaJetModels;

public class Example {
    public static void main(String[] args) {
        // 1) ServiceLoader router across whichever lemmajet-lang-* JARs are on the classpath
        Stemmer en = LemmaJetModels.stemmer(Language.EN);
        Lemmatizer pl = LemmaJetModels.lemmatizer(Language.PL, Profile.MD_BALANCED);
        Stemmer enExplicit = LemmaJetModels.find(Language.EN, Mode.STEM, Profile.DEFAULT);

        // String overloads (useful for configuration / Lucene SPI)
        Stemmer enByCode = LemmaJetModels.stemmer("en");
        Lemmatizer plByCode = LemmaJetModels.lemmatizer("pl");

        String stem = en.stem("running");      // "run"
        String lemma = pl.lemmatize("ludzie"); // "człowiek"

        // 2) Direct statically typed per-language facade (R8 / GraalVM / zero-ServiceLoader)
        Lemmatizer plXl = PolishModels.xlBalancedLemmatizer();
        Stemmer plDefault = PolishModels.stemmer(); // Profile.DEFAULT (md_balanced)
        String sameRef = plDefault.stem("dom");     // sameRef == "dom"

        // 3) Inspect runtime ModelInfo metadata
        ModelInfo info = pl.modelInfo();
        System.out.println(
                info.language() + " " + info.mode() + " " + info.version() + " f1=" + info.f1());
    }
}
```

If a `Language` is requested through `LemmaJetModels` without its corresponding pack on the classpath, `LemmaJetModels` throws an `IllegalStateException` naming both `org.lemmajet:lemmajet-lang-<iso>` and `org.lemmajet:lemmajet-lang-all`. Use `LemmaJetModels.supportedLanguageEnums()` / `LemmaJetModels.supportedProfiles(Language)` (or `LemmaJetLangAll.bundledLanguages()`) to inspect loaded packs and profiles at runtime.

### 2. Zero-Allocation `char[]` Hot Path (`stem` & `*InPlace`)

```java
import org.lemmajet.Stemmer;
import org.lemmajet.models.LemmaJetModels;

Stemmer pl = LemmaJetModels.stemmer("pl");
char[] src = "DOMAMI".toCharArray();
char[] dst = new char[src.length + pl.maxExpansion()];

int res = pl.stem(src, 0, src.length, dst, 0);
if (res == Stemmer.UNCHANGED) {
    // Input slice is unchanged (case-for-case); dst was not modified
} else if (res < Stemmer.UNCHANGED) {
    // Destination buffer too small; decode exact required length
    int needed = Stemmer.requiredLength(res);
    dst = new char[needed];
    res = pl.stem(src, 0, src.length, dst, 0);
}
String output = new String(dst, 0, res); // "dom"

// In-place mutation (also available as stemLowerInPlace / lemmatizeInPlace / lemmatizeLowerInPlace)
char[] buf = "DOMAMI".toCharArray();
int inPlaceLen = pl.stemInPlace(buf, 0, buf.length); // -> 3 ("dom"), or Stemmer.UNCHANGED (-1)
```

### 3. Lucene / Solr Analyzer Configuration (`lemmajet-lucene`)

Pair `org.lemmajet:lemmajet-lucene` with `org.lemmajet:lemmajet-lang-all` or the specific `lemmajet-lang-<iso>` pack(s) your schema analyzes. `LemmaJetFilter` mutates `CharTermAttribute#buffer()` directly in place via `stemInPlace` / `stemLowerInPlace` with zero per-filter scratch allocation:

```java
import org.apache.lucene.analysis.TokenStream;
import org.lemmajet.Language;
import org.lemmajet.lucene.LemmaJetFilter;
import org.lemmajet.models.LemmaJetModels;

TokenStream filtered = new LemmaJetFilter(upstreamTokens, LemmaJetModels.lemmatizer(Language.PL));
```

```xml
<!-- Apache Solr schema.xml (via LemmaJetFilterFactory SPI: name="lemmajet") -->
<fieldType name="text_pl" class="solr.TextField">
  <analyzer>
    <tokenizer class="solr.StandardTokenizerFactory"/>
    <filter class="solr.LowerCaseFilterFactory"/>
    <filter class="lemmajet" language="pl" mode="lemma"/>
  </analyzer>
</fieldType>
```

See [`lemmajet-lucene-bench/README.md`](lemmajet-lucene-bench/README.md) for the reproducible 5-perspective Lucene 9.12.3 benchmark suite (`ghcr.io/lemmajet/lemmajet-lucene-bench`).

---

## Maven Modules, JPMS & Bytecode Matrix

All 10 Maven modules publish Maven Central triplets (`.jar`, `-sources.jar`, `-javadoc.jar`) with disjoint `Automatic-Module-Name` headers (zero split packages across modules):

| Artifact ID | JPMS `Automatic-Module-Name` | Bytecode Target | Role & Measured Full-Corpus Triplet Sizes (`.jar` / `-sources.jar` / `-javadoc.jar`) |
| :--- | :--- | :--- | :--- |
| `lemmajet-core` | `org.lemmajet` | `--release 8` | Core interfaces, `ModelInfo`, enums, `LanguageModelProvider` SPI (`11.1 KiB` / `9.9 KiB` / `139.1 KiB`) |
| `lemmajet-models` | `org.lemmajet.models` | `--release 8` | `ServiceLoader` router `LemmaJetModels` (`6.6 KiB` / `5.1 KiB` / `95.5 KiB`) |
| `lemmajet-lang-pl` | `org.lemmajet.lang.pl` | `--release 8` | Polish pack: 36 models + `PolishModels` + SPI (`8.00 MiB` / `8.55 MiB` / `287.1 KiB`) |
| `lemmajet-lang-en` | `org.lemmajet.lang.en` | `--release 8` | English pack: 36 models + `EnglishModels` + SPI (`1.62 MiB` / `1.58 MiB` / `287.3 KiB`) |
| `lemmajet-lang-de` | `org.lemmajet.lang.de` | `--release 8` | German pack: 36 models + `GermanModels` + SPI (`5.61 MiB` / `5.92 MiB` / `287.0 KiB`) |
| `lemmajet-lang-es` | `org.lemmajet.lang.es` | `--release 8` | Spanish pack: 36 models + `SpanishModels` + SPI (`9.39 MiB` / `10.25 MiB` / `287.1 KiB`) |
| `lemmajet-lang-fr` | `org.lemmajet.lang.fr` | `--release 8` | French pack: 36 models + `FrenchModels` + SPI (`3.76 MiB` / `3.93 MiB` / `286.9 KiB`) |
| `lemmajet-lang-cs` | `org.lemmajet.lang.cs` | `--release 8` | Czech pack: 36 models + `CzechModels` + SPI (`7.48 MiB` / `7.97 MiB` / `286.8 KiB`) |
| `lemmajet-lang-all` | `org.lemmajet.lang.all` | `--release 8` | One-line aggregator depending on core, models & all 6 packs (`2.7 KiB` / `2.7 KiB` / `93.2 KiB`; ~35.9 MiB runtime JARs total) |
| `lemmajet-lucene` | `org.lemmajet.lucene` | `--release 11` | Lucene 9.12.3 / Solr 9 `LemmaJetFilter` & `LemmaJetFilterFactory` (`5.2 KiB` / `4.9 KiB` / `104.2 KiB`) |

Full-corpus release packs include all 18 canonical `Profile` tiers (`xxs`..`xl` × `precision`, `balanced`, `recall`) in both `stem` and `lemma` modes (`6 × 2 × 18 = 216` models) under `src/main/java/`. Each language module also defines a `seed-fallback` Maven profile used automatically if `src/main/java/` is absent.

---

## Building & Testing

### Maven Build & Tests (Local or Docker)

```bash
# Run full 10-module Maven reactor tests locally
mvn -B -f pkg/java/pom.xml clean test

# Build .jar, -sources.jar, and -javadoc.jar for all 10 modules
mvn -B -f pkg/java/pom.xml package

# Or run via Docker without a local JDK/Maven installation
docker run --rm -v "$PWD/pkg/java:/work" -v lemmajet-m2:/root/.m2 -w /work \
  maven:3.9-eclipse-temurin-21-alpine mvn -B clean test
```

---

## Security Sandbox & ProGuard / R8 Compatibility

- **Explicit `ClassLoader` `ServiceLoader` Discovery**: `LemmaJetModels` discovers packs via `ServiceLoader.load(LanguageModelProvider.class, LemmaJetModels.class.getClassLoader())` inside an Initialization-on-Demand `ProviderHolder`—never `Thread.currentThread().getContextClassLoader()` and never `Class.forName(...)`. This works safely under OSGi, Apache Solr/Lucene, Elasticsearch/OpenSearch `plugin-security.policy`, and restricted `SecurityManager` sandboxes.
- **Zero Side Effects**: No JNI, no file or network I/O, and no global mutable caches.
- **Bundled ProGuard / R8 Rules**: Each module ships its own keep rules merged automatically by Android R8 / ProGuard:
  - `lemmajet-core`: `META-INF/proguard/lemmajet-core.pro` (keeps `Stemmer`, `Lemmatizer`, `LanguageModelProvider`, `Language`, `Mode`, `Profile`, `ModelInfo`)
  - `lemmajet-models`: `META-INF/proguard/lemmajet.pro` (keeps `LemmaJetModels` and `LanguageModelProvider`)
  - `lemmajet-lang-<iso>`: `META-INF/proguard/lemmajet-lang-<iso>.pro` (keeps `org.lemmajet.lang.<iso>.<Lang>LanguageModelProvider` no-arg constructor for `ServiceLoader` plus `org.lemmajet.lang.<iso>.**`)

---

## License

MIT License. Copyright (c) 2026 Michal Šrajer and LemmaJet Contributors.
