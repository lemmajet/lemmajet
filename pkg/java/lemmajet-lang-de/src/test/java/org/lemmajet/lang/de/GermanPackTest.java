/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.de;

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
 * Contract and {@link ServiceLoader} verification for the {@code lemmajet-lang-de} pack.
 */
final class GermanPackTest {

    @Test
    void serviceLoaderDiscoversGermanProvider() {
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(
                        LanguageModelProvider.class, GermanPackTest.class.getClassLoader());
        List<LanguageModelProvider> discovered = new ArrayList<LanguageModelProvider>();
        for (LanguageModelProvider provider : loader) {
            if (provider.language() == Language.DE) {
                discovered.add(provider);
            }
        }
        assertEquals(1, discovered.size());
        LanguageModelProvider provider = discovered.get(0);
        assertTrue(provider instanceof GermanLanguageModelProvider);
        assertSame(Language.DE, provider.language());
        assertEquals(GermanModels.supportedProfiles(), provider.supportedProfiles());
        assertSame(GermanModels.stemmer(), provider.find(Mode.STEM, Profile.DEFAULT));
        assertSame(GermanModels.lemmatizer(), provider.find(Mode.LEMMA, Profile.DEFAULT));
    }

    @Test
    void staticFacadeReturnsLazySingletonsAndMatchesDefaultOutputs() {
        Stemmer defaultStemmer = GermanModels.stemmer();
        Lemmatizer defaultLemmatizer = GermanModels.lemmatizer();
        assertSame(GermanMdBalancedStemmer.mdBalanced(), defaultStemmer);
        assertSame(GermanMdBalancedLemmatizer.mdBalanced(), defaultLemmatizer);
        assertSame(defaultStemmer, GermanModels.mdBalancedStemmer());
        assertSame(defaultLemmatizer, GermanModels.mdBalancedLemmatizer());
        assertSame(defaultStemmer, GermanModels.stemmer(Profile.MD_BALANCED));
        assertSame(defaultLemmatizer, GermanModels.lemmatizer(Profile.MD_BALANCED));

        assertEquals("haus", defaultStemmer.stem("häuser"));
        assertEquals("haus", defaultLemmatizer.lemmatize("häuser"));
        assertEquals("gehen", defaultLemmatizer.lemmatize("ging"));
    }

    @Test
    void supportedProfilesOrderingAndAllProfileBounds() {
        Set<Profile> supported = GermanModels.supportedProfiles();
        assertFalse(supported.isEmpty());
        assertTrue(supported.contains(Profile.DEFAULT));
        assertThrows(
                UnsupportedOperationException.class, () -> supported.add(Profile.XL_BALANCED));

        List<Profile> declaredOrder = new ArrayList<Profile>();
        for (Profile p : Profile.values()) {
            if (supported.contains(p)) {
                declaredOrder.add(p);
                Stemmer stemmer = GermanModels.find(Mode.STEM, p);
                Stemmer lemmaRaw = GermanModels.find(Mode.LEMMA, p);
                assertNotNull(stemmer);
                assertTrue(lemmaRaw instanceof Lemmatizer);
                assertSame(stemmer, GermanModels.stemmer(p));
                assertSame(lemmaRaw, GermanModels.lemmatizer(p));

                ModelInfo stemInfo = stemmer.modelInfo();
                ModelInfo lemmaInfo = lemmaRaw.modelInfo();
                assertEquals("de", stemInfo.language());
                assertEquals("stem", stemInfo.mode());
                assertEquals(p.size(), stemInfo.size());
                assertEquals(p.variant(), stemInfo.variant());
                assertEquals("de", lemmaInfo.language());
                assertEquals("lemma", lemmaInfo.mode());

                for (String token : Arrays.asList("haus", "häuser", "blumen", "HÄUSER", "")) {
                    assertCharParity(stemmer, token);
                    assertCharParity(lemmaRaw, token);
                }
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> GermanModels.find(Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> GermanModels.find(Mode.LEMMA, p));
            }
        }
        assertEquals(declaredOrder, new ArrayList<Profile>(supported));
    }

    @Test
    void nullArgumentsThrowIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> GermanModels.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> GermanModels.find(Mode.STEM, null));
        assertThrows(IllegalArgumentException.class, () -> GermanModels.stemmer(null));
        assertThrows(IllegalArgumentException.class, () -> GermanModels.lemmatizer(null));

        GermanLanguageModelProvider provider = new GermanLanguageModelProvider();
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
