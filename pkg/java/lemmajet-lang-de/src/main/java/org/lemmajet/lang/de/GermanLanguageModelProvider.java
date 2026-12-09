/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.de;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * {@link LanguageModelProvider} SPI implementation for German ({@code de}) LemmaJet models.
 */
public final class GermanLanguageModelProvider implements LanguageModelProvider {

    /** Public no-argument constructor required by {@link java.util.ServiceLoader}. */
    public GermanLanguageModelProvider() {}

    @Override
    public Language language() {
        return Language.DE;
    }

    @Override
    public Set<Profile> supportedProfiles() {
        return GermanModels.supportedProfiles();
    }

    @Override
    public Stemmer find(Mode mode, Profile profile) {
        return GermanModels.find(mode, profile);
    }
}
