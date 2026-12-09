/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.all;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.lemmajet.Language;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.models.LemmaJetModels;

final class LangAllTest {

    @Test
    void bundlesAllTier1Languages() {
        assertEquals(EnumSet.allOf(Language.class), LemmaJetLangAll.bundledLanguages());
        assertEquals(
                Arrays.asList("pl", "en", "de", "es", "fr", "cs"),
                LemmaJetModels.supportedLanguages());
    }

    @Test
    void resolvesStemmerAndLemmatizerForEveryTier1Language() {
        for (Language lang : Language.values()) {
            assertTrue(LemmaJetModels.isSupportedLanguage(lang));
            assertTrue(LemmaJetModels.supportedProfiles(lang).contains(Profile.DEFAULT));

            Stemmer stemmer = LemmaJetModels.stemmer(lang);
            assertNotNull(stemmer);
            assertEquals(lang.isoCode(), stemmer.modelInfo().language());

            Lemmatizer lemmatizer = LemmaJetModels.lemmatizer(lang);
            assertNotNull(lemmatizer);
            assertEquals(lang.isoCode(), lemmatizer.modelInfo().language());
        }
    }
}
