/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * Contract tests for {@link Stemmer}, {@link Lemmatizer}, {@link ModelInfo}, and Locale.ROOT
 * BMP case-folding assumptions.
 */
final class CoreContractTest {

    private final Locale originalDefaultLocale = Locale.getDefault();

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(originalDefaultLocale);
    }

    @Test
    void modelInfoAccessorsNullablesAndEquality() {
        ModelInfo a =
                new ModelInfo(
                        "md-balanced",
                        "pl",
                        "Polish",
                        "stem",
                        "md",
                        "balanced",
                        "0.9.0",
                        "2026-12-02T00:00:00Z",
                        Integer.valueOf(1200),
                        Integer.valueOf(42),
                        Double.valueOf(0.95),
                        Double.valueOf(0.92),
                        Double.valueOf(0.935));
        ModelInfo b =
                new ModelInfo(
                        "md-balanced",
                        "pl",
                        "Polish",
                        "stem",
                        "md",
                        "balanced",
                        "0.9.0",
                        "2026-12-02T00:00:00Z",
                        Integer.valueOf(1200),
                        Integer.valueOf(42),
                        Double.valueOf(0.95),
                        Double.valueOf(0.92),
                        Double.valueOf(0.935));
        ModelInfo minimal =
                new ModelInfo(
                        "custom", "", "", "lemma", "", "", null, null, null, null, null, null, null);

        assertEquals("md-balanced", a.name());
        assertEquals("pl", a.language());
        assertEquals("Polish", a.languageName());
        assertEquals("stem", a.mode());
        assertEquals("md", a.size());
        assertEquals("balanced", a.variant());
        assertEquals("0.9.0", a.version());
        assertEquals("2026-12-02T00:00:00Z", a.createdAt());
        assertEquals(Integer.valueOf(1200), a.vocabularySize());
        assertEquals(Integer.valueOf(42), a.uniqueExceptions());
        assertEquals(Double.valueOf(0.95), a.precision());
        assertEquals(Double.valueOf(0.92), a.recall());
        assertEquals(Double.valueOf(0.935), a.f1());

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, minimal);
        assertNotEquals(a, null);
        assertNotEquals(a, "not-a-model-info");
        assertNull(minimal.version());
        assertNull(minimal.createdAt());
        assertNull(minimal.vocabularySize());
        assertNull(minimal.uniqueExceptions());
        assertNull(minimal.precision());
        assertNull(minimal.recall());
        assertNull(minimal.f1());
        assertEquals("ModelInfo{name=md-balanced, language=pl, mode=stem, size=md, variant=balanced}", a.toString());
    }

    @Test
    void requiredLengthBitwiseNotSentinelContract() {
        assertEquals(-1, Stemmer.UNCHANGED);
        assertEquals(1, Stemmer.requiredLength(~1));
        assertEquals(1, Stemmer.requiredLength(-2));
        assertEquals(5, Stemmer.requiredLength(~5));
        assertEquals(128, Stemmer.requiredLength(~128));
    }

    @Test
    void stemmerAndLemmatizerDefaultsAndIdentityContract() {
        StubLemmatizer stub = new StubLemmatizer();

        assertNull(stub.stem((String) null));
        String empty = "";
        assertSame(empty, stub.stem(empty));

        String unchanged = "house";
        assertSame(unchanged, stub.stem(unchanged));

        String upper = "HOUSE";
        String folded = stub.stem(upper);
        assertEquals("house", folded);
        assertNotSame(upper, folded);

        assertEquals("house", stub.stemWord("HOUSE"));
        assertEquals("house", stub.lemmatize("HOUSE"));
        assertEquals("house", stub.lemmatizeWord("HOUSE"));

        assertEquals(Collections.emptyList(), stub.stemWords((List<String>) null));
        assertEquals(Collections.emptyList(), stub.stemWords(Collections.<String>emptyList()));
        assertEquals(Collections.emptyList(), stub.lemmatizeWords(Collections.<String>emptyList()));
        assertArrayEquals(new String[0], stub.stemWords((String[]) null));
        assertArrayEquals(new String[0], stub.stemWords(new String[0]));
        assertArrayEquals(new String[0], stub.lemmatizeWords(new String[0]));

        List<String> listRes = stub.lemmatizeWords(Arrays.asList("Cat", "dog", null));
        assertEquals(Arrays.asList("cat", "dog", null), listRes);
        assertArrayEquals(new String[] {"cat", "dog"}, stub.lemmatizeWords(new String[] {"Cat", "dog"}));

        char[] dst = new char[] {'X', 'Y', 'Z'};
        assertEquals(Stemmer.UNCHANGED, stub.stem(new char[0], 0, 0, dst, 0));
        assertArrayEquals(new char[] {'X', 'Y', 'Z'}, dst);

        char[] emptyDst = new char[0];
        int sentinel = stub.stem(new char[] {'A'}, 0, 1, emptyDst, 0);
        assertEquals(~1, sentinel);
        assertEquals(1, Stemmer.requiredLength(sentinel));

        char[] out = new char[4];
        assertEquals(1, stub.lemmatize(new char[] {'A'}, 0, 1, out, 0));
        assertEquals('a', out[0]);
        assertEquals(Stemmer.UNCHANGED, stub.lemmatizeLower(new char[] {'a'}, 0, 1, out, 0));
    }

    @Test
    void defaultInPlaceMethodsHandleInvalidSlicesUnchangedTransformsAndResizeRetry() {
        StubLemmatizer stub = new StubLemmatizer();

        // Invalid / empty slices return UNCHANGED without throwing
        char[] sample = "xxHOUSEyy".toCharArray();
        assertEquals(Stemmer.UNCHANGED, stub.stemInPlace(null, 0, 1));
        assertEquals(Stemmer.UNCHANGED, stub.stemInPlace(sample, -1, 2));
        assertEquals(Stemmer.UNCHANGED, stub.stemInPlace(sample, 0, 0));
        assertEquals(Stemmer.UNCHANGED, stub.stemInPlace(sample, 2, 99));
        assertEquals(Stemmer.UNCHANGED, stub.stemLowerInPlace(null, 0, 1));
        assertEquals(Stemmer.UNCHANGED, stub.lemmatizeInPlace(sample, -1, 2));
        assertEquals(Stemmer.UNCHANGED, stub.lemmatizeLowerInPlace(sample, 2, 0));

        // Unchanged token returns UNCHANGED and leaves buffer untouched
        char[] unchangedBuf = "xxhouseyy".toCharArray();
        assertEquals(Stemmer.UNCHANGED, stub.stemInPlace(unchangedBuf, 2, 5));
        assertArrayEquals("xxhouseyy".toCharArray(), unchangedBuf);
        assertEquals(Stemmer.UNCHANGED, stub.stemLowerInPlace(unchangedBuf, 2, 5));
        assertEquals(Stemmer.UNCHANGED, stub.lemmatizeInPlace(unchangedBuf, 2, 5));
        assertEquals(Stemmer.UNCHANGED, stub.lemmatizeLowerInPlace(unchangedBuf, 2, 5));

        // Same-length transform mutates slice at non-zero offset with intact canaries
        char[] upperBuf = "xxHOUSEyy".toCharArray();
        assertEquals(5, stub.stemInPlace(upperBuf, 2, 5));
        assertArrayEquals("xxhouseyy".toCharArray(), upperBuf);

        char[] upperLemmaBuf = "xxHOUSEyy".toCharArray();
        assertEquals(5, stub.lemmatizeInPlace(upperLemmaBuf, 2, 5));
        assertArrayEquals("xxhouseyy".toCharArray(), upperLemmaBuf);

        // Shrinking + expanding transforms exercise default resize-and-retry & System.arraycopy
        Lemmatizer transforming =
                new Lemmatizer() {
                    @Override
                    public String stem(String word) {
                        if ("cats".equalsIgnoreCase(word)) {
                            return "cat";
                        }
                        if ("go".equalsIgnoreCase(word)) {
                            return "went";
                        }
                        return word;
                    }

                    @Override
                    public int stem(
                            char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
                        if (src == null || srcOffset < 0 || srcLen <= 0 || srcOffset > src.length - srcLen) {
                            return UNCHANGED;
                        }
                        String raw = new String(src, srcOffset, srcLen);
                        String outStr = stem(raw);
                        if (outStr.equals(raw)) {
                            return UNCHANGED;
                        }
                        int dstRemaining = dst == null ? 0 : dst.length - dstOffset;
                        if (dstRemaining < outStr.length()) {
                            return ~outStr.length();
                        }
                        outStr.getChars(0, outStr.length(), dst, dstOffset);
                        return outStr.length();
                    }

                    @Override
                    public int maxExpansion() {
                        return 2;
                    }

                    @Override
                    public ModelInfo modelInfo() {
                        return StubLemmatizer.INFO;
                    }
                };

        // Shrinking at non-zero offset preserves leading and trailing canaries
        char[] shrinkBuf = "xxcatsyy".toCharArray();
        assertEquals(3, transforming.stemInPlace(shrinkBuf, 2, 4));
        assertEquals("cat", new String(shrinkBuf, 2, 3));
        assertEquals('x', shrinkBuf[0]);
        assertEquals('x', shrinkBuf[1]);
        assertEquals('y', shrinkBuf[6]);
        assertEquals('y', shrinkBuf[7]);

        char[] shrinkLowerBuf = "xxcatsyy".toCharArray();
        assertEquals(3, transforming.lemmatizeLowerInPlace(shrinkLowerBuf, 2, 4));
        assertEquals("cat", new String(shrinkLowerBuf, 2, 3));

        // Expanding in undersized buffer returns ~requiredLen; resizing & retrying succeeds
        char[] undersized = "xxgo".toCharArray();
        int res = transforming.lemmatizeInPlace(undersized, 2, 2);
        assertEquals(~4, res);
        assertEquals(4, Stemmer.requiredLength(res));
        char[] resized = new char[2 + Stemmer.requiredLength(res) + 2];
        Arrays.fill(resized, 'Z');
        System.arraycopy(undersized, 0, resized, 0, undersized.length);
        assertEquals(4, transforming.lemmatizeInPlace(resized, 2, 2));
        assertArrayEquals("xxwentZZ".toCharArray(), resized);
    }

    @Test
    void exhaustiveBmpCharacterToLowerCaseMatchesLocaleRoot() {
        for (int cp = 0; cp <= 0xFFFF; cp++) {
            char c = (char) cp;
            if (c == '\u0130' || c == '\u03A3' || Character.isSurrogate(c)) {
                continue;
            }
            String byChar = String.valueOf(Character.toLowerCase(c));
            String byLocaleRoot = String.valueOf(c).toLowerCase(Locale.ROOT);
            assertEquals(
                    byLocaleRoot,
                    byChar,
                    "Mismatch at BMP code point U+" + Integer.toHexString(cp).toUpperCase(Locale.ROOT));
        }
    }

    @Test
    void turkishLocaleDoesNotCorruptAsciiOrSpecialCasing() {
        Locale.setDefault(new Locale("tr", "TR"));

        assertEquals("info", "INFO".toLowerCase(Locale.ROOT));
        assertEquals("i", String.valueOf(Character.toLowerCase('I')));
        assertEquals("i\u0307", "\u0130".toLowerCase(Locale.ROOT));
        assertEquals("\u03c3", "\u03A3".toLowerCase(Locale.ROOT));
    }

    @Test
    void modeEnumContractAndLocaleSafeParsing() {
        assertEquals(2, Mode.values().length);
        assertEquals("stem", Mode.STEM.id());
        assertEquals("stem", Mode.STEM.toString());
        assertEquals("lemma", Mode.LEMMA.id());
        assertEquals("lemma", Mode.LEMMA.toString());

        assertSame(Mode.STEM, Mode.fromString("stem"));
        assertSame(Mode.STEM, Mode.fromString("  STEM \t"));
        assertSame(Mode.LEMMA, Mode.fromString("lemma"));
        assertSame(Mode.LEMMA, Mode.fromString("  LeMmA "));

        Locale.setDefault(new Locale("tr", "TR"));
        assertSame(Mode.STEM, Mode.fromString("STEM"));
        assertSame(Mode.LEMMA, Mode.fromString("LEMMA"));

        for (String invalid : Arrays.asList(null, "", "   ", "unknown", "stemmer")) {
            IllegalArgumentException ex =
                    assertThrows(IllegalArgumentException.class, () -> Mode.fromString(invalid));
            assertTrue(ex.getMessage().contains("stem"));
            assertTrue(ex.getMessage().contains("lemma"));
        }
    }

    @Test
    void profileEnumContractAndLocaleSafeParsing() {
        Profile[] all = Profile.values();
        assertEquals(18, all.length);
        assertSame(Profile.MD_BALANCED, Profile.DEFAULT);

        String[] sizes = new String[] {"xxs", "xs", "sm", "md", "lg", "xl"};
        String[] variants = new String[] {"precision", "balanced", "recall"};
        int idx = 0;
        for (String size : sizes) {
            for (String variant : variants) {
                Profile p = all[idx++];
                String expectedId = size + "_" + variant;
                assertEquals(expectedId, p.id());
                assertEquals(expectedId, p.toString());
                assertEquals(size, p.size());
                assertEquals(variant, p.variant());
                assertSame(p, Profile.fromString(expectedId));
                assertSame(p, Profile.fromString(" " + size + "-" + variant + " "));
                assertSame(p, Profile.fromString(expectedId.toUpperCase(Locale.ROOT)));
            }
        }

        Locale.setDefault(new Locale("tr", "TR"));
        assertSame(Profile.SM_PRECISION, Profile.fromString("SM_PRECISION"));
        assertSame(Profile.MD_PRECISION, Profile.fromString("  MD-PRECISION "));
        assertSame(Profile.XL_RECALL, Profile.fromString("xl-Recall"));

        for (String invalid : Arrays.asList(null, "", "   ", "invalid", "xxl_balanced", "md_")) {
            assertThrows(IllegalArgumentException.class, () -> Profile.fromString(invalid));
        }
    }

    @Test
    void languageEnumContractAndLocaleSafeParsing() {
        Language[] all = Language.values();
        assertEquals(6, all.length);

        String[][] expected =
                new String[][] {
                    {"pl", "Polish"},
                    {"en", "English"},
                    {"de", "German"},
                    {"es", "Spanish"},
                    {"fr", "French"},
                    {"cs", "Czech"}
                };
        for (int i = 0; i < expected.length; i++) {
            Language lang = all[i];
            String iso = expected[i][0];
            String name = expected[i][1];
            assertEquals(iso, lang.isoCode());
            assertEquals(iso, lang.toString());
            assertEquals(name, lang.englishName());
            assertSame(lang, Language.fromString(iso));
            assertSame(lang, Language.fromString("  " + iso.toUpperCase(Locale.ROOT) + " "));
            assertSame(lang, Language.fromString(name));
            assertSame(lang, Language.fromString(" " + name.toLowerCase(Locale.ROOT) + "\n"));
        }

        Locale.setDefault(new Locale("tr", "TR"));
        assertSame(Language.PL, Language.fromString("POLISH"));
        assertSame(Language.EN, Language.fromString("ENGLISH"));
        assertSame(Language.CS, Language.fromString("CS"));

        for (String invalid : Arrays.asList(null, "", "   ", "zz", "klingon")) {
            assertThrows(IllegalArgumentException.class, () -> Language.fromString(invalid));
        }
    }

    @Test
    void languageModelProviderSpiContract() {
        LanguageModelProvider provider =
                new LanguageModelProvider() {
                    private final Set<Profile> profiles =
                            Collections.unmodifiableSet(EnumSet.of(Profile.MD_BALANCED));
                    private final StubLemmatizer lemmatizer = new StubLemmatizer();

                    @Override
                    public Language language() {
                        return Language.EN;
                    }

                    @Override
                    public Set<Profile> supportedProfiles() {
                        return profiles;
                    }

                    @Override
                    public Stemmer find(Mode mode, Profile profile) {
                        if (mode == null) {
                            throw new IllegalArgumentException("Mode must not be null.");
                        }
                        if (profile == null || !profiles.contains(profile)) {
                            throw new IllegalArgumentException("Unsupported profile: " + profile);
                        }
                        if (mode == Mode.LEMMA) {
                            return lemmatizer;
                        }
                        throw new IllegalArgumentException("Unsupported mode: " + mode);
                    }
                };

        assertSame(Language.EN, provider.language());
        assertEquals(EnumSet.of(Profile.MD_BALANCED), provider.supportedProfiles());
        assertThrows(
                UnsupportedOperationException.class,
                () -> provider.supportedProfiles().add(Profile.XL_BALANCED));

        Stemmer resolved = provider.find(Mode.LEMMA, Profile.MD_BALANCED);
        assertTrue(resolved instanceof Lemmatizer);
        assertEquals("house", resolved.stem("HOUSE"));

        assertThrows(IllegalArgumentException.class, () -> provider.find(null, Profile.MD_BALANCED));
        assertThrows(IllegalArgumentException.class, () -> provider.find(Mode.LEMMA, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> provider.find(Mode.LEMMA, Profile.XL_BALANCED));
    }

    private static final class StubLemmatizer implements Lemmatizer {

        private static final ModelInfo INFO =
                new ModelInfo(
                        "stub", "en", "English", "lemma", "md", "balanced",
                        null, null, null, null, null, null, null);

        @Override
        public String stem(String word) {
            if (word == null || word.isEmpty()) {
                return word;
            }
            String lower = word.toLowerCase(Locale.ROOT);
            return lower.equals(word) ? word : lower;
        }

        @Override
        public int stem(char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
            if (src == null || srcOffset < 0 || srcLen <= 0 || srcOffset > src.length - srcLen) {
                return UNCHANGED;
            }
            int dstRemaining = dst == null ? 0 : dst.length - dstOffset;
            String raw = new String(src, srcOffset, srcLen);
            String lower = raw.toLowerCase(Locale.ROOT);
            if (lower.equals(raw)) {
                return UNCHANGED;
            }
            if (dstRemaining < lower.length()) {
                return ~lower.length();
            }
            lower.getChars(0, lower.length(), dst, dstOffset);
            return lower.length();
        }

        @Override
        public int maxExpansion() {
            return 1;
        }

        @Override
        public ModelInfo modelInfo() {
            return INFO;
        }
    }
}
