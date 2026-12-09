/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.spi;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;

/**
 * Service Provider Interface (SPI) implemented by per-language LemmaJet model packs
 * ({@code org.lemmajet:lemmajet-lang-*}) and discovered via {@link java.util.ServiceLoader}.
 *
 * <p>Implementations must provide a public no-argument constructor, must not rely on arbitrary
 * reflection or {@link Thread#getContextClassLoader()}, and should lazily initialize per-profile
 * model tables only when requested via {@link #find(Mode, Profile)}.
 */
public interface LanguageModelProvider {

    /**
     * Return the Tier-1 language served by this provider.
     *
     * @return non-null {@link Language} constant
     */
    Language language();

    /**
     * Return the immutable set of {@link Profile}s bundled in this language pack, preserving
     * {@link Profile} declaration order.
     *
     * @return unmodifiable set of supported profiles
     */
    Set<Profile> supportedProfiles();

    /**
     * Resolve a compiled {@link Stemmer} (or {@link org.lemmajet.Lemmatizer} when
     * {@code mode == Mode.LEMMA}) for the given mode and profile.
     *
     * @param mode inference mode ({@link Mode#STEM} or {@link Mode#LEMMA})
     * @param profile model size/variant profile
     * @return lazily initialized, thread-safe model singleton
     * @throws IllegalArgumentException if {@code mode} or {@code profile} is {@code null} or not
     *     bundled in this pack
     */
    Stemmer find(Mode mode, Profile profile);
}
