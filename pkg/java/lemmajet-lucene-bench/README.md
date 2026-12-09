# LemmaJet Lucene 9.12.3 Benchmark

Self-contained, reproducible 5-perspective benchmark comparing **LemmaJet (`lg-balanced`)** against standard Lucene `9.12.3` analyzers (`NoStemmer`, `KStemFilter`, `SnowballFilter`, `StempelFilter`, `MorfologikFilter`) on real multi-genre corpora (`example-docs-en.zip` and `example-docs-pl.zip`).

---

## Quick Start (Prebuilt Docker Image)

Reproduce the full 5-perspective benchmark with a single command:

```bash
docker run --rm ghcr.io/lemmajet/lemmajet-lucene-bench
```

To save both `report.md` and `report.json` to your local machine:

```bash
mkdir -p ./bench-out
docker run --rm -v "$(pwd)/bench-out:/out" \
  ghcr.io/lemmajet/lemmajet-lucene-bench --out-dir /out
```

### Run on Your Own Corpus (`.zip` or `.txt`)

Mount your own `.zip` archive (containing `.txt` documents) or `.txt` file (paragraphs separated by blank lines) and pass `--en-docs` / `--pl-docs`:

```bash
docker run --rm \
  -v /path/to/my-en-docs.zip:/data/en.zip:ro \
  -v /path/to/my-pl-docs.zip:/data/pl.zip:ro \
  ghcr.io/lemmajet/lemmajet-lucene-bench \
  --en-docs /data/en.zip --pl-docs /data/pl.zip
```

Optional flags:
- `--threads N` — set concurrency for the multi-thread `TokenStream` scaling test (default: `min(4, cpus)`).
- `--max-docs N` — cap the number of documents loaded from each corpus.
- `--out-dir /out` — write `report.md` and `report.json` to `/out`.

### Build Locally from Source

```bash
docker build -f pkg/java/lemmajet-lucene-bench/Dockerfile -t lemmajet-lucene-bench .
docker run --rm lemmajet-lucene-bench
```

---

## Benchmark Summary (Apple M4, `aarch64`, JDK 21, `lg-balanced`)

**Workloads:**
- **English (`en`):** `867` real multi-genre docs (`2.39 MB` raw text, `453,246` tokens) + `6,001` held-out multi-form `(word, lemma)` pairs + `32`-variant BM25 retrieval suite.
- **Polish (`pl`):** `732` real multi-genre docs (`2.38 MB` raw text, `382,928` tokens) + `6,008` held-out multi-form `(word, lemma)` pairs + `20`-query BM25 retrieval suite.

### 1. Throughput, Multi-Thread Scaling & Indexing Speed
- **Lock-free multi-thread scaling:** All LemmaJet trie, LUT, and exception arrays live in `private static final` fields shared across all threads with zero locks and zero per-thread dictionary copies.
  - **English:** `LemmaJet lemma` scales **3.89x** on 4 threads (`14.99 → 58.30 M tok/s`, vs `SnowballFilter` `28.11 M tok/s`).
  - **Polish:** `LemmaJet lemma` scales **3.86x** on 4 threads (`11.86 → 45.78 M tok/s`), while `MorfologikFilter` scales **3.05x** (`1.10 → 3.36 M tok/s` — **13.6x slower** under 4 threads due to `589.2 B/tok` per-thread allocation).
- **End-to-end `IndexWriter`:**
  - **English:** `LemmaJet lemma` (`6.92 M tok/s`, `13,231 docs/s`) is **1.55x faster than `SnowballFilter`** (`4.48 M tok/s`) and slightly faster than `NoStemmer` (`6.70 M tok/s`) because vocabulary compression reduces inverted-index work.
  - **Polish:** `LemmaJet` (`5.08–5.22 M tok/s`, `9,719–9,984 docs/s`) runs at **97%–99% of `NoStemmer` speed** and **6.46x–6.63x faster than `MorfologikFilter`** (`0.79 M tok/s`).

### 2. Morphological Quality (`0–100%` B-Cubed & Exact Lemma)
- **English (`n=6,001` complete multi-form families):** `LemmaJet lemma` achieves **`99.40%` B-Cubed F1** (`100.00%` Precision, `98.81%` Recall, **`98.87%` Exact Lemma**) vs `Snowball` (`96.43%` F1) and `KStem` (`94.18%` F1).
- **Polish (`n=6,008` complete multi-form families):** `LemmaJet lemma` achieves **`98.28%` B-Cubed F1** (`100.00%` Precision, `96.61%` Recall, **`96.87%` Exact Lemma**) vs `Morfologik` (`83.69%` F1, `80.28%` Exact) and `Stempel` (`66.23%` F1).

### 3. Search Retrieval (BM25)
- **English (32-Variant Sentence Test):** `LemmaJet lemma` matches **`29 / 32 (90.6%)`** vs `Snowball` (`11 / 32 = 34.4%`), `KStem` (`9 / 32 = 28.1%`), and `NoStemmer` (`0 / 32`).
- **Polish (20-Query Inflection Test):** `LemmaJet lemma` matches **`18 / 20 (90.0%)`**, matching `Morfologik` (`18 / 20`) and outperforming `Stempel` (`2 / 20 = 10.0%`).

### 4. Index Footprint & Vocabulary Compression
- **Polish (`59,698` unique terms):** `LemmaJet` cuts unique terms by **`48.6%–48.8%`** (`30,551–30,700` terms) and shrinks the Lucene index by **`24.7%`** (`1,454.3 KB → 1,094.6–1,115.1 KB`), beating `Morfologik` (`35,200` terms, `1,321.6 KB`) and `Stempel` (`36,858` terms, `1,201.2 KB`).
- **English (`25,480` unique terms):** `LemmaJet` cuts unique terms by **`25.5%–25.8%`** (`18,911–18,971` terms, `1,110.2 → 1,002.2 KB`) while preserving `100.00%` B-Cubed Precision.

### 5. Cold-Start, GC Allocation & Deployment Footprint
- **Zero filter allocation (`0.1 B/tok`):** Eliminates the `589.2 B/tok` (`Morfologik`) and `113.6 B/tok` (`Stempel`) per-token heap churn that drives G1GC pauses under high QPS. In Polish `IndexWriter`, LemmaJet reduces total indexing heap allocation by **42% even below `NoStemmer`** (`67.5 B/tok` vs `117.8 B/tok`, and `816.8 B/tok` for `Morfologik`).
- **Fast cold-start & tiny JARs:** `2.52 ms` (`en`) / `10.46 ms` (`pl`) init; **`172.0 KB`** (`en`) and **`852.3 KB`** (`pl`) self-contained Java 8+ JARs vs **`5,944.4 KB`** for `Morfologik`.
