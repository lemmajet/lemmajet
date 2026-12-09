/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.all;

import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.models.LemmaJetModels;

/**
 * Convenience aggregator facade for {@code org.lemmajet:lemmajet-lang-all}.
 *
 * <p>Adding {@code org.lemmajet:lemmajet-lang-all} transitively provides {@code lemmajet-core},
 * {@code lemmajet-models}, and all six Tier-1 LemmaJet language packs ({@code pl}, {@code en},
 * {@code de}, {@code es}, {@code fr}, {@code cs}).
 */
public final class LemmaJetLangAll {

    private LemmaJetLangAll() {}

    /**
     * Return the immutable set of {@link Language} packs discovered via {@link LemmaJetModels}.
     *
     * @return unmodifiable set of bundled {@link Language} enum constants in declaration order
     */
    public static Set<Language> bundledLanguages() {
        return LemmaJetModels.supportedLanguageEnums();
    }
}
