/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.es;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * {@link LanguageModelProvider} SPI implementation for Spanish ({@code es}) LemmaJet models.
 */
public final class SpanishLanguageModelProvider implements LanguageModelProvider {

    /** Public no-argument constructor required by {@link java.util.ServiceLoader}. */
    public SpanishLanguageModelProvider() {}

    @Override
    public Language language() {
        return Language.ES;
    }

    @Override
    public Set<Profile> supportedProfiles() {
        return SpanishModels.supportedProfiles();
    }

    @Override
    public Stemmer find(Mode mode, Profile profile) {
        return SpanishModels.find(mode, profile);
    }
}
