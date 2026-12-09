# Java Emitter (`java/emitter.py`) & Runtime Architecture & Optimizations

This document explains how LemmaJet's optimized Java emitter and standalone `lemmajet-core` / `lemmajet-lucene` runtime implement the [Universal 4-Stage Inference Pipeline](model-inference-and-bridge-architecture.md) in pure, zero-dependency **Java 8+ (`--release 8`, classfile v52)** bytecode. It details why the finalized stack (`layout="bfs"`, zero-copy `String` fast path, `2 KB` exception Bloom prefilter, `FreqInlineSize` method splitting with `final` local hoisting, lazy `ExcHolder`, and allocation-free `*InPlace` `char[]` API) delivers **17–32M tok/s (`String`)** and **20–39M tok/s (`char[]`)** on Apple M4 and **7.2–16.1M tok/s (`String`)** / **8.1–20.4M tok/s (`char[]`)** on x86_64 (Intel Core i5-6500) with **8–44 B/tok** allocation, and documents which optimizations were adopted or rejected after multi-architecture verification.

> **Distribution Notice**:
> This document is the canonical engineering reference for LemmaJet's standalone Java Maven packs (`pkg/java/`) and Lucene/Solr/Elasticsearch `TokenFilter` integration (`lemmajet-lucene`), so JVM systems engineers understand every bytecode-size, JIT-inlining, class-initialization, and Unicode contract.

---

## 1. Why the Baseline Java Emitter Bottlenecked

Profiling the initial Java emitter against HotSpot C2 (`-Xms1g -Xmx1g`) and comparing across ARM64 (Apple M4) and x86_64 (Intel Core i5-6500) exposed four structural bottlenecks:

1. **Per-Token `char[]` and `String` Allocation on the `String` Path**:
   - Every `stem(String)` / `lemmatize(String)` call allocated `word.toCharArray()` (to normalize and pass to `stemNormalized`) plus a scratch `char[] dst` and a `new String(...)` result — even when the word was already lowercase and returned unchanged (`50%+` of tokens in Zipfian streams).
2. **Eager FNV-1a Hashing on Every Token**:
   - Stage 1 (whole-word exception), Stage 2.1 (post-prefix exception), and Stage 3.5 (synthetic stem-bridge) computed a full 32-bit FNV-1a loop over the token before checking whether the exception table could possibly contain a match, even when `EXC_LEN_MASK` or a compact Bloom filter could reject `95%+` of misses in `O(1)` arithmetic.
3. **Monolithic `stemNormalized` Exceeding C2 `FreqInlineSize = 325 B`**:
   - Keeping prefix walking, suffix DAT walking, bridge lookup, tail substitution, and rare fallback paths (surrogate counting, buffer resize retry, special casing) inside a single large `stemNormalized` method pushed its bytecode size well past HotSpot C2's `FreqInlineSize` (`325` bytes) limit. On register-constrained x86_64 cores and C1/ART, this prevented inlining of hot loops and forced repeated static field loads inside inner loops.
4. **Eager `<clinit>` Decoding of Exception Tables**:
   - Decoding the entire exception hash table, `String` pool, and Bloom filter eagerly in the outer model class's `<clinit>` added `5%–29%` startup latency even for callers that only inspect metadata or short-circuit before hitting exceptions.

---

## 2. The Selected Stack of Java Runtime Optimizations

Every optimization below was verified against the baseline Java reference and Python/JS/C models with **0 mismatches** across `pl_lemma`, `pl_stem`, `en_lemma`, and `en_stem` (`280,681` Polish rows and `59,650` English rows in `Dump.java`, plus `374,203` Polish and `79,495` English checks in `InPlaceParity.java`), compiled with `javac --release 8`.

### 2.1 UTF-16 Double-Array Trie (`layout="bfs"`) & Base-32768 MUTF-8 Chunking

- **BFS Double-Array Trie (`layout="bfs"`)**: Both Stage 2 (prefix) and Stage 3 (reversed suffix) are compiled into flat `int[]` / `short[]` Double-Array Trie tables (`DAT_BASE`, `DAT_CHECK`, `DAT_OP`, `DAT_NEED`, `PFX_DAT_*`) using breadth-first first-fit slot packing (`layout="bfs"`).
- **Base-32768 MUTF-8 String-Literal Chunking (`64 KB` `<clinit>` Limit)**:
  - The JVM specification enforces a hard **65,535-byte** limit on both `<clinit>` bytecode size and any single CONSTANT_Utf8 literal.
  - Emitting raw Java array initializers (`new int[]{ ... }`) for large models (such as Polish `xl-balanced`) blows past the 64 KB `<clinit>` limit.
  - Instead, LemmaJet encodes numeric tables as **Base-32768** `String` chunks (`0x0080..0x807F`, avoiding NUL `0x0000` and surrogate ranges `0xD800..0xDFFF` so every `char` encodes as a valid 2-byte or 3-byte Modified UTF-8 sequence) split across chunked `private static final String[] *_CHUNKS` constants and decoded by compact outer-class helpers (`decodeIntArray`, `decodeShortArray`, `decodeLongArray`).

### 2.2 Zero-Copy `String` Fast Path (`LOWER` LUT + `EXC_RESULT_STR`)

For `stem(String)` / `lemmatize(String)`:
- **`LOWER` LUT Capped at `0xD800`**: `JavaTableContext` computes `lower_lut_len` up to `0xD800` (never overlapping UTF-16 surrogate code units `0xD800..0xDFFF`).
- **Single-Pass `word.charAt(i)` Scan**:
  - The fast path scans `word.charAt(i)` directly without allocating `char[]`.
  - If any character is uppercase, `\u0130` (Turkish dotted `İ`), `\u03a3` (Greek `Σ`, which has context-dependent final-sigma `ς` lowering under `Locale.ROOT`), or a UTF-16 surrogate (`>= 0xD800`), control transfers immediately to the cold `stemSlow(String)` / `stemSpecialLower(String)` fallback.
- **Zero-Allocation Output & Identity Contract**:
  - **No-op / unchanged**: returns `word` itself (exact object-reference identity `result == word`).
  - **Exception hit**: returns precomputed `EXC_RESULT_STR[slot]` directly (or `word` if `word.equals(EXC_RESULT_STR[slot])`, preserving the `result == word` identity contract).
  - **Cut-only**: returns `word.substring(0, keep)` (zero `char[]` scratch).
  - **Cut + add**: returns `word.substring(0, keep).concat(ADD_STR[op])` using pre-interned `ADD_STR` constants.

### 2.3 `2 KB` `long[256]` Exception Bloom Prefilter & Lazy FNV-1a

Before computing FNV-1a or touching the exception hash table:
1. **`EXC_LEN_MASK` (`long`)**: Rejects any candidate length `len` not present in the exception set in 1 bitwise instruction (without initializing `ExcHolder`).
2. **`2 KB` `long[256]` `EXC_BLOOM` (16,384 bits)**:
   - Built at `<clinit>` time inside `ExcHolder` from all exception keys.
   - Each probe computes a cheap 4-point structural hash from `(len, first, secondLast, last)`:
     ```java
     int h = (len * 0x9e3779b1) ^ (last * 0x85ebca77)
           ^ (first * 0xc2b2ae3d) ^ (secondLast * 0x27d4eb2f);
     h ^= (h >>> 16);
     ```
   - Two bit positions are tested in `EXC_BLOOM`: `bit1 = h & 63` at `(h >>> 6) & 255` and `bit2 = (h >>> 12) & 63` at `(h >>> 18) & 255`.
3. **Lazy FNV-1a**: Only when both `EXC_LEN_MASK` and `EXC_BLOOM` pass does `lookupExc` compute the full 32-bit FNV-1a hash and probe `EXC_HASH`.

> [!WARNING]
> **Critical Parity Invariant (`lookupExcTwo` Concatenation Boundary)**:
> Stage 3.5 (synthetic stem-bridge) probes `lookupExcTwo(a, aOff, aLen, b, bOff, bLen)` on the logical concatenation `a[aOff..aOff+aLen) + b[bOff..bOff+bLen)` without allocating a temporary array. Its Bloom prefilter **must** guard `totalLen == 0` and resolve `(first, secondLast, last)` across all boundary cases (`aLen == 0`, `bLen == 0`, `bLen == 1`) identically to a contiguous slice:
> - `first = (aLen > 0) ? a[aOff] : b[bOff]`
> - `last = (bLen > 0) ? b[bOff + bLen - 1] : a[aOff + aLen - 1]`
> - `secondLast`: if `bLen >= 2` -> `b[bOff + bLen - 2]`; else if `bLen == 1` -> `(aLen > 0 ? a[aOff + aLen - 1] : first)`; else (`bLen == 0`) -> `(aLen >= 2 ? a[aOff + aLen - 2] : first)`.

### 2.4 C2 JIT Inlining (`FreqInlineSize = 325 B`), `final` Local Hoisting & Hot/Cold Method Splitting

- **Hot/Cold Splitting**:
  - `stemNormalized` is split into compact, single-purpose `private static` helpers (`walkPrefix`, `walkSuffix`, `applyBestOp`) while rare edge cases (`stemSlow`, `stemSpecialLower`, `stemInPlaceSpecialLower`, `countCodePoints`, `lookupBridge`) live in separate cold methods.
  - Keeping each hot helper under HotSpot C2's `FreqInlineSize = 325 B` threshold ensures C2 inlines the hot path consistently across **Temurin JDK 8, 11, 17, and 21** without hitting an inlining cliff.
- **`final` Local Hoisting**:
  - Inside hot loops (`walkPrefix`, `walkSuffix`, `walkPrefixStr`, `walkSuffixStr`), `static final` table references (`DAT_BASE`, `DAT_CHECK`, `DAT_OP`, `DAT_NEED`, `CHAR_CID`, `PFX_DAT_*`) are hoisted into `final` local variables. This eliminates redundant field reloads and improves register allocation on x86_64 (`+6.6%` to `+18.9%` `char_zipf`, `+12.4%` to `+24.8%` `inplace_zipf` on Intel Core i5-6500).

### 2.5 Lazy Sibling `ExcHolder` & `expose_holder=True` Composition

- **Lazy `ExcHolder`**:
  - Exception tables (`EXC_HASH`, `EXC_WOFF`, `EXC_WLEN`, `EXC_SOFF`, `EXC_SLEN`, `EXC_POOL`, `EXC_RESULT_STR`, `EXC_BLOOM`) live in a nested `private static final class ExcHolder`.
  - Primitive constants (`EXC_MASK`, `EXC_LEN_MASK`, `EXC_BLOOM_MASK`) remain on the outer class so short-circuit checks do not trigger `ExcHolder` initialization.
  - This cuts `clinitOnly` latency by **`-5.4%` to `-28.8%`** with zero steady-state throughput regression.
- **Zero Cross-Initialization & Zero `access$XXX` Bridges (`--release 8`)**:
  - When `expose_holder=True` (used by `pkg/java/` language packs for lazy singleton `Holder.INSTANCE`), all table-decoding helpers (`decodeIntArray`, `decodeShortArray`, `decodeLongArray`, `buildLowerLut`, `buildExcBloom`) are placed on the **outer class as package-private `static` methods**, and `ExcHolder` fields are package-private `static final`.
  - Under `--release 8` (before JDK 11 nestmates), this guarantees `Holder` and `ExcHolder` never cross-initialize each other and `javac` emits **zero synthetic `access$XXX` bridge methods**.

### 2.6 Allocation-Free `*InPlace` `char[]` API & Lucene `CharTermAttribute` Integration

- **In-Place `char[]` Methods**:
  - `int stemInPlace(char[] buf, int off, int len)` and `int stemLowerInPlace(char[] buf, int off, int len)` (plus `lemmatizeInPlace` / `lemmatizeLowerInPlace` on lemmatizers, exposed as Java 8 `default` methods on `org.lemmajet.Stemmer` and `org.lemmajet.Lemmatizer`).
  - **Return contract**:
    - `UNCHANGED` (`-1`) if the token is unchanged (or arguments are invalid: `buf == null`, `off < 0`, `len <= 0`, `off > buf.length - len`).
    - `~requiredLen` (`-(requiredLen + 1) < -1`) if `buf.length - off < requiredLen` — callers recover `requiredLen = ~rc` (or `Stemmer.requiredLength(rc)`), resize the buffer, and retry.
    - `newLen >= 0` when mutated in place.
  - **Overlap-Safe Prefix Stripping & Special Lowering**:
    - Normal case-changed tokens are lowercased directly inside `buf[off..off+len)` and passed to `stemNormalized(buf, off, len, buf, off, bufRemaining, ...)`, which uses overlap-safe `System.arraycopy` for prefix stripping.
    - Special-casing tokens (`\u0130`, `\u03a3`, surrogates) — checked across both `c < lower_lut_len` and `else if` branches — delegate to `stemInPlaceSpecialLower`.
- **Lucene `LemmaJetFilter`**:
  - `org.lemmajet.lucene.LemmaJetFilter` calls `stemLowerInPlace` (when `assumeLowercased == true`) or `stemInPlace` directly on `CharTermAttribute.buffer()` (`termAtt.buffer()`, `0`, `termAtt.length()`), calling `termAtt.resizeBuffer(~rc)` and retrying only on the rare `rc < -1` expansion case. This eliminates per-token `char[]` scratch buffers in Lucene/Solr/Elasticsearch analysis chains.

---

## 3. Ideas Evaluated & Rejected

| Idea | Outcome | Empirical Evidence |
|---|---|---|
| **Frequency-ordered DAT (`layout="freq"`)** | **REJECTED** | On Intel Core i5-6500, `layout="freq"` regressed `-2.4%` to `-12.8%` on `char_zipf` and `-6.9%` to `-14.7%` on `inplace_zipf` vs `layout="bfs"`, while adding a build-time `word_freqs` dependency. |
| **Packed `long[]` DAT (`--packed-long`)** | **REJECTED** | Does not compose with the zero-copy `String` fast path and regressed `-5%` to `-8%` on Apple M4. |
| **`ThreadLocal` scratch buffers** | **REJECTED** | Unnecessary once the `String` fast path uses zero `char[]` scratch and Lucene callers use `*InPlace` directly on `CharTermAttribute.buffer()`. |
| **Switch/jump tables & `int2` / compact tables** | **REJECTED** | Neutral or negative throughput vs BFS DAT across both M4 and x86_64. |
| **Java runtime token cache** | **REJECTED** | Uncached Java already runs at 17–39M tok/s; a `HashMap`/array probe + miss update adds allocation and cache pressure (unlike Python/JS where trie traversal is 10–20× slower). Caching, if desired, belongs in the caller. |

---

## 4. Packaging, Compatibility & GraalVM Native Image

- **Bytecode Compatibility**:
  - `lemmajet-core`, `lemmajet-models`, and all `lemmajet-lang-*` packs compile with `javac --release 8` (classfile v52), supporting Java 8 through Java 27+.
  - `lemmajet-lucene` compiles with `--release 11` against Apache Lucene 9.x (`CharTermAttribute`).
- **`<clinit>` Size Verification**:
  - Automated tests verify that even the largest `xl-balanced` models compile cleanly under `--release 8` without exceeding the 64 KB `<clinit>` bytecode limit.
- **GraalVM Native Image**:
  - Every `pkg/java/` module (`lemmajet-core`, `lemmajet-models`, `lemmajet-lang-pl`..`cs`, `lemmajet-lang-all`) ships `META-INF/native-image/org.lemmajet/<artifact>/native-image.properties` with `--initialize-at-build-time=org.lemmajet` (or `org.lemmajet.lang.<lang>`), placing decoded DAT and exception tables directly in the native-image heap for `0 ms` startup `<clinit>`.
  - `org.lemmajet.lucene` is intentionally excluded from build-time initialization so Lucene's `TokenFilter` classes initialize at runtime.

---

## 5. Multi-Architecture Acceptance Benchmark Results

Measured on **production-emitted** `md-balanced` models (`emit_java(..., layout="bfs")`, compiled with `javac --release 8`), using `-Xms1g -Xmx1g` and taking the median of 3 independent runs × 5 rounds (`ClinitProbe`: median of 3 runs). Parity: **0 mismatches** across all 4 models (`280,681` Polish / `59,650` English `Dump.java` rows; `374,203` Polish / `79,495` English `InPlaceParity.java` checks).

### Apple M4 (Temurin JDK `27.0.1.1`)

| Model | `str_zipf` (M tok/s) | `alloc` (B/tok) | `char_zipf` (M tok/s) | `inplace_zipf` (M tok/s) | `inplace_lower_zipf` (M tok/s) | `char_cold` (M tok/s) | `clinitOnly` (ms) | `clinit+1st` (ms) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `pl_lemma` | 17.09 | 41 | 20.26 | 19.89 | 20.76 | 15.84 | 9.86 | 9.75 |
| `pl_stem` | 18.54 | 27 | 21.29 | 20.33 | 21.32 | 16.07 | 11.82 | 12.28 |
| `en_lemma` | 32.48 | 8 | 38.62 | 34.66 | 36.44 | 40.26 | 2.08 | 2.85 |
| `en_stem` | 30.20 | 8 | 34.46 | 33.63 | 34.83 | 35.50 | 3.01 | 3.58 |

### Intel Core i5-6500 (Remote x86_64 Docker Host, 256 KB L2/core, 6 MB L3, `--cpuset-cpus=0`, Temurin JDK `21.0.13.1`)

| Model | `str_zipf` (M tok/s) | `alloc` (B/tok) | `char_zipf` (M tok/s) | `inplace_zipf` (M tok/s) | `inplace_lower_zipf` (M tok/s) | `char_cold` (M tok/s) | `clinitOnly` (ms) | `clinit+1st` (ms) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `pl_lemma` | 7.25 | 44 | 9.35 | 8.48 | 8.94 | 7.53 | 43.15 | 48.04 |
| `pl_stem` | 7.51 | 29 | 8.06 | 7.73 | 8.41 | 7.36 | 50.36 | 58.70 |
| `en_lemma` | 16.12 | 9 | 20.40 | 14.61 | 16.28 | 13.65 | 17.42 | 27.58 |
| `en_stem` | 13.85 | 9 | 16.25 | 14.83 | 15.19 | 11.84 | 16.65 | 26.98 |
