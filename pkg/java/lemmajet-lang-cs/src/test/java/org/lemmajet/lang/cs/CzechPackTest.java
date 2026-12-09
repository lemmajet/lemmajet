/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.cs;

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
 * Contract and {@link ServiceLoader} verification for the {@code lemmajet-lang-cs} pack.
 */
final class CzechPackTest {

    @Test
    void serviceLoaderDiscoversCzechProvider() {
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(
                        LanguageModelProvider.class, CzechPackTest.class.getClassLoader());
        List<LanguageModelProvider> discovered = new ArrayList<LanguageModelProvider>();
        for (LanguageModelProvider provider : loader) {
            if (provider.language() == Language.CS) {
                discovered.add(provider);
            }
        }
        assertEquals(1, discovered.size());
        LanguageModelProvider provider = discovered.get(0);
        assertTrue(provider instanceof CzechLanguageModelProvider);
        assertSame(Language.CS, provider.language());
        assertEquals(CzechModels.supportedProfiles(), provider.supportedProfiles());
        assertSame(CzechModels.stemmer(), provider.find(Mode.STEM, Profile.DEFAULT));
        assertSame(CzechModels.lemmatizer(), provider.find(Mode.LEMMA, Profile.DEFAULT));
    }

    @Test
    void staticFacadeReturnsLazySingletonsAndMatchesDefaultOutputs() {
        Stemmer defaultStemmer = CzechModels.stemmer();
        Lemmatizer defaultLemmatizer = CzechModels.lemmatizer();
        assertSame(CzechMdBalancedStemmer.mdBalanced(), defaultStemmer);
        assertSame(CzechMdBalancedLemmatizer.mdBalanced(), defaultLemmatizer);
        assertSame(defaultStemmer, CzechModels.mdBalancedStemmer());
        assertSame(defaultLemmatizer, CzechModels.mdBalancedLemmatizer());
        assertSame(defaultStemmer, CzechModels.stemmer(Profile.MD_BALANCED));
        assertSame(defaultLemmatizer, CzechModels.lemmatizer(Profile.MD_BALANCED));

        assertEquals("strom", defaultStemmer.stem("stromech"));
        assertEquals("strom", defaultLemmatizer.lemmatize("stromech"));
        assertEquals("člověk", defaultLemmatizer.lemmatize("lidé"));
    }

    @Test
    void supportedProfilesOrderingAndAllProfileBounds() {
        Set<Profile> supported = CzechModels.supportedProfiles();
        assertFalse(supported.isEmpty());
        assertTrue(supported.contains(Profile.DEFAULT));
        assertThrows(
                UnsupportedOperationException.class, () -> supported.add(Profile.XL_BALANCED));

        List<Profile> declaredOrder = new ArrayList<Profile>();
        for (Profile p : Profile.values()) {
            if (supported.contains(p)) {
                declaredOrder.add(p);
                Stemmer stemmer = CzechModels.find(Mode.STEM, p);
                Stemmer lemmaRaw = CzechModels.find(Mode.LEMMA, p);
                assertNotNull(stemmer);
                assertTrue(lemmaRaw instanceof Lemmatizer);
                assertSame(stemmer, CzechModels.stemmer(p));
                assertSame(lemmaRaw, CzechModels.lemmatizer(p));

                ModelInfo stemInfo = stemmer.modelInfo();
                ModelInfo lemmaInfo = lemmaRaw.modelInfo();
                assertEquals("cs", stemInfo.language());
                assertEquals("stem", stemInfo.mode());
                assertEquals(p.size(), stemInfo.size());
                assertEquals(p.variant(), stemInfo.variant());
                assertEquals("cs", lemmaInfo.language());
                assertEquals("lemma", lemmaInfo.mode());

                assertEquals("strom", stemmer.stem("stromech"));
                assertEquals("strom", ((Lemmatizer) lemmaRaw).lemmatize("stromech"));

                for (String token :
                        Arrays.asList("strom", "stromech", "lidé", "STROMECH", "")) {
                    assertCharParity(stemmer, token);
                    assertCharParity(lemmaRaw, token);
                }
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> CzechModels.find(Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> CzechModels.find(Mode.LEMMA, p));
            }
        }
        assertEquals(declaredOrder, new ArrayList<Profile>(supported));
    }

    @Test
    void nullArgumentsThrowIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> CzechModels.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> CzechModels.find(Mode.STEM, null));
        assertThrows(IllegalArgumentException.class, () -> CzechModels.stemmer(null));
        assertThrows(IllegalArgumentException.class, () -> CzechModels.lemmatizer(null));

        CzechLanguageModelProvider provider = new CzechLanguageModelProvider();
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
