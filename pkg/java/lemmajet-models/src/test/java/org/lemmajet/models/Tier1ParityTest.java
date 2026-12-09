/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.models;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lemmajet.Language;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.ModelInfo;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.lang.cs.CzechMdBalancedLemmatizer;
import org.lemmajet.lang.cs.CzechMdBalancedStemmer;
import org.lemmajet.lang.cs.CzechModels;
import org.lemmajet.lang.de.GermanMdBalancedLemmatizer;
import org.lemmajet.lang.de.GermanMdBalancedStemmer;
import org.lemmajet.lang.de.GermanModels;
import org.lemmajet.lang.en.EnglishMdBalancedLemmatizer;
import org.lemmajet.lang.en.EnglishMdBalancedStemmer;
import org.lemmajet.lang.en.EnglishModels;
import org.lemmajet.lang.es.SpanishMdBalancedLemmatizer;
import org.lemmajet.lang.es.SpanishMdBalancedStemmer;
import org.lemmajet.lang.es.SpanishModels;
import org.lemmajet.lang.fr.FrenchMdBalancedLemmatizer;
import org.lemmajet.lang.fr.FrenchMdBalancedStemmer;
import org.lemmajet.lang.fr.FrenchModels;
import org.lemmajet.lang.pl.PolishMdBalancedLemmatizer;
import org.lemmajet.lang.pl.PolishMdBalancedStemmer;
import org.lemmajet.lang.pl.PolishModels;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * Cross-language parity, identity, locale, surrogate-safety, and 10k-token JUnit 5 tests for all
 * 12 pre-generated Tier-1 Pure Java models.
 */
final class Tier1ParityTest {

    private final Locale originalDefaultLocale = Locale.getDefault();

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(originalDefaultLocale);
    }

    @Test
    void goldenVectorsBitForBitParityAcrossAllTier1Models() {
        assertTrue(Tier1GoldenVectors.ALL.length > 0);
        for (Tier1GoldenVectors.Vector v : Tier1GoldenVectors.ALL) {
            Stemmer model = LemmaJetModels.find(v.lang, v.mode, "md_balanced");
            String actual = model.stem(v.input);
            assertEquals(
                    v.expected,
                    actual,
                    "String stem mismatch for " + v.lang + "/" + v.mode + " input=" + v.input);
            assertEquals(v.expected, model.stemWord(v.input));

            // Char-array hot path parity
            char[] src = v.input.toCharArray();
            char[] dst = new char[src.length + model.maxExpansion() + 8];
            int len = model.stem(src, 0, src.length, dst, 0);
            if (v.input.equals(v.expected)) {
                assertEquals(
                        Stemmer.UNCHANGED,
                        len,
                        "Expected UNCHANGED (-1) for identity token " + v.lang + "/" + v.mode + " " + v.input);
            } else {
                assertTrue(len >= 0, "Expected non-negative length for " + v.input + ", got " + len);
                assertEquals(v.expected, new String(dst, 0, len));
            }

            // stemLower parity on pre-lowercased buffer
            String lower = v.input.toLowerCase(Locale.ROOT);
            char[] lowerBuf = lower.toCharArray();
            int lowerLen = model.stemLower(lowerBuf, 0, lowerBuf.length, dst, 0);
            if (lower.equals(v.expected)) {
                assertEquals(Stemmer.UNCHANGED, lowerLen);
            } else {
                assertTrue(lowerLen >= 0);
                assertEquals(v.expected, new String(dst, 0, lowerLen));
            }

            if ("lemma".equals(v.mode)) {
                Lemmatizer lem = (Lemmatizer) model;
                assertEquals(v.expected, lem.lemmatize(v.input));
                assertEquals(v.expected, lem.lemmatizeWord(v.input));
            }

            // In-place hot path parity at non-zero offset with leading/trailing canary guards
            final int off = 2;
            char[] inPlaceBuf = new char[off + src.length + model.maxExpansion() + 8 + 2];
            Arrays.fill(inPlaceBuf, '#');
            System.arraycopy(src, 0, inPlaceBuf, off, src.length);
            int inPlaceLen = model.stemInPlace(inPlaceBuf, off, src.length);
            if (v.input.equals(v.expected)) {
                assertEquals(Stemmer.UNCHANGED, inPlaceLen);
                for (int i = 0; i < off; i++) {
                    assertEquals('#', inPlaceBuf[i]);
                }
                assertEquals(v.input, new String(inPlaceBuf, off, src.length));
                assertEquals('#', inPlaceBuf[off + src.length]);
            } else {
                assertEquals(v.expected.length(), inPlaceLen);
                assertEquals(v.expected, new String(inPlaceBuf, off, inPlaceLen));
                assertEquals('#', inPlaceBuf[0]);
                assertEquals('#', inPlaceBuf[1]);
                assertEquals('#', inPlaceBuf[off + Math.max(src.length, inPlaceLen)]);
            }

            char[] inPlaceLowerBuf = new char[off + lowerBuf.length + model.maxExpansion() + 8 + 2];
            Arrays.fill(inPlaceLowerBuf, '#');
            System.arraycopy(lowerBuf, 0, inPlaceLowerBuf, off, lowerBuf.length);
            int inPlaceLowerLen = model.stemLowerInPlace(inPlaceLowerBuf, off, lowerBuf.length);
            if (lower.equals(v.expected)) {
                assertEquals(Stemmer.UNCHANGED, inPlaceLowerLen);
            } else {
                assertEquals(v.expected.length(), inPlaceLowerLen);
                assertEquals(v.expected, new String(inPlaceLowerBuf, off, inPlaceLowerLen));
            }
            assertEquals('#', inPlaceLowerBuf[0]);
            assertEquals('#', inPlaceLowerBuf[1]);

            if ("lemma".equals(v.mode)) {
                Lemmatizer lem = (Lemmatizer) model;
                char[] lemBuf = new char[off + src.length + model.maxExpansion() + 8 + 2];
                Arrays.fill(lemBuf, '#');
                System.arraycopy(src, 0, lemBuf, off, src.length);
                int lemLen = lem.lemmatizeInPlace(lemBuf, off, src.length);
                if (v.input.equals(v.expected)) {
                    assertEquals(Stemmer.UNCHANGED, lemLen);
                } else {
                    assertEquals(v.expected, new String(lemBuf, off, lemLen));
                }

                char[] lemLowerBuf = new char[off + lowerBuf.length + model.maxExpansion() + 8 + 2];
                Arrays.fill(lemLowerBuf, '#');
                System.arraycopy(lowerBuf, 0, lemLowerBuf, off, lowerBuf.length);
                int lemLowerLen = lem.lemmatizeLowerInPlace(lemLowerBuf, off, lowerBuf.length);
                if (lower.equals(v.expected)) {
                    assertEquals(Stemmer.UNCHANGED, lemLowerLen);
                } else {
                    assertEquals(v.expected, new String(lemLowerBuf, off, lemLowerLen));
                }
            }
        }
    }

    @Test
    void facadeLookupAliasesProfileNormalizationAndSingletonHolders() {
        assertEquals(Arrays.asList("pl", "en", "de", "es", "fr", "cs"), LemmaJetModels.supportedLanguages());
        assertTrue(LemmaJetModels.isSupportedLanguage("PL"));
        assertTrue(LemmaJetModels.isSupportedLanguage("polish"));
        assertFalse(LemmaJetModels.isSupportedLanguage("xx"));
        assertFalse(LemmaJetModels.isSupportedLanguage((String) null));

        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.stemmer("pl"));
        assertSame(PolishMdBalancedStemmer.mdBalanced(), LemmaJetModels.stemmer("pl"));
        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.stemmer("Polish"));
        assertSame(PolishModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer("pl"));
        assertSame(PolishMdBalancedLemmatizer.mdBalanced(), LemmaJetModels.lemmatizer("pl"));
        assertSame(EnglishModels.mdBalancedStemmer(), LemmaJetModels.stemmer("english"));
        assertSame(EnglishMdBalancedStemmer.mdBalanced(), LemmaJetModels.stemmer("english"));
        assertSame(EnglishModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer("en"));
        assertSame(EnglishMdBalancedLemmatizer.mdBalanced(), LemmaJetModels.lemmatizer("en"));
        assertSame(GermanModels.mdBalancedStemmer(), LemmaJetModels.stemmer("german"));
        assertSame(GermanMdBalancedStemmer.mdBalanced(), LemmaJetModels.stemmer("german"));
        assertSame(GermanModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer("de"));
        assertSame(GermanMdBalancedLemmatizer.mdBalanced(), LemmaJetModels.lemmatizer("de"));
        assertSame(SpanishModels.mdBalancedStemmer(), LemmaJetModels.stemmer("spanish"));
        assertSame(SpanishMdBalancedStemmer.mdBalanced(), LemmaJetModels.stemmer("spanish"));
        assertSame(SpanishModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer("es"));
        assertSame(SpanishMdBalancedLemmatizer.mdBalanced(), LemmaJetModels.lemmatizer("es"));
        assertSame(FrenchModels.mdBalancedStemmer(), LemmaJetModels.stemmer("french"));
        assertSame(FrenchMdBalancedStemmer.mdBalanced(), LemmaJetModels.stemmer("french"));
        assertSame(FrenchModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer("fr"));
        assertSame(FrenchMdBalancedLemmatizer.mdBalanced(), LemmaJetModels.lemmatizer("fr"));
        assertSame(CzechModels.mdBalancedStemmer(), LemmaJetModels.stemmer("czech"));
        assertSame(CzechMdBalancedStemmer.mdBalanced(), LemmaJetModels.stemmer("czech"));
        assertSame(CzechModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer("cs"));
        assertSame(CzechMdBalancedLemmatizer.mdBalanced(), LemmaJetModels.lemmatizer("cs"));

        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.find("pl", "stem", "md-balanced"));
        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.find("pl", "stem", "md_balanced"));
        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.find("pl", "stem", null));
        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.find("pl", "stem", " "));

        assertThrows(IllegalArgumentException.class, () -> LemmaJetModels.stemmer("zz"));
        assertThrows(IllegalArgumentException.class, () -> LemmaJetModels.stemmer((String) null));
        assertThrows(IllegalArgumentException.class, () -> LemmaJetModels.find("pl", "unknown", "md_balanced"));
        assertThrows(IllegalArgumentException.class, () -> LemmaJetModels.find("pl", null, "md_balanced"));
        assertThrows(IllegalArgumentException.class, () -> LemmaJetModels.find("pl", "stem", "xxl_balanced"));
    }

    @Test
    void typedEnumOverloadsAndValidationContract() {
        Set<Language> supportedEnums = LemmaJetModels.supportedLanguageEnums();
        assertEquals(EnumSet.allOf(Language.class), supportedEnums);
        assertEquals(
                Arrays.asList(
                        Language.PL,
                        Language.EN,
                        Language.DE,
                        Language.ES,
                        Language.FR,
                        Language.CS),
                new ArrayList<Language>(supportedEnums));
        assertThrows(UnsupportedOperationException.class, () -> supportedEnums.add(Language.PL));
        assertThrows(UnsupportedOperationException.class, supportedEnums::clear);

        for (Language lang : Language.values()) {
            assertTrue(LemmaJetModels.isSupportedLanguage(lang));
        }
        assertFalse(LemmaJetModels.isSupportedLanguage((Language) null));

        assertSame(PolishModels.mdBalancedStemmer(), LemmaJetModels.stemmer(Language.PL));
        assertSame(
                PolishModels.mdBalancedStemmer(),
                LemmaJetModels.stemmer(Language.PL, Profile.MD_BALANCED));
        assertSame(
                PolishModels.mdBalancedStemmer(),
                LemmaJetModels.find(Language.PL, Mode.STEM, Profile.DEFAULT));
        assertSame(PolishModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer(Language.PL));
        assertSame(
                PolishModels.mdBalancedLemmatizer(),
                LemmaJetModels.lemmatizer(Language.PL, Profile.MD_BALANCED));
        assertSame(
                PolishModels.mdBalancedLemmatizer(),
                LemmaJetModels.find(Language.PL, Mode.LEMMA, Profile.DEFAULT));

        assertSame(EnglishModels.mdBalancedStemmer(), LemmaJetModels.stemmer(Language.EN));
        assertSame(
                EnglishModels.mdBalancedStemmer(),
                LemmaJetModels.stemmer(Language.EN, Profile.DEFAULT));
        assertSame(
                EnglishModels.mdBalancedStemmer(),
                LemmaJetModels.find(Language.EN, Mode.STEM, Profile.MD_BALANCED));
        assertSame(EnglishModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer(Language.EN));
        assertSame(
                EnglishModels.mdBalancedLemmatizer(),
                LemmaJetModels.lemmatizer(Language.EN, Profile.DEFAULT));
        assertSame(
                EnglishModels.mdBalancedLemmatizer(),
                LemmaJetModels.find(Language.EN, Mode.LEMMA, Profile.MD_BALANCED));

        assertSame(GermanModels.mdBalancedStemmer(), LemmaJetModels.stemmer(Language.DE));
        assertSame(
                GermanModels.mdBalancedStemmer(),
                LemmaJetModels.stemmer(Language.DE, Profile.DEFAULT));
        assertSame(
                GermanModels.mdBalancedStemmer(),
                LemmaJetModels.find(Language.DE, Mode.STEM, Profile.DEFAULT));
        assertSame(GermanModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer(Language.DE));
        assertSame(
                GermanModels.mdBalancedLemmatizer(),
                LemmaJetModels.lemmatizer(Language.DE, Profile.DEFAULT));
        assertSame(
                GermanModels.mdBalancedLemmatizer(),
                LemmaJetModels.find(Language.DE, Mode.LEMMA, Profile.DEFAULT));

        assertSame(SpanishModels.mdBalancedStemmer(), LemmaJetModels.stemmer(Language.ES));
        assertSame(
                SpanishModels.mdBalancedStemmer(),
                LemmaJetModels.stemmer(Language.ES, Profile.DEFAULT));
        assertSame(
                SpanishModels.mdBalancedStemmer(),
                LemmaJetModels.find(Language.ES, Mode.STEM, Profile.DEFAULT));
        assertSame(SpanishModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer(Language.ES));
        assertSame(
                SpanishModels.mdBalancedLemmatizer(),
                LemmaJetModels.lemmatizer(Language.ES, Profile.DEFAULT));
        assertSame(
                SpanishModels.mdBalancedLemmatizer(),
                LemmaJetModels.find(Language.ES, Mode.LEMMA, Profile.DEFAULT));

        assertSame(FrenchModels.mdBalancedStemmer(), LemmaJetModels.stemmer(Language.FR));
        assertSame(
                FrenchModels.mdBalancedStemmer(),
                LemmaJetModels.stemmer(Language.FR, Profile.DEFAULT));
        assertSame(
                FrenchModels.mdBalancedStemmer(),
                LemmaJetModels.find(Language.FR, Mode.STEM, Profile.DEFAULT));
        assertSame(FrenchModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer(Language.FR));
        assertSame(
                FrenchModels.mdBalancedLemmatizer(),
                LemmaJetModels.lemmatizer(Language.FR, Profile.DEFAULT));
        assertSame(
                FrenchModels.mdBalancedLemmatizer(),
                LemmaJetModels.find(Language.FR, Mode.LEMMA, Profile.DEFAULT));

        assertSame(CzechModels.mdBalancedStemmer(), LemmaJetModels.stemmer(Language.CS));
        assertSame(
                CzechModels.mdBalancedStemmer(),
                LemmaJetModels.stemmer(Language.CS, Profile.DEFAULT));
        assertSame(
                CzechModels.mdBalancedStemmer(),
                LemmaJetModels.find(Language.CS, Mode.STEM, Profile.DEFAULT));
        assertSame(CzechModels.mdBalancedLemmatizer(), LemmaJetModels.lemmatizer(Language.CS));
        assertSame(
                CzechModels.mdBalancedLemmatizer(),
                LemmaJetModels.lemmatizer(Language.CS, Profile.DEFAULT));
        assertSame(
                CzechModels.mdBalancedLemmatizer(),
                LemmaJetModels.find(Language.CS, Mode.LEMMA, Profile.DEFAULT));

        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.stemmer((Language) null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.stemmer(Language.PL, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.lemmatizer((Language) null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.lemmatizer(Language.PL, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.lemmatizer((String) null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.find(null, Mode.STEM, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.find(Language.PL, null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.find(Language.PL, Mode.STEM, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.supportedProfiles((Language) null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.supportedProfiles("zz"));

        Set<Profile> bundled = LemmaJetModels.supportedProfiles(Language.PL);
        assertTrue(bundled.contains(Profile.DEFAULT));
        assertEquals(bundled, LemmaJetModels.supportedProfiles("polish"));
        for (Profile p : Profile.values()) {
            if (bundled.contains(p)) {
                assertNotNull(LemmaJetModels.find(Language.PL, Mode.STEM, p));
                assertNotNull(LemmaJetModels.find("pl", "stem", p.id()));
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> LemmaJetModels.find(Language.PL, Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> LemmaJetModels.find("pl", "stem", p.id()));
            }
        }
    }

    @Test
    void subsetClasspathDiscoveryAndActionableMissingPackErrors() throws IOException {
        final String servicePath = "META-INF/services/" + LanguageModelProvider.class.getName();
        final ClassLoader baseCl = LemmaJetModels.class.getClassLoader();

        // (a) Empty classpath: zero providers discovered; findIn throws actionable IllegalStateException
        ClassLoader emptyCl =
                new ClassLoader(baseCl) {
                    @Override
                    public Enumeration<URL> getResources(String name) throws IOException {
                        if (servicePath.equals(name)) {
                            return Collections.emptyEnumeration();
                        }
                        return super.getResources(name);
                    }

                    @Override
                    public URL getResource(String name) {
                        if (servicePath.equals(name)) {
                            return null;
                        }
                        return super.getResource(name);
                    }
                };
        Map<Language, LanguageModelProvider> emptyProviders =
                LemmaJetModels.discoverProviders(emptyCl);
        assertTrue(emptyProviders.isEmpty());
        assertThrows(
                UnsupportedOperationException.class,
                () -> emptyProviders.put(Language.PL, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.findIn(emptyProviders, null, Mode.STEM, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.findIn(emptyProviders, Language.PL, null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> LemmaJetModels.findIn(emptyProviders, Language.PL, Mode.STEM, null));
        IllegalStateException missingPl =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                LemmaJetModels.findIn(
                                        emptyProviders, Language.PL, Mode.STEM, Profile.DEFAULT));
        assertTrue(missingPl.getMessage().contains("org.lemmajet:lemmajet-lang-pl"));
        assertTrue(missingPl.getMessage().contains("org.lemmajet:lemmajet-lang-all"));

        // (b) PL-only classpath: PL resolves, EN fails with actionable IllegalStateException
        ClassLoader plOnlyCl =
                new ClassLoader(baseCl) {
                    @Override
                    public Enumeration<URL> getResources(String name) throws IOException {
                        if (servicePath.equals(name)) {
                            List<URL> filtered = new ArrayList<URL>();
                            Enumeration<URL> all = super.getResources(name);
                            while (all.hasMoreElements()) {
                                URL url = all.nextElement();
                                if (url.toString().contains("lemmajet-lang-pl")) {
                                    filtered.add(url);
                                }
                            }
                            return Collections.enumeration(filtered);
                        }
                        return super.getResources(name);
                    }
                };
        Map<Language, LanguageModelProvider> plProviders =
                LemmaJetModels.discoverProviders(plOnlyCl);
        assertEquals(Collections.singleton(Language.PL), plProviders.keySet());
        assertSame(
                PolishModels.mdBalancedStemmer(),
                LemmaJetModels.findIn(plProviders, Language.PL, Mode.STEM, Profile.DEFAULT));
        IllegalStateException missingEn =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                LemmaJetModels.findIn(
                                        plProviders, Language.EN, Mode.LEMMA, Profile.DEFAULT));
        assertTrue(missingEn.getMessage().contains("org.lemmajet:lemmajet-lang-en"));
        assertTrue(missingEn.getMessage().contains("org.lemmajet:lemmajet-lang-all"));

        // (c) Deterministic ordering (pl before cs even if cs URL appears first) & duplicate URLs
        ClassLoader reversedDupCl =
                new ClassLoader(baseCl) {
                    @Override
                    public Enumeration<URL> getResources(String name) throws IOException {
                        if (servicePath.equals(name)) {
                            URL plUrl = null;
                            URL csUrl = null;
                            Enumeration<URL> all = super.getResources(name);
                            while (all.hasMoreElements()) {
                                URL url = all.nextElement();
                                String s = url.toString();
                                if (s.contains("lemmajet-lang-pl")) {
                                    plUrl = url;
                                } else if (s.contains("lemmajet-lang-cs")) {
                                    csUrl = url;
                                }
                            }
                            List<URL> ordered = new ArrayList<URL>();
                            if (csUrl != null) {
                                ordered.add(csUrl);
                            }
                            if (plUrl != null) {
                                ordered.add(plUrl);
                                ordered.add(plUrl);
                            }
                            return Collections.enumeration(ordered);
                        }
                        return super.getResources(name);
                    }
                };
        Map<Language, LanguageModelProvider> orderedProviders =
                LemmaJetModels.discoverProviders(reversedDupCl);
        assertEquals(
                Arrays.asList(Language.PL, Language.CS),
                new ArrayList<Language>(orderedProviders.keySet()));
    }

    @Test
    void stringIdentityReferenceAndNullEmptyContract() {
        Stemmer pl = LemmaJetModels.stemmer("pl");
        assertNull(pl.stem((String) null));

        String empty = "";
        assertSame(empty, pl.stem(empty));

        String unchanged = new String("dom");
        assertSame(unchanged, pl.stem(unchanged));

        String upperIdentityWord = "DOM";
        String stemmedUpper = pl.stem(upperIdentityWord);
        assertEquals("dom", stemmedUpper);
        assertNotSame(upperIdentityWord, stemmedUpper);

        String inflected = "domami";
        assertEquals("dom", pl.stem(inflected));

        // Identity exception hits where word.equals(EXC_RESULT_STR[slot]) must return same String ref
        Lemmatizer plLemma = LemmaJetModels.lemmatizer("pl");
        String plExcIdentity = new String("cz\u0142owiek");
        assertSame(plExcIdentity, plLemma.lemmatize(plExcIdentity));

        Stemmer enStem = LemmaJetModels.stemmer("en");
        String enExcIdentity = new String("go");
        assertSame(enExcIdentity, enStem.stem(enExcIdentity));
    }

    @Test
    void inPlaceResizeAndRetryForLowercaseAndMixedCaseExpandingTokens() {
        Lemmatizer pl = LemmaJetModels.lemmatizer("pl");
        String expected = "cz\u0142owiek"; // 8 chars

        for (String input : Arrays.asList("ludzie", "LUDZIE")) {
            final int off = 2;
            char[] undersized = new char[off + input.length()];
            Arrays.fill(undersized, '#');
            input.getChars(0, input.length(), undersized, off);

            int res = pl.lemmatizeInPlace(undersized, off, input.length());
            assertTrue(res < Stemmer.UNCHANGED, "Expected ~needed sentinel for " + input);
            int req = Stemmer.requiredLength(res);
            assertEquals(expected.length(), req);

            char[] resized = new char[off + req + 2];
            Arrays.fill(resized, '#');
            System.arraycopy(undersized, off, resized, off, input.length());

            int written = pl.lemmatizeInPlace(resized, off, input.length());
            assertEquals(expected.length(), written);
            assertEquals(expected, new String(resized, off, written));
            assertEquals('#', resized[0]);
            assertEquals('#', resized[1]);
            assertEquals('#', resized[off + written]);
            assertEquals('#', resized[off + written + 1]);
        }

        // Also exercise stemLowerInPlace ~needed retry on lowercase expanding token
        char[] lowerUndersized = new char[2 + "ludzie".length()];
        Arrays.fill(lowerUndersized, '#');
        "ludzie".getChars(0, 6, lowerUndersized, 2);
        int lowerRes = pl.lemmatizeLowerInPlace(lowerUndersized, 2, 6);
        assertEquals(~8, lowerRes);
        char[] lowerResized = new char[2 + Stemmer.requiredLength(lowerRes) + 2];
        Arrays.fill(lowerResized, '#');
        System.arraycopy(lowerUndersized, 2, lowerResized, 2, 6);
        assertEquals(8, pl.lemmatizeLowerInPlace(lowerResized, 2, 6));
        assertEquals(expected, new String(lowerResized, 2, 8));
        assertEquals('#', lowerResized[0]);
        assertEquals('#', lowerResized[10]);
    }

    @Test
    void inPlacePrefixStripArraycopyOverlapAtNonZeroOffset() {
        Lemmatizer pl = LemmaJetModels.lemmatizer("pl");
        final int off = 2;

        for (String[] pair :
                new String[][] {
                    {"najdobry", "dobry"},
                    {"najwielki", "wielki"}
                }) {
            String input = pair[0];
            String expected = pair[1];
            char[] buf = new char[off + input.length() + 2];
            Arrays.fill(buf, '#');
            input.getChars(0, input.length(), buf, off);

            int len = pl.lemmatizeInPlace(buf, off, input.length());
            assertEquals(expected.length(), len);
            assertEquals(expected, new String(buf, off, len));
            assertEquals('#', buf[0]);
            assertEquals('#', buf[1]);
            assertEquals('#', buf[off + input.length()]);
            assertEquals('#', buf[off + input.length() + 1]);
        }

        // Verify overlapping System.arraycopy at off > 0 on a prefix-stripping Stemmer
        Stemmer prefixStripper =
                new Stemmer() {
                    @Override
                    public String stem(String word) {
                        return word != null && word.startsWith("un") ? word.substring(2) : word;
                    }

                    @Override
                    public int stem(
                            char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
                        if (srcLen > 2 && src[srcOffset] == 'u' && src[srcOffset + 1] == 'n') {
                            int outLen = srcLen - 2;
                            System.arraycopy(src, srcOffset + 2, dst, dstOffset, outLen);
                            return outLen;
                        }
                        return UNCHANGED;
                    }

                    @Override
                    public int maxExpansion() {
                        return 0;
                    }

                    @Override
                    public ModelInfo modelInfo() {
                        return pl.modelInfo();
                    }
                };
        char[] pfxBuf = "##unhappy##".toCharArray();
        int pfxLen = prefixStripper.stemInPlace(pfxBuf, 2, 7);
        assertEquals(5, pfxLen);
        assertEquals("happy", new String(pfxBuf, 2, pfxLen));
        assertEquals('#', pfxBuf[0]);
        assertEquals('#', pfxBuf[1]);
        assertEquals('#', pfxBuf[9]);
        assertEquals('#', pfxBuf[10]);
    }

    @Test
    void turkishLocaleInPlaceSpecialCasingAndSurrogatePairs() {
        Locale.setDefault(new Locale("tr", "TR"));
        Stemmer en = LemmaJetModels.stemmer("en");
        Stemmer pl = LemmaJetModels.stemmer("pl");

        // \u0130 ("İ") -> "i\u0307" (1 -> 2 chars): undersized buffer returns ~2, resized writes "i\u0307"
        char[] dottedUndersized = new char[] {'#', '\u0130'};
        int dottedRes = en.stemInPlace(dottedUndersized, 1, 1);
        assertEquals(~2, dottedRes);
        char[] dottedBuf = new char[] {'#', '\u0130', '#', '#'};
        assertEquals(2, en.stemInPlace(dottedBuf, 1, 1));
        assertEquals("i\u0307", new String(dottedBuf, 1, 2));
        assertEquals('#', dottedBuf[0]);
        assertEquals('#', dottedBuf[3]);

        // \u03A3 ("Σ") -> "\u03c3" ("σ") in-place
        char[] sigmaBuf = new char[] {'#', '\u03A3', '#'};
        assertEquals(1, en.stemInPlace(sigmaBuf, 1, 1));
        assertEquals("\u03c3", new String(sigmaBuf, 1, 1));
        assertEquals('#', sigmaBuf[0]);
        assertEquals('#', sigmaBuf[2]);

        // Surrogate pair preserved across stem(String), stem(char[]), and stemInPlace(char[])
        String surrogateInput = "\uD83D\uDE00domami";
        assertEquals("\uD83D\uDE00dom", pl.stem(surrogateInput));

        char[] dst = new char[16];
        int charLen = pl.stem(surrogateInput.toCharArray(), 0, surrogateInput.length(), dst, 0);
        assertEquals(5, charLen);
        assertEquals("\uD83D\uDE00dom", new String(dst, 0, charLen));

        char[] inPlaceSurrogate = ("##" + surrogateInput + "##").toCharArray();
        int inPlaceLen = pl.stemInPlace(inPlaceSurrogate, 2, surrogateInput.length());
        assertEquals(5, inPlaceLen);
        assertEquals("\uD83D\uDE00dom", new String(inPlaceSurrogate, 2, inPlaceLen));
        assertEquals('#', inPlaceSurrogate[0]);
        assertEquals('#', inPlaceSurrogate[1]);
        assertEquals('#', inPlaceSurrogate[2 + surrogateInput.length()]);
        assertEquals('#', inPlaceSurrogate[3 + surrogateInput.length()]);
    }

    @Test
    void graalVmNativeImagePropertiesPresentForCoreAndAllLanguagePacks() throws IOException {
        ClassLoader cl = LemmaJetModels.class.getClassLoader();
        List<String> artifacts =
                Arrays.asList(
                        "lemmajet-core",
                        "lemmajet-lang-pl",
                        "lemmajet-lang-en",
                        "lemmajet-lang-de",
                        "lemmajet-lang-es",
                        "lemmajet-lang-fr",
                        "lemmajet-lang-cs");
        for (String artifact : artifacts) {
            String path =
                    "META-INF/native-image/org.lemmajet/"
                            + artifact
                            + "/native-image.properties";
            try (InputStream in = cl.getResourceAsStream(path)) {
                assertNotNull(in, "Missing GraalVM resource: " + path);
                byte[] bytes = new byte[4096];
                int read = in.read(bytes);
                assertTrue(read > 0, "Empty GraalVM resource: " + path);
                String content = new String(bytes, 0, read, StandardCharsets.UTF_8);
                assertTrue(
                        content.contains("--initialize-at-build-time="),
                        "Expected --initialize-at-build-time= in " + path);
            }
        }
    }

    @Test
    void charArrayBoundsSentinelsAndSliceIsolation() {
        Stemmer pl = LemmaJetModels.stemmer("pl");
        Stemmer en = LemmaJetModels.stemmer("en");

        // UNCHANGED does not mutate dst
        char[] dst = new char[] {'#', '#', '#', '#', '#'};
        assertEquals(Stemmer.UNCHANGED, pl.stem(new char[0], 0, 0, dst, 0));
        assertArrayEquals(new char[] {'#', '#', '#', '#', '#'}, dst);

        char[] unchangedSrc = "dom".toCharArray();
        assertEquals(Stemmer.UNCHANGED, pl.stem(unchangedSrc, 0, unchangedSrc.length, dst, 1));
        assertArrayEquals(new char[] {'#', '#', '#', '#', '#'}, dst);

        // 0-capacity dst on "A" -> "a" MUST return ~1 (-2), distinct from UNCHANGED (-1)
        int codeZeroCap = en.stem(new char[] {'A'}, 0, 1, new char[0], 0);
        assertEquals(~1, codeZeroCap);
        assertEquals(-2, codeZeroCap);
        assertEquals(1, Stemmer.requiredLength(codeZeroCap));

        // Null dst with dstOffset == 0 probes required length cleanly
        char[] probeSrc = "domami".toCharArray();
        int probeCode = pl.stem(probeSrc, 0, probeSrc.length, null, 0);
        assertEquals(~3, probeCode);
        assertEquals(3, Stemmer.requiredLength(probeCode));

        // Non-zero srcOffset and dstOffset isolation
        char[] paddedSrc = "xxDOMAMIyy".toCharArray();
        char[] paddedDst = new char[] {'Z', 'Z', 'Z', 'Z', 'Z', 'Z'};
        int written = pl.stem(paddedSrc, 2, 6, paddedDst, 2);
        assertEquals(3, written);
        assertArrayEquals(new char[] {'Z', 'Z', 'd', 'o', 'm', 'Z'}, paddedDst);

        // Invalid offsets fail safely with UNCHANGED without throwing
        assertEquals(Stemmer.UNCHANGED, pl.stem(paddedSrc, -1, 2, paddedDst, 0));
        assertEquals(Stemmer.UNCHANGED, pl.stem(paddedSrc, 0, 99, paddedDst, 0));
        assertEquals(Stemmer.UNCHANGED, pl.stem(paddedSrc, 2, 6, paddedDst, -1));
        assertEquals(Stemmer.UNCHANGED, pl.stem(paddedSrc, 2, 6, paddedDst, 99));
    }

    @Test
    void turkishDefaultLocaleDoesNotCorruptCaseFolding() {
        Locale.setDefault(new Locale("tr", "TR"));

        Stemmer en = LemmaJetModels.stemmer("en");
        Stemmer pl = LemmaJetModels.stemmer("pl");

        assertEquals("i", en.stem("I"));
        assertEquals("info", en.stem("INFO"));
        assertEquals("i\u0307stanbul", en.stem("\u0130stanbul"));
        assertEquals("\u03c3", en.stem("\u03A3"));
        assertEquals("dom", pl.stem("DOMAMI"));

        char[] dst = new char[32];
        int len = en.stem("INFO".toCharArray(), 0, 4, dst, 0);
        assertEquals(4, len);
        assertEquals("info", new String(dst, 0, len));

        int dottedLen = en.stem("\u0130".toCharArray(), 0, 1, dst, 0);
        assertEquals(2, dottedLen);
        assertEquals("i\u0307", new String(dst, 0, dottedLen));
    }

    @Test
    void surrogatePairsUnpairedSurrogatesAndTenThousandCharTokensAreSafe() {
        List<String> edgeInputs =
                Arrays.asList(
                        "",
                        "\uD83D\uDE00",
                        "\uD835\uDC00",
                        "domami\uD83D\uDE00",
                        "\uD83D\uDE00domami",
                        "running\uD835\uDC00",
                        "\uD800",
                        "\uDC00",
                        "dom\uD800",
                        "\uDC00dom",
                        "domami\uD800",
                        repeatChar('a', 10_500),
                        repeatChar('x', 10_500) + "domami");

        for (String lang : LemmaJetModels.supportedLanguages()) {
            for (String mode : Arrays.asList("stem", "lemma")) {
                Stemmer model = LemmaJetModels.find(lang, mode, "md_balanced");
                for (String token : edgeInputs) {
                    String sRes = model.stem(token);
                    assertNotNull(sRes);

                    char[] src = token.toCharArray();
                    char[] dst = new char[src.length + model.maxExpansion() + 8];
                    int cLen = model.stem(src, 0, src.length, dst, 0);
                    String cRes = cLen == Stemmer.UNCHANGED ? token : new String(dst, 0, cLen);
                    assertEquals(
                            sRes,
                            cRes,
                            "String vs char[] mismatch on edge token len=" + token.length() + " in " + lang);
                }
            }
        }

        // Verify valid surrogate pair is preserved cleanly on both identity and suffix-stripped tokens
        Stemmer pl = LemmaJetModels.stemmer("pl");
        String leadingEmoji = "\uD83D\uDE00domami";
        String leadingStemmed = pl.stem(leadingEmoji);
        assertEquals("\uD83D\uDE00dom", leadingStemmed);
        assertTrue(Character.isSurrogatePair(leadingStemmed.charAt(0), leadingStemmed.charAt(1)));

        String trailingEmoji = "domami\uD83D\uDE00";
        assertSame(trailingEmoji, pl.stem(trailingEmoji));
    }

    @Test
    void modelInfoAndMaxExpansionPopulatedForAllModels() {
        for (String lang : LemmaJetModels.supportedLanguages()) {
            for (String mode : Arrays.asList("stem", "lemma")) {
                Stemmer model = LemmaJetModels.find(lang, mode, "md_balanced");
                assertTrue(model.maxExpansion() >= 1);
                ModelInfo info = model.modelInfo();
                assertNotNull(info);
                assertEquals("md-balanced", info.name());
                assertEquals(lang, info.language());
                assertFalse(info.languageName().isEmpty());
                assertEquals(mode, info.mode());
                assertEquals("md", info.size());
                assertEquals("balanced", info.variant());
                assertEquals("0.9.0", info.version());
                assertNotNull(info.createdAt());
                assertNotNull(info.vocabularySize());
                assertTrue(info.vocabularySize().intValue() > 0);
                assertNotNull(info.uniqueExceptions());
                assertNotNull(info.precision());
                assertNotNull(info.recall());
                assertNotNull(info.f1());
            }
        }
    }

    private static String repeatChar(char c, int count) {
        char[] chars = new char[count];
        Arrays.fill(chars, c);
        return new String(chars);
    }
}
