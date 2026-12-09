/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lucene;

import java.util.Map;
import org.apache.lucene.analysis.TokenFilterFactory;
import org.apache.lucene.analysis.TokenStream;
import org.lemmajet.Stemmer;
import org.lemmajet.models.LemmaJetModels;

/**
 * Apache Lucene 9.x / Solr 9 {@link TokenFilterFactory} SPI provider for LemmaJet ({@value #NAME}).
 *
 * <p>Supported configuration parameters:
 * <ul>
 *   <li>{@code language} (required): ISO 639-1 code (e.g. {@code "pl"}) or English language name (case-insensitive via {@code Locale.ROOT})</li>
 *   <li>{@code mode} (optional, default {@code "lemma"}): {@code "stem"} or {@code "lemma"} (case-insensitive via {@code Locale.ROOT})</li>
 *   <li>{@code profile} (optional, default {@code "md_balanced"}): bundled model profile (case-insensitive, accepts {@code '_'} or {@code '-'})</li>
 *   <li>{@code assumeLowercased} (optional, default {@code "false"}): use {@code stemLower} fast path</li>
 * </ul>
 *
 * <p>Uses zero reflection, zero JNI, and zero arbitrary I/O so it runs cleanly inside
 * Elasticsearch/OpenSearch {@code plugin-security.policy} sandboxes.
 */
public class LemmaJetFilterFactory extends TokenFilterFactory {

    /** SPI name registered via {@code META-INF/services/org.apache.lucene.analysis.TokenFilterFactory}. */
    public static final String NAME = "lemmajet";

    private final Stemmer stemmer;
    private final boolean assumeLowercased;

    /** Default constructor required by Lucene {@code AnalysisSPILoader}; throws as mandated by SPI. */
    public LemmaJetFilterFactory() {
        throw defaultCtorException();
    }

    /**
     * Construct a {@code LemmaJetFilterFactory} from Lucene/Solr analyzer arguments.
     *
     * @param args configuration map ({@code language}, {@code mode}, {@code profile}, {@code assumeLowercased})
     * @throws IllegalArgumentException if required parameters are missing, values are unsupported, or unknown parameters are supplied
     */
    public LemmaJetFilterFactory(Map<String, String> args) {
        super(args);
        String language = require(args, "language");
        String mode = get(args, "mode", "lemma");
        String profile = get(args, "profile", "md_balanced");
        boolean lower = getBoolean(args, "assumeLowercased", false);
        if (!args.isEmpty()) {
            throw new IllegalArgumentException("Unknown parameters: " + args);
        }
        this.stemmer = LemmaJetModels.find(language, mode, profile);
        this.assumeLowercased = lower;
    }

    @Override
    public TokenStream create(TokenStream input) {
        return new LemmaJetFilter(input, stemmer, assumeLowercased);
    }
}
