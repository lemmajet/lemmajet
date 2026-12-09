/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lucene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.core.KeywordTokenizer;
import org.apache.lucene.analysis.core.WhitespaceTokenizer;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.analysis.miscellaneous.SetKeywordMarkerFilter;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lemmajet.Language;
import org.lemmajet.ModelInfo;
import org.lemmajet.Stemmer;
import org.lemmajet.models.LemmaJetModels;

/**
 * JUnit 5 integration and unit tests for {@link LemmaJetFilter}, {@link LemmaJetFilterFactory}
 * SPI discovery, {@link org.apache.lucene.analysis.tokenattributes.KeywordAttribute}, buffer
 * expansion, and edge-case token streams.
 */
final class LemmaJetFilterTest {

    private final Locale originalDefaultLocale = Locale.getDefault();

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(originalDefaultLocale);
    }

    private static List<String> analyze(Analyzer analyzer, String text) throws IOException {
        List<String> out = new ArrayList<String>();
        try (TokenStream ts = analyzer.tokenStream("field", new StringReader(text))) {
            CharTermAttribute termAtt = ts.addAttribute(CharTermAttribute.class);
            ts.reset();
            while (ts.incrementToken()) {
                out.add(termAtt.toString());
            }
            ts.end();
        }
        return out;
    }

    private static List<String> drain(TokenStream ts) throws IOException {
        List<String> out = new ArrayList<String>();
        CharTermAttribute termAtt = ts.addAttribute(CharTermAttribute.class);
        ts.reset();
        while (ts.incrementToken()) {
            out.add(termAtt.toString());
        }
        ts.end();
        ts.close();
        return out;
    }

    @Test
    void spiDiscoveryAndDefaultCtorContract() {
        assertTrue(TokenFilterFactory.availableTokenFilters().contains(LemmaJetFilterFactory.NAME));
        assertThrows(UnsupportedOperationException.class, LemmaJetFilterFactory::new);

        Map<String, String> args = new HashMap<String, String>();
        args.put("language", "pl");
        args.put("mode", "lemma");
        args.put("profile", "md-balanced");
        TokenFilterFactory factory = TokenFilterFactory.forName("lemmajet", args);
        assertEquals(LemmaJetFilterFactory.class, factory.getClass());
        assertTrue(args.isEmpty());
    }

    @Test
    void customAnalyzerEndToEndPolishLemmaAndEnglishStem() throws IOException {
        try (Analyzer plLemma =
                CustomAnalyzer.builder()
                        .withTokenizer("standard")
                        .addTokenFilter("lowercase")
                        .addTokenFilter(
                                "lemmajet",
                                "language",
                                "pl",
                                "mode",
                                "lemma",
                                "assumeLowercased",
                                "true")
                        .build()) {
            assertEquals(
                    Arrays.asList("dom", "cz\u0142owiek", "dobry", "pies"),
                    analyze(plLemma, "DOMAMI Ludzie Dobrego psami"));
        }

        try (Analyzer enStem =
                CustomAnalyzer.builder()
                        .withTokenizer("standard")
                        .addTokenFilter("lemmajet", "language", "en", "mode", "stem")
                        .build()) {
            assertEquals(
                    Arrays.asList("run", "go", "child", "unknownword"),
                    analyze(enStem, "RUNNING Went children unknownword"));
        }
    }

    @Test
    void keywordAttributeProtectsMarkedTokens() throws IOException {
        CharArraySet protectedTerms = new CharArraySet(Arrays.asList("ludzie", "domami"), true);
        WhitespaceTokenizer tokenizer = new WhitespaceTokenizer();
        tokenizer.setReader(new StringReader("ludzie domami psami chleba"));
        TokenStream filtered =
                new LemmaJetFilter(
                        new SetKeywordMarkerFilter(tokenizer, protectedTerms),
                        LemmaJetModels.lemmatizer("pl"));
        assertEquals(Arrays.asList("ludzie", "domami", "pies", "chleb"), drain(filtered));
    }

    @Test
    void expandingTokensAndCapacitySentinelRetryPath() throws IOException {
        // Polish lemma "ludzie" (6) -> "czlowiek" (8), Czech lemma "lide" (4) -> "clovek" (6)
        WhitespaceTokenizer czTokenizer = new WhitespaceTokenizer();
        czTokenizer.setReader(new StringReader("lid\u00e9 m\u011bsty stromech"));
        try (TokenStream ts = new LemmaJetFilter(czTokenizer, LemmaJetModels.lemmatizer("cs"))) {
            assertEquals(Arrays.asList("\u010dlov\u011bk", "m\u011bsto", "strom"), drain(ts));
        }

        // Force ~requiredLen retry branch with a Stemmer that under-reports maxExpansion()
        Stemmer forcedRetryStemmer =
                new Stemmer() {
                    @Override
                    public String stem(String word) {
                        return word + "-expanded";
                    }

                    @Override
                    public int stem(
                            char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
                        String suffix = "-expanded";
                        int req = srcLen + suffix.length();
                        if (dst == null || dst.length - dstOffset < req) {
                            return ~req;
                        }
                        System.arraycopy(src, srcOffset, dst, dstOffset, srcLen);
                        suffix.getChars(0, suffix.length(), dst, dstOffset + srcLen);
                        return req;
                    }

                    @Override
                    public int maxExpansion() {
                        return 0;
                    }

                    @Override
                    public ModelInfo modelInfo() {
                        return LemmaJetModels.lemmatizer("pl").modelInfo();
                    }
                };
        char[] sixtyFour = new char[64];
        Arrays.fill(sixtyFour, 'a');
        String token64 = new String(sixtyFour);
        Tokenizer kw = new KeywordTokenizer();
        kw.setReader(new StringReader(token64));
        try (TokenStream ts = new LemmaJetFilter(kw, forcedRetryStemmer)) {
            assertEquals(Collections.singletonList(token64 + "-expanded"), drain(ts));
        }
    }

    @Test
    void unchangedTokenLeavesCharTermBufferUntouched() throws IOException {
        final char[][] capturedBufBefore = new char[1][];
        TokenStream singleTokenInput =
                new TokenStream() {
                    private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
                    private boolean emitted = false;

                    @Override
                    public boolean incrementToken() {
                        if (emitted) {
                            return false;
                        }
                        emitted = true;
                        clearAttributes();
                        termAtt.append("dom");
                        capturedBufBefore[0] = termAtt.buffer();
                        return true;
                    }

                    @Override
                    public void reset() throws IOException {
                        super.reset();
                        emitted = false;
                    }
                };
        try (LemmaJetFilter filter =
                new LemmaJetFilter(singleTokenInput, LemmaJetModels.stemmer("pl"))) {
            CharTermAttribute termAtt = filter.addAttribute(CharTermAttribute.class);
            filter.reset();
            assertTrue(filter.incrementToken());
            assertSame(capturedBufBefore[0], termAtt.buffer());
            assertEquals("dom", termAtt.toString());
            assertFalse(filter.incrementToken());
            filter.end();
        }
    }

    @Test
    void shrinkingAndPrefixStrippingTokensMutateCharTermBufferInPlaceWithoutReallocation()
            throws IOException {
        final List<String> inputs = Arrays.asList("domami", "najdobry");
        final List<String> expected = Arrays.asList("dom", "dobry");
        final char[][] capturedBufs = new char[inputs.size()][];

        TokenStream inputStream =
                new TokenStream() {
                    private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
                    private int idx = 0;

                    @Override
                    public boolean incrementToken() {
                        if (idx >= inputs.size()) {
                            return false;
                        }
                        clearAttributes();
                        termAtt.append(inputs.get(idx));
                        capturedBufs[idx] = termAtt.buffer();
                        idx++;
                        return true;
                    }

                    @Override
                    public void reset() throws IOException {
                        super.reset();
                        idx = 0;
                    }
                };

        try (LemmaJetFilter filter =
                new LemmaJetFilter(inputStream, LemmaJetModels.lemmatizer("pl"))) {
            CharTermAttribute termAtt = filter.addAttribute(CharTermAttribute.class);
            filter.reset();
            for (int i = 0; i < inputs.size(); i++) {
                assertTrue(filter.incrementToken());
                assertSame(
                        capturedBufs[i],
                        termAtt.buffer(),
                        "Expected zero-reallocation in-place buffer reuse for " + inputs.get(i));
                assertEquals(expected.get(i), termAtt.toString());
            }
            assertFalse(filter.incrementToken());
            filter.end();
        }
    }

    @Test
    void factoryValidationAndNullGuards() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new LemmaJetFilterFactory(new HashMap<String, String>()));

        Map<String, String> unknownArg = new HashMap<String, String>();
        unknownArg.put("language", "pl");
        unknownArg.put("unexpected", "1");
        assertThrows(IllegalArgumentException.class, () -> new LemmaJetFilterFactory(unknownArg));

        Map<String, String> badLang = new HashMap<String, String>();
        badLang.put("language", "xx");
        assertThrows(IllegalArgumentException.class, () -> new LemmaJetFilterFactory(badLang));

        Map<String, String> badMode = new HashMap<String, String>();
        badMode.put("language", "pl");
        badMode.put("mode", "invalid");
        assertThrows(IllegalArgumentException.class, () -> new LemmaJetFilterFactory(badMode));

        Map<String, String> badProfile = new HashMap<String, String>();
        badProfile.put("language", "pl");
        badProfile.put("profile", "xxl_balanced");
        assertThrows(IllegalArgumentException.class, () -> new LemmaJetFilterFactory(badProfile));

        assertThrows(
                NullPointerException.class, () -> new LemmaJetFilter(new WhitespaceTokenizer(), null));
    }

    @Test
    void surrogatesAndVeryLongTokensRunSafely() throws IOException {
        StringBuilder huge = new StringBuilder(10500);
        for (int i = 0; i < 10500; i++) {
            huge.append('a');
        }
        String hugeStr = huge.toString();

        WhitespaceTokenizer tokenizer = new WhitespaceTokenizer();
        tokenizer.setReader(new StringReader("\uD83D\uDE00domami domami\uD83D\uDE00"));
        try (TokenStream ts = new LemmaJetFilter(tokenizer, LemmaJetModels.lemmatizer("pl"))) {
            List<String> results = drain(ts);
            assertEquals(Arrays.asList("\uD83D\uDE00dom", "domami\uD83D\uDE00"), results);
        }

        // 10,500-char single token via KeywordTokenizer (WhitespaceTokenizer caps default tokens at 255)
        KeywordTokenizer hugeTokenizer = new KeywordTokenizer();
        hugeTokenizer.setReader(new StringReader(hugeStr));
        try (TokenStream ts = new LemmaJetFilter(hugeTokenizer, LemmaJetModels.lemmatizer("pl"))) {
            assertEquals(Collections.singletonList(hugeStr), drain(ts));
        }

        // Unpaired high surrogate token via KeywordTokenizer
        KeywordTokenizer unpaired = new KeywordTokenizer();
        unpaired.setReader(new StringReader("\uD83Ddomami"));
        try (TokenStream ts = new LemmaJetFilter(unpaired, LemmaJetModels.stemmer("pl"))) {
            assertEquals(Collections.singletonList("\uD83Ddom"), drain(ts));
        }
    }

    @Test
    void factoryCaseInsensitiveParamsAndTypedModelConstruction() throws IOException {
        Locale.setDefault(new Locale("tr", "TR"));

        Map<String, String> underscoreArgs = new HashMap<String, String>();
        underscoreArgs.put("language", "Polish");
        underscoreArgs.put("mode", "  STEM ");
        underscoreArgs.put("profile", "MD_BALANCED");
        TokenFilterFactory underscoreFactory = new LemmaJetFilterFactory(underscoreArgs);

        WhitespaceTokenizer plTok = new WhitespaceTokenizer();
        plTok.setReader(new StringReader("DOMAMI ludzie"));
        try (TokenStream ts = underscoreFactory.create(plTok)) {
            assertEquals(Arrays.asList("dom", "ludzi"), drain(ts));
        }

        Map<String, String> hyphenArgs = new HashMap<String, String>();
        hyphenArgs.put("language", "Polish");
        hyphenArgs.put("mode", "LEMMA");
        hyphenArgs.put("profile", "MD-Balanced");
        TokenFilterFactory hyphenFactory = new LemmaJetFilterFactory(hyphenArgs);

        WhitespaceTokenizer plLemmaTok = new WhitespaceTokenizer();
        plLemmaTok.setReader(new StringReader("ludzie psami"));
        try (TokenStream ts = hyphenFactory.create(plLemmaTok)) {
            assertEquals(Arrays.asList("cz\u0142owiek", "pies"), drain(ts));
        }

        WhitespaceTokenizer typedPlTok = new WhitespaceTokenizer();
        typedPlTok.setReader(new StringReader("ludzie psami"));
        try (TokenStream ts =
                new LemmaJetFilter(typedPlTok, LemmaJetModels.lemmatizer(Language.PL))) {
            assertEquals(Arrays.asList("cz\u0142owiek", "pies"), drain(ts));
        }

        WhitespaceTokenizer typedEnTok = new WhitespaceTokenizer();
        typedEnTok.setReader(new StringReader("running children"));
        try (TokenStream ts =
                new LemmaJetFilter(typedEnTok, LemmaJetModels.stemmer(Language.EN))) {
            assertEquals(Arrays.asList("run", "child"), drain(ts));
        }
    }
}
