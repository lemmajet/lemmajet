/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.es;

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
 * Contract and {@link ServiceLoader} verification for the {@code lemmajet-lang-es} pack.
 */
final class SpanishPackTest {

    @Test
    void serviceLoaderDiscoversSpanishProvider() {
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(
                        LanguageModelProvider.class, SpanishPackTest.class.getClassLoader());
        List<LanguageModelProvider> discovered = new ArrayList<LanguageModelProvider>();
        for (LanguageModelProvider provider : loader) {
            if (provider.language() == Language.ES) {
                discovered.add(provider);
            }
        }
        assertEquals(1, discovered.size());
        LanguageModelProvider provider = discovered.get(0);
        assertTrue(provider instanceof SpanishLanguageModelProvider);
        assertSame(Language.ES, provider.language());
        assertEquals(SpanishModels.supportedProfiles(), provider.supportedProfiles());
        assertSame(SpanishModels.stemmer(), provider.find(Mode.STEM, Profile.DEFAULT));
        assertSame(SpanishModels.lemmatizer(), provider.find(Mode.LEMMA, Profile.DEFAULT));
    }

    @Test
    void staticFacadeReturnsLazySingletonsAndMatchesDefaultOutputs() {
        Stemmer defaultStemmer = SpanishModels.stemmer();
        Lemmatizer defaultLemmatizer = SpanishModels.lemmatizer();
        assertSame(SpanishMdBalancedStemmer.mdBalanced(), defaultStemmer);
        assertSame(SpanishMdBalancedLemmatizer.mdBalanced(), defaultLemmatizer);
        assertSame(defaultStemmer, SpanishModels.mdBalancedStemmer());
        assertSame(defaultLemmatizer, SpanishModels.mdBalancedLemmatizer());
        assertSame(defaultStemmer, SpanishModels.stemmer(Profile.MD_BALANCED));
        assertSame(defaultLemmatizer, SpanishModels.lemmatizer(Profile.MD_BALANCED));

        assertEquals("niño", defaultStemmer.stem("niños"));
        assertEquals("niño", defaultLemmatizer.lemmatize("niños"));
        assertEquals("ser", defaultLemmatizer.lemmatize("somos"));
        assertEquals("bueno", defaultLemmatizer.lemmatize("mejor"));
    }

    @Test
    void supportedProfilesOrderingAndAllProfileBounds() {
        Set<Profile> supported = SpanishModels.supportedProfiles();
        assertFalse(supported.isEmpty());
        assertTrue(supported.contains(Profile.DEFAULT));
        assertThrows(
                UnsupportedOperationException.class, () -> supported.add(Profile.XL_BALANCED));

        List<Profile> declaredOrder = new ArrayList<Profile>();
        for (Profile p : Profile.values()) {
            if (supported.contains(p)) {
                declaredOrder.add(p);
                Stemmer stemmer = SpanishModels.find(Mode.STEM, p);
                Stemmer lemmaRaw = SpanishModels.find(Mode.LEMMA, p);
                assertNotNull(stemmer);
                assertTrue(lemmaRaw instanceof Lemmatizer);
                assertSame(stemmer, SpanishModels.stemmer(p));
                assertSame(lemmaRaw, SpanishModels.lemmatizer(p));

                ModelInfo stemInfo = stemmer.modelInfo();
                ModelInfo lemmaInfo = lemmaRaw.modelInfo();
                assertEquals("es", stemInfo.language());
                assertEquals("stem", stemInfo.mode());
                assertEquals(p.size(), stemInfo.size());
                assertEquals(p.variant(), stemInfo.variant());
                assertEquals("es", lemmaInfo.language());
                assertEquals("lemma", lemmaInfo.mode());

                for (String token : Arrays.asList("casa", "niños", "ciudades", "CIUDADES", "")) {
                    assertCharParity(stemmer, token);
                    assertCharParity(lemmaRaw, token);
                }
            } else {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> SpanishModels.find(Mode.STEM, p));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> SpanishModels.find(Mode.LEMMA, p));
            }
        }
        assertEquals(declaredOrder, new ArrayList<Profile>(supported));
    }

    @Test
    void nullArgumentsThrowIllegalArgumentException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SpanishModels.find(null, Profile.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> SpanishModels.find(Mode.STEM, null));
        assertThrows(IllegalArgumentException.class, () -> SpanishModels.stemmer(null));
        assertThrows(IllegalArgumentException.class, () -> SpanishModels.lemmatizer(null));

        SpanishLanguageModelProvider provider = new SpanishLanguageModelProvider();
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
