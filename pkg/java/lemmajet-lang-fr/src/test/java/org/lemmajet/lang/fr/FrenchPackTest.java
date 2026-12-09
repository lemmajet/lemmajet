/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.fr;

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
 * Contract and {@link ServiceLoader} verification for the {@code lemmajet-lang-fr} pack.
 */
final class FrenchPackTest {

    @Test
    void serviceLoaderDiscoversFrenchProvider() {
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(
                        LanguageModelProvider.class, FrenchPackTest.class.getClassLoader());
        List<LanguageModelProvider> discovered = new ArrayList<LanguageModelProvider>();
        for (LanguageModelProvider provider : loader) {
            if (provider.language() == Language.FR) {
                discovered.add(provider);
            }
        }
        assertEquals(1, discovered.size());
        LanguageModelProvider provider = discovered.get(0);
        assertTrue(provider instanceof FrenchLanguageModelProvider);
        assertSame(Language.FR, provider.language());
        assertEquals(FrenchModels.supportedProfiles(), provider.supportedProfiles());
        assertSame(FrenchModels.stemmer(), provider.find(Mode.STEM, Profile.DEFAULT));
        assertSame(FrenchModels.lemmatizer(), provider.find(Mode.LEMMA, Profile.DEFAULT));
    }

    @Test
    void staticFacadeReturnsLazySingletonsAndMatchesDefaultOutputs() {
        Stemmer defaultStemmer = FrenchModels.stemmer();
        Lemmatizer defaultLemmatizer = FrenchModels.lemmatizer();
        assertSame(FrenchMdBalancedStemmer.mdBalanced(), defaultStemmer);
        assertSame(FrenchMdBalancedLemmatizer.mdBalanced(), defaultLemmatizer);
        assertSame(defaultStemmer, FrenchModels.mdBalancedStemmer());
        assertSame(defaultLemmatizer, FrenchModels.mdBalancedLemmatizer());
        assertSame(defaultStemmer, FrenchModels.stemmer(Profile.MD_BALANCED));
        assertSame(defaultLemmatizer, FrenchModels.lemmatizer(Profile.MD_BALANCED));

        assertEquals("chat", defaultStemmer.stem("chats"));
        assertEquals("chat", defaultLemmatizer.lemmatize("chats"));
        assertEquals("finir", defaultLemmatizer.lemmatize("finissant"));
        assertEquals("être", defaultLemmatizer.lemmatize("sommes"));
    }

    @Test
    void supportedProfilesOrderingAndAllProfileBounds() {
        Set<Profile> supported = FrenchModels.supportedProfiles();
        assertFalse(supported.isEmpty());
        assertTrue(supported.contains(Profile.DEFAULT));
        assertThrows(
                UnsupportedOperationException.class, () -> supported.add(Profile.XL_BALANCED));

        List<Profile> declaredOrder = new ArrayList<Profile>();
        for (Profile p : Profile.values()) {
            if (supported.contains(p)) {
                declaredOrder.add(p);
                Stemmer stemmer = FrenchModels.find(Mode.STEM, p);
                Stemmer lemmaRaw = FrenchModels.find(Mode.LEMMA, p);
                assertNotNull(stemmer);
                assertTrue(lemmaRaw instanceof Lemmatizer);
                assertSame(stemmer, FrenchModels.stemmer(p));
                assertSame(lemmaRaw, FrenchModels.lemmatizer(p));

                ModelInfo stemInfo = stemmer.modelInfo();
                ModelInfo lemmaInfo = lemmaRaw.modelInfo();
                assertEquals("fr", stemInfo.language());
                assertEquals("stem", stemInfo.mode());
                assertEquals(p.size(), stemInfo.size());
                assertEquals(p.variant(), stemInfo.variant());
                assertEquals("fr", lemmaInfo.language());
                assertEquals("lemma", lemmaInfo.mode());

                assertEquals("chat", stemmer.stem("chats"));
                assertEquals("chat", ((Lemmatizer) lemmaRaw).lemmatize("chats"));

                for (String token : Arrays.asList("chat", "chats", "maisons", "MAISONS", "")) {
                    assertCharParity(stemmer, token);
                    assertCharParity(lemmaRaw, token);
                }
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> FrenchModels.find(Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> FrenchModels.find(Mode.LEMMA, p));
            }
        }
        assertEquals(declaredOrder, new ArrayList<Profile>(supported));
    }

    @Test
    void nullArgumentsThrowIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> FrenchModels.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> FrenchModels.find(Mode.STEM, null));
        assertThrows(IllegalArgumentException.class, () -> FrenchModels.stemmer(null));
        assertThrows(IllegalArgumentException.class, () -> FrenchModels.lemmatizer(null));

        FrenchLanguageModelProvider provider = new FrenchLanguageModelProvider();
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
