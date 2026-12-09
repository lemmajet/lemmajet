/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.fr;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * {@link LanguageModelProvider} SPI implementation for French ({@code fr}) LemmaJet models.
 */
public final class FrenchLanguageModelProvider implements LanguageModelProvider {

    /** Public no-argument constructor required by {@link java.util.ServiceLoader}. */
    public FrenchLanguageModelProvider() {}

    @Override
    public Language language() {
        return Language.FR;
    }

    @Override
    public Set<Profile> supportedProfiles() {
        return FrenchModels.supportedProfiles();
    }

    @Override
    public Stemmer find(Mode mode, Profile profile) {
        return FrenchModels.find(mode, profile);
    }
}
