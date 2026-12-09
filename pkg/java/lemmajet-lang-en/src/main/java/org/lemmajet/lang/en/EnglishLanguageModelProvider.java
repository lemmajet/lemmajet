/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.en;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * {@link LanguageModelProvider} SPI implementation for English ({@code en}) LemmaJet models.
 */
public final class EnglishLanguageModelProvider implements LanguageModelProvider {

    /** Public no-argument constructor required by {@link java.util.ServiceLoader}. */
    public EnglishLanguageModelProvider() {}

    @Override
    public Language language() {
        return Language.EN;
    }

    @Override
    public Set<Profile> supportedProfiles() {
        return EnglishModels.supportedProfiles();
    }

    @Override
    public Stemmer find(Mode mode, Profile profile) {
        return EnglishModels.find(mode, profile);
    }
}
