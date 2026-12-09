/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.cs;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * {@link LanguageModelProvider} SPI implementation for Czech ({@code cs}) LemmaJet models.
 */
public final class CzechLanguageModelProvider implements LanguageModelProvider {

    /** Public no-argument constructor required by {@link java.util.ServiceLoader}. */
    public CzechLanguageModelProvider() {}

    @Override
    public Language language() {
        return Language.CS;
    }

    @Override
    public Set<Profile> supportedProfiles() {
        return CzechModels.supportedProfiles();
    }

    @Override
    public Stemmer find(Mode mode, Profile profile) {
        return CzechModels.find(mode, profile);
    }
}
