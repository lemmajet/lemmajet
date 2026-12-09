/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import java.util.List;

/**
 * Stateless, thread-safe contract for compiled LemmaJet lemmatizers.
 *
 * <p>Extends {@link Stemmer} so every {@code Lemmatizer} can be used drop-in wherever a
 * {@link Stemmer} is expected, while providing idiomatic {@code lemmatize*} aliases.
 */
public interface Lemmatizer extends Stemmer {

    /**
     * Lemmatize a single word (delegates to {@link #stem(String)}).
     *
     * @param word input token, or {@code null}
     * @return canonical lemma, {@code null} if {@code word == null}, or the exact original
     *     {@code word} reference ({@code ==}) when unchanged
     */
    default String lemmatize(String word) {
        return stem(word);
    }

    /**
     * Zero-allocation lemmatization into a caller-provided UTF-16 {@code char[]} slice.
     *
     * @param src source buffer
     * @param srcOffset start offset in {@code src}
     * @param srcLen number of UTF-16 {@code char} units to read from {@code src}
     * @param dst destination buffer
     * @param dstOffset write start offset in {@code dst}
     * @return {@link Stemmer#UNCHANGED} ({@code -1}), {@code ~requiredLen} ({@code < -1}), or
     *     {@code >= 0} written length
     */
    default int lemmatize(char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
        return stem(src, srcOffset, srcLen, dst, dstOffset);
    }

    /**
     * Fast-path lemmatization for an already-lowercased UTF-16 {@code char[]} slice.
     *
     * @param src already-lowercased source buffer
     * @param srcOffset start offset in {@code src}
     * @param srcLen number of UTF-16 {@code char} units to read from {@code src}
     * @param dst destination buffer
     * @param dstOffset write start offset in {@code dst}
     * @return {@link Stemmer#UNCHANGED}, {@code ~requiredLen}, or {@code >= 0} written length
     */
    default int lemmatizeLower(char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
        return stemLower(src, srcOffset, srcLen, dst, dstOffset);
    }

    /**
     * Zero-allocation in-place lemmatization directly within a caller-provided UTF-16
     * {@code char[]} slice.
     *
     * @param buf source and destination buffer
     * @param offset start offset in {@code buf}
     * @param len number of UTF-16 {@code char} units to read from {@code buf}
     * @return {@link Stemmer#UNCHANGED} ({@code -1}), {@code ~requiredLen} ({@code < -1}), or
     *     {@code >= 0} written length
     */
    default int lemmatizeInPlace(char[] buf, int offset, int len) {
        return stemInPlace(buf, offset, len);
    }

    /**
     * Fast-path zero-allocation in-place lemmatization for an already-lowercased UTF-16
     * {@code char[]} slice.
     *
     * @param buf already-lowercased source and destination buffer
     * @param offset start offset in {@code buf}
     * @param len number of UTF-16 {@code char} units to read from {@code buf}
     * @return {@link Stemmer#UNCHANGED} ({@code -1}), {@code ~requiredLen} ({@code < -1}), or
     *     {@code >= 0} written length
     */
    default int lemmatizeLowerInPlace(char[] buf, int offset, int len) {
        return stemLowerInPlace(buf, offset, len);
    }

    /**
     * Alias for {@link #lemmatize(String)}.
     *
     * @param word input token, or {@code null}
     * @return lemmatized result
     */
    default String lemmatizeWord(String word) {
        return stem(word);
    }

    /**
     * Lemmatize a list of words in order.
     *
     * @param words input list (may be {@code null} or empty)
     * @return new list of lemmatized words
     */
    default List<String> lemmatizeWords(List<String> words) {
        return stemWords(words);
    }

    /**
     * Lemmatize an array of words in order.
     *
     * @param words input array (may be {@code null} or empty)
     * @return new array of lemmatized words
     */
    default String[] lemmatizeWords(String[] words) {
        return stemWords(words);
    }
}
