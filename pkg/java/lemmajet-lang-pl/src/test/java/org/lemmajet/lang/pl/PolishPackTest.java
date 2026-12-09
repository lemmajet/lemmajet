/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.pl;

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
 * Contract and {@link ServiceLoader} verification for the {@code lemmajet-lang-pl} pack.
 */
final class PolishPackTest {

    @Test
    void serviceLoaderDiscoversPolishProvider() {
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(
                        LanguageModelProvider.class, PolishPackTest.class.getClassLoader());
        List<LanguageModelProvider> discovered = new ArrayList<LanguageModelProvider>();
        for (LanguageModelProvider provider : loader) {
            if (provider.language() == Language.PL) {
                discovered.add(provider);
            }
        }
        assertEquals(1, discovered.size());
        LanguageModelProvider provider = discovered.get(0);
        assertTrue(provider instanceof PolishLanguageModelProvider);
        assertSame(Language.PL, provider.language());
        assertEquals(PolishModels.supportedProfiles(), provider.supportedProfiles());
        assertSame(PolishModels.stemmer(), provider.find(Mode.STEM, Profile.DEFAULT));
        assertSame(PolishModels.lemmatizer(), provider.find(Mode.LEMMA, Profile.DEFAULT));
    }

    @Test
    void staticFacadeReturnsLazySingletonsAndMatchesDefaultOutputs() {
        Stemmer defaultStemmer = PolishModels.stemmer();
        Lemmatizer defaultLemmatizer = PolishModels.lemmatizer();
        assertSame(PolishMdBalancedStemmer.mdBalanced(), defaultStemmer);
        assertSame(PolishMdBalancedLemmatizer.mdBalanced(), defaultLemmatizer);
        assertSame(defaultStemmer, PolishModels.mdBalancedStemmer());
        assertSame(defaultLemmatizer, PolishModels.mdBalancedLemmatizer());
        assertSame(defaultStemmer, PolishModels.stemmer(Profile.MD_BALANCED));
        assertSame(defaultLemmatizer, PolishModels.lemmatizer(Profile.MD_BALANCED));

        assertEquals("dom", defaultStemmer.stem("domami"));
        assertEquals("dom", defaultLemmatizer.lemmatize("domami"));
        assertEquals("człowiek", defaultLemmatizer.lemmatize("ludzie"));
    }

    @Test
    void supportedProfilesOrderingAndAllProfileBounds() {
        Set<Profile> supported = PolishModels.supportedProfiles();
        assertFalse(supported.isEmpty());
        assertTrue(supported.contains(Profile.DEFAULT));
        assertThrows(
                UnsupportedOperationException.class, () -> supported.add(Profile.XL_BALANCED));

        List<Profile> declaredOrder = new ArrayList<Profile>();
        for (Profile p : Profile.values()) {
            if (supported.contains(p)) {
                declaredOrder.add(p);
                Stemmer stemmer = PolishModels.find(Mode.STEM, p);
                Stemmer lemmaRaw = PolishModels.find(Mode.LEMMA, p);
                assertNotNull(stemmer);
                assertTrue(lemmaRaw instanceof Lemmatizer);
                assertSame(stemmer, PolishModels.stemmer(p));
                assertSame(lemmaRaw, PolishModels.lemmatizer(p));

                ModelInfo stemInfo = stemmer.modelInfo();
                ModelInfo lemmaInfo = lemmaRaw.modelInfo();
                assertEquals("pl", stemInfo.language());
                assertEquals("stem", stemInfo.mode());
                assertEquals(p.size(), stemInfo.size());
                assertEquals(p.variant(), stemInfo.variant());
                assertEquals("pl", lemmaInfo.language());
                assertEquals("lemma", lemmaInfo.mode());

                assertEquals("dom", stemmer.stem("domami"));
                assertEquals("dom", ((Lemmatizer) lemmaRaw).lemmatize("domami"));

                for (String token : Arrays.asList("dom", "domami", "ludzie", "DOMAMI", "")) {
                    assertCharParity(stemmer, token);
                    assertCharParity(lemmaRaw, token);
                }
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> PolishModels.find(Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> PolishModels.find(Mode.LEMMA, p));
            }
        }
        assertEquals(declaredOrder, new ArrayList<Profile>(supported));
    }

    @Test
    void nullArgumentsThrowIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PolishModels.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> PolishModels.find(Mode.STEM, null));
        assertThrows(IllegalArgumentException.class, () -> PolishModels.stemmer(null));
        assertThrows(IllegalArgumentException.class, () -> PolishModels.lemmatizer(null));

        PolishLanguageModelProvider provider = new PolishLanguageModelProvider();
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
