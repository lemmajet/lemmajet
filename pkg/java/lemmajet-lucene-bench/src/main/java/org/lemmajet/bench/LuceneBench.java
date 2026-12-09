/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.bench;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.en.KStemFilter;
import org.apache.lucene.analysis.morfologik.MorfologikFilter;
import org.apache.lucene.analysis.pl.PolishAnalyzer;
import org.apache.lucene.analysis.snowball.SnowballFilter;
import org.apache.lucene.analysis.standard.StandardTokenizer;
import org.apache.lucene.analysis.stempel.StempelFilter;
import org.apache.lucene.analysis.stempel.StempelStemmer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.LeafReaderContext;
import org.apache.lucene.index.Terms;
import org.apache.lucene.index.TermsEnum;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.util.BytesRef;
import org.lemmajet.Language;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.lucene.LemmaJetFilter;
import org.lemmajet.models.LemmaJetModels;
import org.tartarus.snowball.ext.EnglishStemmer;

/**
 * 5-Perspective Lucene 9.12.3 Benchmark for LemmaJet vs Standard Lucene Analyzers.
 *
 * Perspectives:
 *   1. Throughput, Multi-Thread Scaling & Indexing Speed (1T + NT TokenStream, IndexWriter)
 *   2. Morphological Quality (0-100% B-Cubed Prec/Rec/F1 + Exact Lemma %)
 *   3. Search Retrieval (32-Variant English Sentence BM25 + 20-Query Polish BM25)
 *   4. Index Footprint & Vocabulary Compression (Real Multi-Genre Corpus Unique Terms + Index Size)
 *   5. Cold-Start & Resource Usage (Alloc B/tok + Init ms + Artifact Size KB)
 */
public final class LuceneBench {

    private static final int WARMUP_ITERS = 2;
    private static final int MEASURE_ITERS = 5;

    private LuceneBench() {}

    public static void main(String[] args) throws Exception {
        String sourceDir = "src/main/java";
        String dataDir = "datasets";
        String enDocsPath = null;
        String plDocsPath = null;
        String outDir = null;
        String artifactSizesRaw = "";
        int threads = Math.min(4, Runtime.getRuntime().availableProcessors());
        int maxDocs = 0;

        for (int i = 0; i < args.length; i++) {
            if ("--source-dir".equals(args[i]) && i + 1 < args.length) {
                sourceDir = args[++i];
            } else if ("--data-dir".equals(args[i]) && i + 1 < args.length) {
                dataDir = args[++i];
            } else if ("--en-docs".equals(args[i]) && i + 1 < args.length) {
                enDocsPath = args[++i];
            } else if ("--pl-docs".equals(args[i]) && i + 1 < args.length) {
                plDocsPath = args[++i];
            } else if ("--out-dir".equals(args[i]) && i + 1 < args.length) {
                outDir = args[++i];
            } else if ("--artifact-sizes".equals(args[i]) && i + 1 < args.length) {
                artifactSizesRaw = args[++i];
            } else if ("--threads".equals(args[i]) && i + 1 < args.length) {
                threads = Math.max(1, Integer.parseInt(args[++i]));
            } else if ("--max-docs".equals(args[i]) && i + 1 < args.length) {
                maxDocs = Integer.parseInt(args[++i]);
            }
        }

        if (enDocsPath == null) {
            enDocsPath = Path.of(dataDir, "example-docs-en.zip").toString();
        }
        if (plDocsPath == null) {
            plDocsPath = Path.of(dataDir, "example-docs-pl.zip").toString();
        }

        Map<String, Double> artifactKb = parseArtifactSizes(artifactSizesRaw);
        try (Analyzer warm = noStemmerAnalyzer()) {
            analyzeSingleToken(warm, "warmup");
        }

        List<String> enDocs = loadDocs(Path.of(enDocsPath), maxDocs);
        List<String> plDocs = loadDocs(Path.of(plDocsPath), maxDocs);
        List<String[]> enGt = loadGroundTruth(Path.of(dataDir, "en_gt.tsv"));
        List<String[]> plGt = loadGroundTruth(Path.of(dataDir, "pl_gt.tsv"));

        List<LangReport> reports = new ArrayList<>();
        reports.add(runLanguageSuite("en", "English", enDocs, enGt, artifactKb, threads));
        reports.add(runLanguageSuite("pl", "Polish", plDocs, plGt, artifactKb, threads));

        String md = renderMarkdown(reports, sourceDir, threads);
        String json = renderJson(reports, sourceDir, threads);

        System.out.print(md);

        if (outDir != null && !outDir.isBlank()) {
            Path outPath = Path.of(outDir);
            Files.createDirectories(outPath);
            Files.writeString(outPath.resolve("report.md"), md, StandardCharsets.UTF_8);
            Files.writeString(outPath.resolve("report.json"), json, StandardCharsets.UTF_8);
        }
    }

    private static Map<String, Double> parseArtifactSizes(String raw) {
        Map<String, Double> map = new HashMap<>();
        if (raw == null || raw.isBlank()) {
            return map;
        }
        for (String entry : raw.split(",")) {
            String[] kv = entry.split("=", 2);
            if (kv.length == 2) {
                try {
                    map.put(kv[0].trim(), Double.parseDouble(kv[1].trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return map;
    }

    private static List<String> loadDocs(Path path, int maxDocs) throws IOException {
        List<String> docs = new ArrayList<>();
        if (path.toString().endsWith(".zip")) {
            try (ZipFile zf = new ZipFile(path.toFile(), StandardCharsets.UTF_8)) {
                Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.isDirectory() || !entry.getName().endsWith(".txt")) {
                        continue;
                    }
                    try (InputStream is = zf.getInputStream(entry)) {
                        String txt = new String(is.readAllBytes(), StandardCharsets.UTF_8).trim();
                        if (!txt.isEmpty()) {
                            docs.add(txt);
                            if (maxDocs > 0 && docs.size() >= maxDocs) {
                                break;
                            }
                        }
                    }
                }
            }
        } else {
            String all = Files.readString(path, StandardCharsets.UTF_8);
            for (String para : all.split("\\R\\s*\\R")) {
                String trimmed = para.trim();
                if (!trimmed.isEmpty()) {
                    docs.add(trimmed);
                    if (maxDocs > 0 && docs.size() >= maxDocs) {
                        break;
                    }
                }
            }
        }
        if (docs.isEmpty()) {
            throw new IOException("No documents loaded from " + path);
        }
        return docs;
    }

    private static List<String[]> loadGroundTruth(Path path) throws IOException {
        List<String[]> pairs = new ArrayList<>();
        if (!Files.exists(path)) {
            return pairs;
        }
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            int tab = line.indexOf('\t');
            if (tab > 0 && tab + 1 < line.length()) {
                pairs.add(new String[] {line.substring(0, tab), line.substring(tab + 1)});
            }
        }
        return pairs;
    }

    private static Profile resolveServerProfile(Language lang) {
        if (LemmaJetModels.supportedProfiles(lang).contains(Profile.LG_BALANCED)) {
            return Profile.LG_BALANCED;
        }
        return Profile.DEFAULT;
    }

    private static LangReport runLanguageSuite(
            String langCode,
            String langName,
            List<String> docs,
            List<String[]> gtPairs,
            Map<String, Double> artifactKb,
            int threads)
            throws Exception {

        Language lang = "en".equals(langCode) ? Language.EN : Language.PL;
        Profile profile = resolveServerProfile(lang);
        String profileLabel = profile == Profile.LG_BALANCED ? "lg-balanced" : "seed-default";

        List<PipelineSpec> specs = new ArrayList<>();
        if ("en".equals(langCode)) {
            specs.add(new PipelineSpec("NoStemmer (Standard+Lower)", false, false,
                    () -> noStemmerAnalyzer(), artifactKb.getOrDefault("none", 0.0)));
            specs.add(new PipelineSpec("KStemFilter", false, false,
                    () -> kstemAnalyzer(), artifactKb.getOrDefault("kstem", 0.0)));
            specs.add(new PipelineSpec("SnowballFilter (English)", false, true,
                    () -> snowballEnglishAnalyzer(), artifactKb.getOrDefault("snowball", 0.0)));
            specs.add(new PipelineSpec("LemmaJet stem (" + profileLabel + ")", false, false,
                    () -> lemmaJetAnalyzer(LemmaJetModels.stemmer(Language.EN, profile)),
                    artifactKb.getOrDefault("lemmajet-en", 0.0)));
            specs.add(new PipelineSpec("LemmaJet lemma (" + profileLabel + ")", true, false,
                    () -> lemmaJetAnalyzer(LemmaJetModels.lemmatizer(Language.EN, profile)),
                    artifactKb.getOrDefault("lemmajet-en", 0.0)));
        } else {
            specs.add(new PipelineSpec("NoStemmer (Standard+Lower)", false, false,
                    () -> noStemmerAnalyzer(), artifactKb.getOrDefault("none", 0.0)));
            specs.add(new PipelineSpec("StempelFilter (Polish)", false, false,
                    () -> stempelAnalyzer(), artifactKb.getOrDefault("stempel", 0.0)));
            specs.add(new PipelineSpec("MorfologikFilter (Polish)", true, true,
                    () -> morfologikAnalyzer(), artifactKb.getOrDefault("morfologik", 0.0)));
            specs.add(new PipelineSpec("LemmaJet stem (" + profileLabel + ")", false, false,
                    () -> lemmaJetAnalyzer(LemmaJetModels.stemmer(Language.PL, profile)),
                    artifactKb.getOrDefault("lemmajet-pl", 0.0)));
            specs.add(new PipelineSpec("LemmaJet lemma (" + profileLabel + ")", true, false,
                    () -> lemmaJetAnalyzer(LemmaJetModels.lemmatizer(Language.PL, profile)),
                    artifactKb.getOrDefault("lemmajet-pl", 0.0)));
        }

        long rawBytes = 0;
        for (String d : docs) {
            rawBytes += d.getBytes(StandardCharsets.UTF_8).length;
        }
        long totalTokens = runTokenStreamPass(specs.get(0).factory.get(), docs)[0];

        List<PipelineMetrics> results = new ArrayList<>();
        for (PipelineSpec spec : specs) {
            long initStart = System.nanoTime();
            Analyzer analyzer = spec.factory.get();
            analyzeSingleToken(analyzer, "running");
            long initEnd = System.nanoTime();
            double initMs = (initEnd - initStart) / 1e6;

            ThroughputRes ts = benchTokenStream(analyzer, docs);
            double mtTokPerSec = threads > 1
                    ? benchTokenStreamMultiThread(analyzer, docs, threads, totalTokens)
                    : ts.mTokPerSec;
            IndexRes idx = benchIndexWriter(analyzer, docs, totalTokens);
            QualityRes qual = evalBCubedAndExact(analyzer, gtPairs, spec.isLemmatizer);
            RetrievalRes ret = "en".equals(langCode)
                    ? evalEnglish32Variants(analyzer)
                    : evalPolish20Queries(analyzer);

            results.add(new PipelineMetrics(
                    spec.name, spec.isLemmatizer, spec.isPrimaryBaseline,
                    ts, mtTokPerSec, idx, qual, ret, initMs, spec.artifactKb));
            analyzer.close();
        }

        return new LangReport(langCode, langName, docs.size(), rawBytes / (1024.0 * 1024.0),
                totalTokens, gtPairs.size(), results);
    }

    private static Analyzer noStemmerAnalyzer() {
        return new Analyzer() {
            @Override
            protected TokenStreamComponents createComponents(String fieldName) {
                Tokenizer tok = new StandardTokenizer();
                return new TokenStreamComponents(tok, new LowerCaseFilter(tok));
            }
        };
    }

    private static Analyzer kstemAnalyzer() {
        return new Analyzer() {
            @Override
            protected TokenStreamComponents createComponents(String fieldName) {
                Tokenizer tok = new StandardTokenizer();
                TokenStream s = new LowerCaseFilter(tok);
                return new TokenStreamComponents(tok, new KStemFilter(s));
            }
        };
    }

    private static Analyzer snowballEnglishAnalyzer() {
        return new Analyzer() {
            @Override
            protected TokenStreamComponents createComponents(String fieldName) {
                Tokenizer tok = new StandardTokenizer();
                TokenStream s = new LowerCaseFilter(tok);
                return new TokenStreamComponents(tok, new SnowballFilter(s, new EnglishStemmer()));
            }
        };
    }

    private static Analyzer stempelAnalyzer() {
        return new Analyzer() {
            @Override
            protected TokenStreamComponents createComponents(String fieldName) {
                Tokenizer tok = new StandardTokenizer();
                TokenStream s = new LowerCaseFilter(tok);
                return new TokenStreamComponents(
                        tok, new StempelFilter(s, new StempelStemmer(PolishAnalyzer.getDefaultTable())));
            }
        };
    }

    private static Analyzer morfologikAnalyzer() {
        return new Analyzer() {
            @Override
            protected TokenStreamComponents createComponents(String fieldName) {
                Tokenizer tok = new StandardTokenizer();
                TokenStream s = new LowerCaseFilter(tok);
                return new TokenStreamComponents(tok, new MorfologikFilter(s));
            }
        };
    }

    private static Analyzer lemmaJetAnalyzer(final Stemmer model) {
        return new Analyzer() {
            @Override
            protected TokenStreamComponents createComponents(String fieldName) {
                Tokenizer tok = new StandardTokenizer();
                TokenStream s = new LowerCaseFilter(tok);
                return new TokenStreamComponents(tok, new LemmaJetFilter(s, model, true));
            }
        };
    }

    private static ThroughputRes benchTokenStream(Analyzer analyzer, List<String> docs)
            throws IOException {
        for (int i = 0; i < WARMUP_ITERS; i++) {
            runTokenStreamPass(analyzer, docs);
        }
        long bestNs = Long.MAX_VALUE;
        long totalTokens = 0;
        double bestAlloc = 0.0;
        for (int i = 0; i < MEASURE_ITERS; i++) {
            long a0 = currentThreadAllocatedBytes();
            long t0 = System.nanoTime();
            long[] res = runTokenStreamPass(analyzer, docs);
            long t1 = System.nanoTime();
            long a1 = currentThreadAllocatedBytes();
            totalTokens = res[0];
            long elapsed = t1 - t0;
            if (elapsed < bestNs) {
                bestNs = elapsed;
                if (a0 >= 0 && a1 >= a0 && totalTokens > 0) {
                    bestAlloc = (double) (a1 - a0) / (double) totalTokens;
                }
            }
        }
        double mTokPerSec = (totalTokens / (bestNs / 1e9)) / 1e6;
        double nsPerTok = (double) bestNs / (double) totalTokens;
        return new ThroughputRes(mTokPerSec, nsPerTok, bestAlloc);
    }

    private static double benchTokenStreamMultiThread(
            final Analyzer analyzer, final List<String> docs, int threads, long totalTokensPerThread)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<Long>> tasks = new ArrayList<>(threads);
            for (int t = 0; t < threads; t++) {
                tasks.add(() -> runTokenStreamPass(analyzer, docs)[0]);
            }
            for (Future<Long> f : pool.invokeAll(tasks)) {
                f.get();
            }
            long bestNs = Long.MAX_VALUE;
            for (int i = 0; i < 3; i++) {
                long t0 = System.nanoTime();
                for (Future<Long> f : pool.invokeAll(tasks)) {
                    f.get();
                }
                long elapsed = System.nanoTime() - t0;
                if (elapsed < bestNs) {
                    bestNs = elapsed;
                }
            }
            long totalAllThreads = totalTokensPerThread * threads;
            return (totalAllThreads / (bestNs / 1e9)) / 1e6;
        } finally {
            pool.shutdown();
        }
    }

    private static long[] runTokenStreamPass(Analyzer analyzer, List<String> docs)
            throws IOException {
        long tokens = 0;
        long bh = 0;
        for (int i = 0, n = docs.size(); i < n; i++) {
            try (TokenStream ts = analyzer.tokenStream("body", new StringReader(docs.get(i)))) {
                CharTermAttribute term = ts.addAttribute(CharTermAttribute.class);
                ts.reset();
                while (ts.incrementToken()) {
                    tokens++;
                    int len = term.length();
                    if (len > 0) {
                        bh += term.buffer()[0] + len;
                    }
                }
                ts.end();
            }
        }
        return new long[] {tokens, bh};
    }

    private static IndexRes benchIndexWriter(
            Analyzer analyzer, List<String> docs, long totalTokens)
            throws IOException {
        try (Directory dir = new ByteBuffersDirectory()) {
            runIndexPass(analyzer, docs, dir);
        }

        long bestNs = Long.MAX_VALUE;
        double bestAlloc = 0.0;
        long uniqueTerms = 0;
        double indexSizeKb = 0.0;

        for (int i = 0; i < 3; i++) {
            try (Directory dir = new ByteBuffersDirectory()) {
                long a0 = currentThreadAllocatedBytes();
                long t0 = System.nanoTime();
                runIndexPass(analyzer, docs, dir);
                long t1 = System.nanoTime();
                long a1 = currentThreadAllocatedBytes();
                long elapsed = t1 - t0;
                if (elapsed < bestNs) {
                    bestNs = elapsed;
                    if (a0 >= 0 && a1 >= a0 && totalTokens > 0) {
                        bestAlloc = (double) (a1 - a0) / (double) totalTokens;
                    }
                }
                if (i == 0) {
                    uniqueTerms = countUniqueTerms(dir);
                    indexSizeKb = computeDirSizeKb(dir);
                }
            }
        }
        double mTokPerSec = (totalTokens / (bestNs / 1e9)) / 1e6;
        double docsPerSec = docs.size() / (bestNs / 1e9);
        return new IndexRes(mTokPerSec, docsPerSec, bestAlloc, uniqueTerms, indexSizeKb);
    }

    private static void runIndexPass(Analyzer analyzer, List<String> docs, Directory dir)
            throws IOException {
        try (IndexWriter writer = new IndexWriter(dir, new IndexWriterConfig(analyzer))) {
            for (int i = 0, n = docs.size(); i < n; i++) {
                Document doc = new Document();
                doc.add(new TextField("body", docs.get(i), Field.Store.NO));
                writer.addDocument(doc);
            }
            writer.commit();
        }
    }

    private static long countUniqueTerms(Directory dir) throws IOException {
        Set<BytesRef> unique = new HashSet<>();
        try (DirectoryReader reader = DirectoryReader.open(dir)) {
            for (LeafReaderContext leaf : reader.leaves()) {
                Terms terms = leaf.reader().terms("body");
                if (terms != null) {
                    TermsEnum te = terms.iterator();
                    BytesRef term;
                    while ((term = te.next()) != null) {
                        unique.add(BytesRef.deepCopyOf(term));
                    }
                }
            }
        }
        return unique.size();
    }

    private static double computeDirSizeKb(Directory dir) throws IOException {
        long bytes = 0;
        for (String name : dir.listAll()) {
            bytes += dir.fileLength(name);
        }
        return bytes / 1024.0;
    }

    private static QualityRes evalBCubedAndExact(
            Analyzer analyzer, List<String[]> gtPairs, boolean isLemmatizer) throws IOException {
        if (gtPairs.isEmpty()) {
            return new QualityRes(0, 0, 0, isLemmatizer ? 0.0 : -1.0);
        }
        Map<String, Integer> goldCounts = new HashMap<>();
        Map<String, Integer> predCounts = new HashMap<>();
        Map<String, Integer> pairCounts = new HashMap<>();

        List<String> preds = new ArrayList<>(gtPairs.size());
        List<String> golds = new ArrayList<>(gtPairs.size());
        int exactMatches = 0;

        for (String[] pair : gtPairs) {
            String word = pair[0];
            String gold = pair[1].toLowerCase(Locale.ROOT);
            String pred = analyzeSingleToken(analyzer, word);
            preds.add(pred);
            golds.add(gold);

            goldCounts.merge(gold, 1, Integer::sum);
            predCounts.merge(pred, 1, Integer::sum);
            pairCounts.merge(pred + "\t" + gold, 1, Integer::sum);

            if (isLemmatizer && pred.equals(gold)) {
                exactMatches++;
            }
        }

        double sumPrec = 0.0;
        double sumRec = 0.0;
        int n = gtPairs.size();
        for (int i = 0; i < n; i++) {
            String p = preds.get(i);
            String g = golds.get(i);
            int both = pairCounts.get(p + "\t" + g);
            sumPrec += (double) both / predCounts.get(p);
            sumRec += (double) both / goldCounts.get(g);
        }
        double prec = (sumPrec / n) * 100.0;
        double rec = (sumRec / n) * 100.0;
        double f1 = (prec + rec) > 0 ? (2.0 * prec * rec) / (prec + rec) : 0.0;
        double exactPct = isLemmatizer ? ((double) exactMatches / n) * 100.0 : -1.0;
        return new QualityRes(prec, rec, f1, exactPct);
    }

    private static RetrievalRes evalEnglish32Variants(Analyzer analyzer) throws Exception {
        String[][] variants = {
                {"v01", "The child runs to the university."},
                {"v02", "Children are running to universities."},
                {"v03", "A child ran toward a university."},
                {"v04", "The children have run across the university."},
                {"v05", "She goes to the library and studies."},
                {"v06", "They went to the libraries and studied."},
                {"v07", "He has gone to the library, studying."},
                {"v08", "We are going to good universities."},
                {"v09", "The mice ate the fallen leaves."},
                {"v10", "A mouse is eating a leaf."},
                {"v11", "Two mice were eating dry leaves."},
                {"v12", "She writes better studies than before."},
                {"v13", "He wrote the best study of all."},
                {"v14", "They have written many studies."},
                {"v15", "The author is writing a study."},
                {"v16", "Engineers built faster compilers."},
                {"v17", "An engineer builds a fast compiler."},
                {"v18", "The engineers were building the fastest compiler."},
                {"v19", "Women saw the tallest trees."},
                {"v20", "A woman sees a tall tree."},
                {"v21", "The women have seen taller trees."},
                {"v22", "Feet walked along winding paths."},
                {"v23", "One foot walks down the path."},
                {"v24", "Geese flew over the quiet lakes."},
                {"v25", "A goose flies above the lake."},
                {"v26", "Teeth bit into sweet apples."},
                {"v27", "A tooth bites the apple."},
                {"v28", "Men gave helpful advice."},
                {"v29", "A man gives advice."},
                {"v30", "The men were giving advice."},
                {"v31", "Wolves caught the fleeing deer."},
                {"v32", "A wolf catches a deer."}
        };

        String[][] queries = {
                {"v01", "+child +run +university"},
                {"v02", "+child +run +university"},
                {"v03", "+child +run +university"},
                {"v04", "+child +run +university"},
                {"v05", "+go +library +study"},
                {"v06", "+go +library +study"},
                {"v07", "+go +library +study"},
                {"v08", "+go +good +university"},
                {"v09", "+mouse +eat +leaf"},
                {"v10", "+mouse +eat +leaf"},
                {"v11", "+mouse +eat +leaf"},
                {"v12", "+write +good +study"},
                {"v13", "+write +good +study"},
                {"v14", "+write +study"},
                {"v15", "+write +study"},
                {"v16", "+engineer +build +fast +compiler"},
                {"v17", "+engineer +build +fast +compiler"},
                {"v18", "+engineer +build +fast +compiler"},
                {"v19", "+woman +see +tall +tree"},
                {"v20", "+woman +see +tall +tree"},
                {"v21", "+woman +see +tall +tree"},
                {"v22", "+foot +walk +path"},
                {"v23", "+foot +walk +path"},
                {"v24", "+goose +fly +lake"},
                {"v25", "+goose +fly +lake"},
                {"v26", "+tooth +bite +apple"},
                {"v27", "+tooth +bite +apple"},
                {"v28", "+man +give +advice"},
                {"v29", "+man +give +advice"},
                {"v30", "+man +give +advice"},
                {"v31", "+wolf +catch +deer"},
                {"v32", "+wolf +catch +deer"}
        };

        return runBm25Eval(analyzer, variants, queries);
    }

    private static RetrievalRes evalPolish20Queries(Analyzer analyzer) throws Exception {
        String[][] docs = {
                {"p01", "Dziecko biega po dużym ogrodzie."},
                {"p02", "Człowiek czyta ciekawą książkę w bibliotece."},
                {"p03", "Poszedłem rano do szkoły i uczyłem się matematyki."},
                {"p04", "Kobieta widziała piękny dom nad jeziorem."},
                {"p05", "Mężczyzna napisał długi list do przyjaciela."},
                {"p06", "Dobry programista optymalizuje szybki kod."},
                {"p07", "Mała mysz uciekła przed białym kotem."},
                {"p08", "Student zdał trudny egzamin na uniwersytecie."},
                {"p09", "Rok temu budowaliśmy nowy most nad rzeką."},
                {"p10", "Zielone drzewo rośnie w starym parku."},
                {"p11", "Słońce świeci nad wysoką górą."},
                {"p12", "Pies szczekał na przechodzącego listonosza."},
                {"p13", "Nauczyciel tłumaczył trudne zadanie uczniowi."},
                {"p14", "Młody lekarz pomógł choremu pacjentowi."},
                {"p15", "Nowoczesny pociąg jedzie do dużego miasta."},
                {"p16", "Ciepły wiatr wiał znad spokojnego morza."},
                {"p17", "Głodny wilk polował w gęstym lesie."},
                {"p18", "Złoty liść spadł z wysokiej brzozy."},
                {"p19", "Ważny dokument leży na drewnianym stole."},
                {"p20", "Doświadczony inżynier zaprojektował wydajny system."}
        };

        String[][] queries = {
                {"p01", "+dzieci +ogrodach"},
                {"p02", "+ludzie +książek"},
                {"p03", "+iść +uczyć"},
                {"p04", "+kobiety +widzieć +jezioro"},
                {"p05", "+mężczyźni +napisać +przyjaciółmi"},
                {"p06", "+najlepszy +programiści"},
                {"p07", "+myszy +kotami"},
                {"p08", "+studenci +egzaminy +uniwersytetach"},
                {"p09", "+lata +budować +mosty"},
                {"p10", "+drzewa +rosnąć +parkach"},
                {"p11", "+wysokich +górach"},
                {"p12", "+psy +szczekać"},
                {"p13", "+nauczyciele +uczniów"},
                {"p14", "+lekarze +pacjentów"},
                {"p15", "+pociągi +miast"},
                {"p16", "+wiatry +wiać"},
                {"p17", "+wilki +lasach"},
                {"p18", "+liście +spadać +brzóz"},
                {"p19", "+dokumenty +stołach"},
                {"p20", "+inżynierowie +systemów"}
        };

        return runBm25Eval(analyzer, docs, queries);
    }

    private static RetrievalRes runBm25Eval(
            Analyzer analyzer, String[][] docs, String[][] queries) throws Exception {
        int matched = 0;
        double sumRr = 0.0;
        List<String> missed = new ArrayList<>();

        try (Directory dir = new ByteBuffersDirectory()) {
            try (IndexWriter writer = new IndexWriter(dir, new IndexWriterConfig(analyzer))) {
                for (String[] d : docs) {
                    Document doc = new Document();
                    doc.add(new StringField("id", d[0], Field.Store.YES));
                    doc.add(new TextField("body", d[1], Field.Store.NO));
                    writer.addDocument(doc);
                }
                writer.commit();
            }
            try (DirectoryReader reader = DirectoryReader.open(dir)) {
                IndexSearcher searcher = new IndexSearcher(reader);
                QueryParser parser = new QueryParser("body", analyzer);
                for (int i = 0; i < queries.length; i++) {
                    String targetId = queries[i][0];
                    Query q = parser.parse(queries[i][1]);
                    TopDocs td = searcher.search(q, 10);
                    int rank = -1;
                    for (int r = 0; r < td.scoreDocs.length; r++) {
                        ScoreDoc sd = td.scoreDocs[r];
                        String hitId = searcher.storedFields().document(sd.doc).get("id");
                        if (targetId.equals(hitId)) {
                            rank = r + 1;
                            break;
                        }
                    }
                    if (rank > 0) {
                        matched++;
                        sumRr += 1.0 / rank;
                    } else if (missed.size() < 3) {
                        missed.add(targetId + " (" + docs[i][1] + ")");
                    }
                }
            }
        }
        int total = queries.length;
        return new RetrievalRes(matched, total, ((double) matched / total) * 100.0, (sumRr / total) * 100.0, missed);
    }

    private static String analyzeSingleToken(Analyzer analyzer, String word) throws IOException {
        try (TokenStream ts = analyzer.tokenStream("body", new StringReader(word))) {
            CharTermAttribute term = ts.addAttribute(CharTermAttribute.class);
            ts.reset();
            String out = word;
            if (ts.incrementToken()) {
                out = term.toString();
            }
            ts.end();
            return out;
        }
    }

    private static String renderMarkdown(
            List<LangReport> reports, String sourceDir, int threads) {
        StringBuilder sb = new StringBuilder();
        sb.append("# LemmaJet Lucene 9.12.3 Benchmark Report\n\n");
        sb.append(String.format(Locale.ROOT,
                "- **JVM:** %s %s (`os.arch=%s`, `cpus=%d`, `mt_threads=%d`)%n",
                System.getProperty("java.vendor"),
                System.getProperty("java.version"),
                System.getProperty("os.arch"),
                Runtime.getRuntime().availableProcessors(),
                threads));
        sb.append(String.format(Locale.ROOT,
                "- **Models:** `%s` (`LowerCaseFilter` -> `LemmaJetFilter(..., assumeLowercased=true)`)%n%n",
                sourceDir));

        for (LangReport r : reports) {
            sb.append("---\n\n");
            sb.append(String.format(Locale.ROOT,
                    "## %s (`%s` — %d real docs, %.2f MB raw text, %,d tokens)%n%n",
                    r.langName, r.langCode, r.docCount, r.rawMb, r.totalTokens));

            double baselineIdxTok = r.metrics.stream()
                    .filter(m -> m.isPrimaryBaseline)
                    .mapToDouble(m -> m.idx.mTokPerSec)
                    .findFirst().orElse(r.metrics.get(0).idx.mTokPerSec);
            String baseLabel = "en".equals(r.langCode) ? "vs Snowball" : "vs Morfologik";

            sb.append("### Perspective 1 — Throughput, Multi-Thread Scaling & Indexing Speed\n\n");
            sb.append(String.format(Locale.ROOT,
                    "| Pipeline | TokenStream 1T (M tok/s) | TokenStream %dT (M tok/s) | IndexWriter (M tok/s) | IndexWriter (docs/s) | %s |\n",
                    threads, baseLabel));
            sb.append("|---|---:|---:|---:|---:|---:|\n");
            for (PipelineMetrics m : r.metrics) {
                sb.append(String.format(Locale.ROOT,
                        "| %s | %.2f | %.2f | %.2f | %.0f | %.2fx |\n",
                        m.name, m.ts.mTokPerSec, m.mtTokPerSec, m.idx.mTokPerSec, m.idx.docsPerSec,
                        m.idx.mTokPerSec / baselineIdxTok));
            }
            sb.append("\n");

            sb.append(String.format(Locale.ROOT,
                    "### Perspective 2 — Morphological Quality (Held-out `n=%d` pairs, 0–100%%)\n\n",
                    r.gtSize));
            sb.append("| Pipeline | B-Cubed Prec (%) | B-Cubed Rec (%) | B-Cubed F1 (%) | Exact Lemma (%) |\n");
            sb.append("|---|---:|---:|---:|---:|\n");
            for (PipelineMetrics m : r.metrics) {
                String exactStr = m.qual.exactLemmaPct >= 0
                        ? String.format(Locale.ROOT, "%.2f%%", m.qual.exactLemmaPct)
                        : "—";
                sb.append(String.format(Locale.ROOT,
                        "| %s | %.2f%% | %.2f%% | %.2f%% | %s |\n",
                        m.name, m.qual.precisionPct, m.qual.recallPct, m.qual.f1Pct, exactStr));
            }
            sb.append("\n");

            String retTitle = "en".equals(r.langCode)
                    ? "Perspective 3 — Search Retrieval (32-Variant English Sentence BM25)"
                    : "Perspective 3 — Search Retrieval (20-Query Polish Inflection BM25)";
            sb.append("### ").append(retTitle).append("\n\n");
            sb.append("| Pipeline | Matched | Recall (%) | MRR (%) | Sample Missed |\n");
            sb.append("|---|---:|---:|---:|---|\n");
            for (PipelineMetrics m : r.metrics) {
                String missedStr = m.ret.missedExamples.isEmpty()
                        ? "None"
                        : String.join("; ", m.ret.missedExamples);
                sb.append(String.format(Locale.ROOT,
                        "| %s | %d / %d | %.1f%% | %.1f%% | %s |\n",
                        m.name, m.ret.matched, m.ret.total, m.ret.recallPct, m.ret.mrrPct, missedStr));
            }
            sb.append("\n");

            long baseUnique = r.metrics.get(0).idx.uniqueTerms;
            sb.append("### Perspective 4 — Index Footprint & Vocabulary Compression (Real Corpus)\n\n");
            sb.append("| Pipeline | Unique Terms | Vocab Reduction (%) | Index Size (KB) |\n");
            sb.append("|---|---:|---:|---:|\n");
            for (PipelineMetrics m : r.metrics) {
                double redPct = baseUnique > 0
                        ? ((double) (baseUnique - m.idx.uniqueTerms) / baseUnique) * 100.0
                        : 0.0;
                sb.append(String.format(Locale.ROOT,
                        "| %s | %d | %.1f%% | %.1f |\n",
                        m.name, m.idx.uniqueTerms, redPct, m.idx.indexSizeKb));
            }
            sb.append("\n");

            sb.append("### Perspective 5 — Cold-Start & Resource Usage\n\n");
            sb.append("| Pipeline | Filter Alloc (B/tok) | Index Alloc (B/tok) | Cold-Start Init (ms) | Artifact Size (KB) |\n");
            sb.append("|---|---:|---:|---:|---:|\n");
            for (PipelineMetrics m : r.metrics) {
                String artStr = m.artifactKb > 0
                        ? String.format(Locale.ROOT, "%.1f", m.artifactKb)
                        : "built-in";
                sb.append(String.format(Locale.ROOT,
                        "| %s | %.1f | %.1f | %.2f | %s |\n",
                        m.name, m.ts.allocBytesPerTok, m.idx.allocBytesPerTok, m.initMs, artStr));
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private static String renderJson(
            List<LangReport> reports, String sourceDir, int threads) throws IOException {
        List<JsonLanguage> langs = new ArrayList<>(reports.size());
        for (LangReport r : reports) {
            List<JsonPipeline> pipes = new ArrayList<>(r.metrics.size());
            for (PipelineMetrics m : r.metrics) {
                Double exact = m.qual.exactLemmaPct >= 0 ? round2(m.qual.exactLemmaPct) : null;
                pipes.add(new JsonPipeline(
                        m.name, m.isLemmatizer, round4(m.ts.mTokPerSec), round4(m.mtTokPerSec),
                        round2(m.ts.nsPerTok), round2(m.ts.allocBytesPerTok),
                        round4(m.idx.mTokPerSec), round2(m.idx.docsPerSec),
                        round2(m.idx.allocBytesPerTok), m.idx.uniqueTerms, round2(m.idx.indexSizeKb),
                        round2(m.qual.precisionPct), round2(m.qual.recallPct), round2(m.qual.f1Pct),
                        exact, m.ret.matched, m.ret.total, round2(m.ret.recallPct),
                        round2(m.ret.mrrPct), round2(m.initMs), round2(m.artifactKb)));
            }
            langs.add(new JsonLanguage(
                    r.langCode, r.langName, r.docCount, round2(r.rawMb), r.totalTokens, r.gtSize, pipes));
        }
        JsonReport payload = new JsonReport(
                Instant.now().toString(),
                System.getProperty("java.vendor"),
                System.getProperty("java.version"),
                System.getProperty("os.arch"),
                Runtime.getRuntime().availableProcessors(),
                threads,
                sourceDir,
                langs);
        return new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .enable(SerializationFeature.INDENT_OUTPUT)
                .writeValueAsString(payload) + "\n";
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private record JsonReport(
            String timestamp,
            String jvmVendor,
            String jvmVersion,
            String osArch,
            int cpus,
            int mtThreads,
            String sourceDir,
            List<JsonLanguage> languages) {}

    private record JsonLanguage(
            String code,
            String name,
            int docCount,
            double rawMb,
            long totalTokens,
            int gtPairs,
            List<JsonPipeline> pipelines) {}

    private record JsonPipeline(
            String name,
            boolean isLemmatizer,
            double tokenStream1tMTokS,
            double tokenStreamMtMTokS,
            double tokenStreamNsPerTok,
            double filterAllocBPerTok,
            double indexWriterMTokS,
            double indexWriterDocsS,
            double indexAllocBPerTok,
            long uniqueTerms,
            double indexSizeKb,
            double bcubedPrecisionPct,
            double bcubedRecallPct,
            double bcubedF1Pct,
            Double exactLemmaPct,
            int retrievalMatched,
            int retrievalTotal,
            double retrievalRecallPct,
            double retrievalMrrPct,
            double coldStartInitMs,
            double artifactKb) {}

    @SuppressWarnings("restriction")
    private static long currentThreadAllocatedBytes() {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        if (bean instanceof com.sun.management.ThreadMXBean) {
            return ((com.sun.management.ThreadMXBean) bean).getCurrentThreadAllocatedBytes();
        }
        return -1L;
    }

    private static final class PipelineSpec {
        final String name;
        final boolean isLemmatizer;
        final boolean isPrimaryBaseline;
        final Supplier<Analyzer> factory;
        final double artifactKb;

        PipelineSpec(String name, boolean isLemmatizer, boolean isPrimaryBaseline,
                Supplier<Analyzer> factory, double artifactKb) {
            this.name = name;
            this.isLemmatizer = isLemmatizer;
            this.isPrimaryBaseline = isPrimaryBaseline;
            this.factory = factory;
            this.artifactKb = artifactKb;
        }
    }

    private static final class ThroughputRes {
        final double mTokPerSec;
        final double nsPerTok;
        final double allocBytesPerTok;

        ThroughputRes(double mTokPerSec, double nsPerTok, double allocBytesPerTok) {
            this.mTokPerSec = mTokPerSec;
            this.nsPerTok = nsPerTok;
            this.allocBytesPerTok = allocBytesPerTok;
        }
    }

    private static final class IndexRes {
        final double mTokPerSec;
        final double docsPerSec;
        final double allocBytesPerTok;
        final long uniqueTerms;
        final double indexSizeKb;

        IndexRes(double mTokPerSec, double docsPerSec, double allocBytesPerTok,
                long uniqueTerms, double indexSizeKb) {
            this.mTokPerSec = mTokPerSec;
            this.docsPerSec = docsPerSec;
            this.allocBytesPerTok = allocBytesPerTok;
            this.uniqueTerms = uniqueTerms;
            this.indexSizeKb = indexSizeKb;
        }
    }

    private static final class QualityRes {
        final double precisionPct;
        final double recallPct;
        final double f1Pct;
        final double exactLemmaPct;

        QualityRes(double precisionPct, double recallPct, double f1Pct, double exactLemmaPct) {
            this.precisionPct = precisionPct;
            this.recallPct = recallPct;
            this.f1Pct = f1Pct;
            this.exactLemmaPct = exactLemmaPct;
        }
    }

    private static final class RetrievalRes {
        final int matched;
        final int total;
        final double recallPct;
        final double mrrPct;
        final List<String> missedExamples;

        RetrievalRes(int matched, int total, double recallPct, double mrrPct,
                List<String> missedExamples) {
            this.matched = matched;
            this.total = total;
            this.recallPct = recallPct;
            this.mrrPct = mrrPct;
            this.missedExamples = missedExamples;
        }
    }

    private static final class PipelineMetrics {
        final String name;
        final boolean isLemmatizer;
        final boolean isPrimaryBaseline;
        final ThroughputRes ts;
        final double mtTokPerSec;
        final IndexRes idx;
        final QualityRes qual;
        final RetrievalRes ret;
        final double initMs;
        final double artifactKb;

        PipelineMetrics(String name, boolean isLemmatizer, boolean isPrimaryBaseline,
                ThroughputRes ts, double mtTokPerSec, IndexRes idx, QualityRes qual,
                RetrievalRes ret, double initMs, double artifactKb) {
            this.name = name;
            this.isLemmatizer = isLemmatizer;
            this.isPrimaryBaseline = isPrimaryBaseline;
            this.ts = ts;
            this.mtTokPerSec = mtTokPerSec;
            this.idx = idx;
            this.qual = qual;
            this.ret = ret;
            this.initMs = initMs;
            this.artifactKb = artifactKb;
        }
    }

    private static final class LangReport {
        final String langCode;
        final String langName;
        final int docCount;
        final double rawMb;
        final long totalTokens;
        final int gtSize;
        final List<PipelineMetrics> metrics;

        LangReport(String langCode, String langName, int docCount, double rawMb,
                long totalTokens, int gtSize, List<PipelineMetrics> metrics) {
            this.langCode = langCode;
            this.langName = langName;
            this.docCount = docCount;
            this.rawMb = rawMb;
            this.totalTokens = totalTokens;
            this.gtSize = gtSize;
            this.metrics = metrics;
        }
    }
}
