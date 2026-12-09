/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lucene;

import java.io.IOException;
import java.util.Objects;
import org.apache.lucene.analysis.TokenFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.KeywordAttribute;
import org.lemmajet.Stemmer;

/**
 * Apache Lucene {@link TokenFilter} backed by a stateless, thread-safe LemmaJet {@link Stemmer}.
 *
 * <p>Mutates {@link CharTermAttribute#buffer()} directly in place with zero per-filter scratch
 * allocation via {@link Stemmer#stemInPlace(char[], int, int)} (or
 * {@link Stemmer#stemLowerInPlace(char[], int, int)} when {@code assumeLowercased} is {@code true}),
 * resizing via {@link CharTermAttribute#resizeBuffer(int)} only when the output exceeds the current
 * buffer capacity, skipping modification when {@link Stemmer#UNCHANGED} ({@code -1}) is returned,
 * and leaving tokens untouched when {@link KeywordAttribute#isKeyword()} is {@code true}.
 */
public final class LemmaJetFilter extends TokenFilter {

    private final Stemmer stemmer;
    private final CharTermAttribute termAtt = addAttribute(CharTermAttribute.class);
    private final KeywordAttribute keywordAtt = addAttribute(KeywordAttribute.class);
    private final boolean assumeLowercased;

    /**
     * Create a filter that performs locale-independent ({@code Locale.ROOT}) case folding internally.
     *
     * @param input upstream token stream
     * @param stemmer compiled LemmaJet stemmer or lemmatizer
     */
    public LemmaJetFilter(TokenStream input, Stemmer stemmer) {
        this(input, stemmer, false);
    }

    /**
     * Create a filter with optional pre-lowercased fast-path control.
     *
     * @param input upstream token stream
     * @param stemmer compiled LemmaJet stemmer or lemmatizer
     * @param assumeLowercased {@code true} when an upstream filter (such as {@code LowerCaseFilter})
     *     has already lowercased every token
     */
    public LemmaJetFilter(TokenStream input, Stemmer stemmer, boolean assumeLowercased) {
        super(input);
        this.stemmer = Objects.requireNonNull(stemmer, "stemmer");
        this.assumeLowercased = assumeLowercased;
    }

    @Override
    public boolean incrementToken() throws IOException {
        if (!input.incrementToken()) {
            return false;
        }
        if (!keywordAtt.isKeyword()) {
            int len = termAtt.length();
            char[] buf = termAtt.buffer();
            int res =
                    assumeLowercased
                            ? stemmer.stemLowerInPlace(buf, 0, len)
                            : stemmer.stemInPlace(buf, 0, len);
            if (res >= 0) {
                termAtt.setLength(res);
            } else if (res < Stemmer.UNCHANGED) {
                // Defensive resize-and-retry if output length exceeded CharTermAttribute capacity
                int req = Stemmer.requiredLength(res);
                buf = termAtt.resizeBuffer(req);
                int retry =
                        assumeLowercased
                                ? stemmer.stemLowerInPlace(buf, 0, len)
                                : stemmer.stemInPlace(buf, 0, len);
                if (retry >= 0) {
                    termAtt.setLength(retry);
                }
            }
            // res == Stemmer.UNCHANGED (-1): zero copy, CharTermAttribute left untouched
        }
        return true;
    }
}
