/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.en;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.lemmajet.Language;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.ModelInfo;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * Contract and {@link ServiceLoader} verification for the {@code lemmajet-lang-en} pack.
 */
final class EnglishPackTest {

    @Test
    void serviceLoaderDiscoversEnglishProvider() {
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(
                        LanguageModelProvider.class, EnglishPackTest.class.getClassLoader());
        List<LanguageModelProvider> discovered = new ArrayList<LanguageModelProvider>();
        for (LanguageModelProvider provider : loader) {
            if (provider.language() == Language.EN) {
                discovered.add(provider);
            }
        }
        assertEquals(1, discovered.size());
        LanguageModelProvider provider = discovered.get(0);
        assertTrue(provider instanceof EnglishLanguageModelProvider);
        assertSame(Language.EN, provider.language());
        assertEquals(EnglishModels.supportedProfiles(), provider.supportedProfiles());
        assertSame(EnglishModels.stemmer(), provider.find(Mode.STEM, Profile.DEFAULT));
        assertSame(EnglishModels.lemmatizer(), provider.find(Mode.LEMMA, Profile.DEFAULT));
    }

    @Test
    void staticFacadeReturnsLazySingletonsAndMatchesDefaultOutputs() {
        Stemmer defaultStemmer = EnglishModels.stemmer();
        Lemmatizer defaultLemmatizer = EnglishModels.lemmatizer();
        assertSame(EnglishMdBalancedStemmer.mdBalanced(), defaultStemmer);
        assertSame(EnglishMdBalancedLemmatizer.mdBalanced(), defaultLemmatizer);
        assertSame(defaultStemmer, EnglishModels.mdBalancedStemmer());
        assertSame(defaultLemmatizer, EnglishModels.mdBalancedLemmatizer());
        assertSame(defaultStemmer, EnglishModels.stemmer(Profile.MD_BALANCED));
        assertSame(defaultLemmatizer, EnglishModels.lemmatizer(Profile.MD_BALANCED));

        assertEquals("run", defaultStemmer.stem("running"));
        assertEquals("run", defaultLemmatizer.lemmatize("running"));
        assertEquals("go", defaultLemmatizer.lemmatize("went"));
    }

    @Test
    void supportedProfilesOrderingAndAllProfileBounds() {
        Set<Profile> supported = EnglishModels.supportedProfiles();
        assertFalse(supported.isEmpty());
        assertTrue(supported.contains(Profile.DEFAULT));
        assertThrows(
                UnsupportedOperationException.class, () -> supported.add(Profile.XL_BALANCED));

        List<Profile> declaredOrder = new ArrayList<Profile>();
        for (Profile p : Profile.values()) {
            if (supported.contains(p)) {
                declaredOrder.add(p);
                Stemmer stemmer = EnglishModels.find(Mode.STEM, p);
                Stemmer lemmaRaw = EnglishModels.find(Mode.LEMMA, p);
                assertNotNull(stemmer);
                assertTrue(lemmaRaw instanceof Lemmatizer);
                assertSame(stemmer, EnglishModels.stemmer(p));
                assertSame(lemmaRaw, EnglishModels.lemmatizer(p));

                ModelInfo stemInfo = stemmer.modelInfo();
                ModelInfo lemmaInfo = lemmaRaw.modelInfo();
                assertEquals("en", stemInfo.language());
                assertEquals("stem", stemInfo.mode());
                assertEquals(p.size(), stemInfo.size());
                assertEquals(p.variant(), stemInfo.variant());
                assertEquals("en", lemmaInfo.language());
                assertEquals("lemma", lemmaInfo.mode());

                for (String token : Arrays.asList("run", "running", "went", "RUNNING", "")) {
                    assertCharParity(stemmer, token);
                    assertCharParity(lemmaRaw, token);
                }
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> EnglishModels.find(Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> EnglishModels.find(Mode.LEMMA, p));
            }
        }
        assertEquals(declaredOrder, new ArrayList<Profile>(supported));
    }

    @Test
    void nullArgumentsThrowIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> EnglishModels.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> EnglishModels.find(Mode.STEM, null));
        assertThrows(IllegalArgumentException.class, () -> EnglishModels.stemmer(null));
        assertThrows(IllegalArgumentException.class, () -> EnglishModels.lemmatizer(null));

        EnglishLanguageModelProvider provider = new EnglishLanguageModelProvider();
        assertThrows(
                IllegalArgumentException.class,
                () -> provider.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> provider.find(Mode.LEMMA, null));
    }

    private static void assertCharParity(Stemmer model, String token) {
        String expected = model.stem(token);
        char[] src = token.toCharArray();
        char[] dst = new char[src.length + model.maxExpansion() + 8];
        int len = model.stem(src, 0, src.length, dst, 0);
        if (token.equals(expected)) {
            assertEquals(Stemmer.UNCHANGED, len);
        } else {
            assertEquals(expected, new String(dst, 0, len));
        }
    }
}
