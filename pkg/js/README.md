# LemmaJet

Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers for JavaScript and TypeScript across 6 languages: Polish (`pl`), English (`en`), German (`de`), Spanish (`es`), French (`fr`), and Czech (`cs`).

[![NPM](https://img.shields.io/npm/v/lemmajet.svg)](https://www.npmjs.com/package/lemmajet)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Website: lemmajet.org](https://img.shields.io/badge/Website-lemmajet.org-green.svg)](https://lemmajet.org)

---

## Key Features

- **Zero Runtime Dependencies**: Pure ES modules with no external dependencies whatsoever.
- **100% Tree-Shakable**: Subpath exports ensure your bundler (Vite, Rollup, Webpack, esbuild) includes only the exact language and profile you import. Unused profiles add 0 bytes to client bundles.
- **Sub-Microsecond Latency**: Pure JavaScript radix suffix-trie and DAG evaluation with instant cold-start in browser or Node.js.
- **Dual Operating Modes**:
  - **Stemmers** (`lemmajet/stemmer/<lang>`): High-recall equivalence class clustering for client-side and full-text search indexing.
  - **Lemmatizers** (`lemmajet/lemmatizer/<lang>`): Exact canonical dictionary forms for client NLP and entity normalization.
- **TypeScript First**: Full `.d.ts` type definitions included with typed signatures.

---

## Installation

```bash
npm install lemmajet
```

---

## Quickstart

### 1. Default Profiles (Recommended)

Default profiles point to `md_balanced` (medium footprint, optimal balance of precision and recall):

```javascript
// Stemmer (ESM / TypeScript)
import { stem, stemWords } from "lemmajet/stemmer/pl";

console.log(stem("programistami")); // -> 'programist'
console.log(stemWords(["książka", "książkami"])); // -> ['książk', 'książk']

// Lemmatizer (ESM / TypeScript)
import { lemmatize, lemmatizeWords } from "lemmajet/lemmatizer/pl";

console.log(lemmatize("poszliśmy")); // -> 'pójść'
console.log(lemmatizeWords(["koty", "psami"])); // -> ['kot', 'pies']
```

Default exports are also supported:

```javascript
import stem from "lemmajet/stemmer/en";
console.log(stem("running")); // -> 'run'

import lemmatize from "lemmajet/lemmatizer/de";
console.log(lemmatize("Häuser")); // -> 'Haus'
```

### 2. Snowball Drop-In Compatibility

LemmaJet provides drop-in compatibility with official Snowball JavaScript algorithms (`stemmer-snowball.js`):

```javascript
// Import language-specific class or Snowball camelCase functions:
import { EnglishStemmer, stemWord, stemWords } from "lemmajet/stemmer/en";

// 1. Function API (snowball stemWord / stemWords)
console.log(stemWord("running")); // -> 'run'
console.log(stemWords(["running", "faster"])); // -> ['run', 'fast']

// 2. Class instance API (identical to stemmer-snowball)
const stemmer = new EnglishStemmer();
console.log(stemmer.stemWord("running")); // -> 'run'
console.log(stemmer.stemWords(["cats", "dogs"])); // -> ['cat', 'dog']

// 3. Static class methods also supported:
console.log(EnglishStemmer.stemWord("running")); // -> 'run'
console.log(EnglishStemmer.stemWords(["cats", "dogs"])); // -> ['cat', 'dog']

// Lemmatizers also support drop-in Snowball stemWord / stemWords:
import { EnglishLemmatizer } from "lemmajet/lemmatizer/en";
const lemmatizer = new EnglishLemmatizer();
console.log(lemmatizer.stemWord("went")); // -> 'go' (true headword lemma!)
console.log(lemmatizer.stemWords(["mice", "went"])); // -> ['mouse', 'go']
```

### 3. Specific Pareto Profile

Import any specific Pareto operating point directly:

```javascript
// High-recall Polish stemmer
import { stem } from "lemmajet/stemmer/pl/xl_recall";

// Compact French lemmatizer
import { lemmatize } from "lemmajet/lemmatizer/fr/xs_balanced";
```

### 4. Package & `ModelInfo` Metadata (`0.9.0`)

```javascript
import { VERSION, SUPPORTED_LANGUAGES, DEFAULT_PROFILE } from "lemmajet";
import { MODEL_INFO } from "lemmajet/lemmatizer/pl";

console.log(`LemmaJet v${VERSION}`); // "LemmaJet v0.9.0"
console.log(`Supported: ${SUPPORTED_LANGUAGES.join(", ")}`);
console.log(`Default: ${DEFAULT_PROFILE}`);

// Each emitted stemmer/lemmatizer module exports MODEL_INFO (typed as ModelInfo in .d.ts)
console.log(MODEL_INFO.name, MODEL_INFO.mode, MODEL_INFO.version, MODEL_INFO.f1);
```

`ModelInfo` fields: `name`, `language`, `language_name`, `mode`, `size`, `variant`, `version`, `created_at`, `vocabulary_size`, `unique_exceptions`, `precision`, `recall`, and `f1`.

---

## Tree-Shaking Guarantee

`lemmajet` marks `"sideEffects": false` and provides dedicated subpath exports. When you import `lemmajet/stemmer/en`, modern bundlers will only bundle the ~100 KB English stemmer module. No other languages or lemmatizer tables are loaded into your bundle.

---

## Supported Languages & Profiles

| Language Code | Language | Default Profile |
| :--- | :--- | :--- |
| `pl` | Polish | `md_balanced` |
| `en` | English | `md_balanced` |
| `de` | German | `md_balanced` |
| `es` | Spanish | `md_balanced` |
| `fr` | French | `md_balanced` |
| `cs` | Czech | `md_balanced` |

### Profile Footprints & Variants

- **Sizes**: `xxs` (~5 KB), `xs` (~15 KB), `sm` (~40 KB), `md` (~120 KB), `lg` (~350 KB), `xl` (~1 MB)
- **Variants**: `precision` ($F_{0.5}$), `balanced` ($F_{1.0}$), `recall` ($F_{2.0}$)

---

## Architecture & Optimization Internals

LemmaJet models execute a unified, high-performance 4-stage inference pipeline:
1. **Stage 1 (Surface Exception Lookup)**: $O(1)$ fast path for irregular and suppletive forms.
2. **Stage 2 (Prefix Trie & Enclitic Stripping)**: Longest-match forward prefix stripping with protective overrides for false prefixes.
3. **Stage 3 (Reversed Suffix-Trie Transducer)**: High-speed reversed character matching computing the longest valid `(cut, add)` rule.
4. **Stage 3.5 (Synthetic Stem-Bridge Lookup)**: Unifies stemming and lemmatization by resolving intermediate regularized stems to canonical dictionary lemmas in $O(1)$.

For deep technical specifications, TypedArray state automaton mechanics, and V8 JIT inline cache optimizations, see the bundled architecture guides:
- [`Model Inference & Stem-Bridge Architecture`](docs/model-inference-and-bridge-architecture.md): Language-agnostic specification of the universal 4-stage inference engine and stem bridging.
- [`JavaScript & V8 Engine Optimizations`](docs/javascript-emitter-optimizations.md): Flat `Int32Array` state machines, monomorphic object shapes, inlined exception lookups, and V8 inline caching.

---

## License

MIT License. Copyright (c) 2026 Michal Šrajer and LemmaJet Contributors.

