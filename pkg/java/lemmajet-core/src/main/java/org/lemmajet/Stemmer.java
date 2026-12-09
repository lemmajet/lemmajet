/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stateless, thread-safe contract for compiled LemmaJet stemmers and lemmatizers.
 *
 * <p>Implementations expose two API tiers:
 * <ul>
 *   <li>Ergonomic {@link #stem(String)} returning the original {@code String} reference
 *       ({@code ==}) when the token is unchanged (case-for-case).</li>
 *   <li>Zero-allocation {@link #stem(char[], int, int, char[], int)} returning {@link #UNCHANGED}
 *       ({@code -1}) when unchanged, {@code ~requiredLen} ({@code -(requiredLen + 1)}) when the
 *       destination slice is too small, or {@code >= 0} output {@code char} length.</li>
 * </ul>
 */
public interface Stemmer {

    /**
     * Sentinel return value for {@link #stem(char[], int, int, char[], int)} indicating that the
     * input token is unchanged (including case) and {@code dst} was not modified.
     */
    int UNCHANGED = -1;

    /**
     * Decode the required destination {@code char} length from a negative buffer-too-small return
     * code ({@code code < UNCHANGED}).
     *
     * @param code negative return value {@code ~requiredLen} from {@link #stem(char[], int, int, char[], int)}
     * @return decoded required output length in UTF-16 {@code char} units ({@code ~code})
     */
    static int requiredLength(int code) {
        return ~code;
    }

    /**
     * Stem or lemmatize a single word.
     *
     * @param word input token, or {@code null}
     * @return normalized stem/lemma, {@code null} if {@code word == null}, or the exact original
     *     {@code word} reference ({@code ==}) when the token is unchanged (including case)
     */
    String stem(String word);

    /**
     * Zero-allocation stemming into a caller-provided UTF-16 {@code char[]} destination slice.
     *
     * <p>Performs locale-independent ({@code Locale.ROOT}) case folding internally.
     *
     * @param src source buffer
     * @param srcOffset start offset in {@code src}
     * @param srcLen number of UTF-16 {@code char} units to read from {@code src}
     * @param dst destination buffer (may be {@code null} only when {@code dstOffset == 0} to probe length)
     * @param dstOffset write start offset in {@code dst}
     * @return {@link #UNCHANGED} ({@code -1}) if unchanged or empty/invalid slice,
     *     {@code ~requiredLen} ({@code < -1}) if {@code dst} lacks capacity, or {@code >= 0} written length
     */
    int stem(char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset);

    /**
     * Fast-path stemming for an already-lowercased UTF-16 {@code char[]} slice.
     *
     * <p>Defaults to delegating to {@link #stem(char[], int, int, char[], int)}.
     *
     * @param src already-lowercased source buffer
     * @param srcOffset start offset in {@code src}
     * @param srcLen number of UTF-16 {@code char} units to read from {@code src}
     * @param dst destination buffer
     * @param dstOffset write start offset in {@code dst}
     * @return {@link #UNCHANGED}, {@code ~requiredLen}, or {@code >= 0} written length
     */
    default int stemLower(char[] src, int srcOffset, int srcLen, char[] dst, int dstOffset) {
        return stem(src, srcOffset, srcLen, dst, dstOffset);
    }

    /**
     * Zero-allocation in-place stemming directly within a caller-provided UTF-16 {@code char[]}
     * slice.
     *
     * <p>Performs locale-independent ({@code Locale.ROOT}) case folding internally. When the token
     * is unchanged (including case), {@code buf} is not modified and {@link #UNCHANGED}
     * ({@code -1}) is returned. When the stemmed output exceeds {@code buf.length - offset},
     * {@code buf} is not modified and {@code ~requiredLen} ({@code < -1}) is returned so the
     * caller can resize its buffer and retry.
     *
     * @param buf source and destination buffer
     * @param offset start offset in {@code buf}
     * @param len number of UTF-16 {@code char} units to read from {@code buf}
     * @return {@link #UNCHANGED} ({@code -1}) if unchanged or empty/invalid slice,
     *     {@code ~requiredLen} ({@code < -1}) if {@code buf.length - offset} lacks capacity, or
     *     {@code >= 0} written length
     */
    default int stemInPlace(char[] buf, int offset, int len) {
        if (buf == null || offset < 0 || len <= 0 || offset > buf.length - len) {
            return UNCHANGED;
        }
        char[] tmp = new char[len + Math.max(0, maxExpansion())];
        int res = stem(buf, offset, len, tmp, 0);
        if (res < UNCHANGED) {
            tmp = new char[requiredLength(res)];
            res = stem(buf, offset, len, tmp, 0);
        }
        if (res < 0) {
            return res;
        }
        if (res > buf.length - offset) {
            return ~res;
        }
        System.arraycopy(tmp, 0, buf, offset, res);
        return res;
    }

    /**
     * Fast-path zero-allocation in-place stemming for an already-lowercased UTF-16 {@code char[]}
     * slice.
     *
     * <p>Defaults to delegating to {@link #stemLower(char[], int, int, char[], int)}.
     *
     * @param buf already-lowercased source and destination buffer
     * @param offset start offset in {@code buf}
     * @param len number of UTF-16 {@code char} units to read from {@code buf}
     * @return {@link #UNCHANGED} ({@code -1}) if unchanged or empty/invalid slice,
     *     {@code ~requiredLen} ({@code < -1}) if {@code buf.length - offset} lacks capacity, or
     *     {@code >= 0} written length
     */
    default int stemLowerInPlace(char[] buf, int offset, int len) {
        if (buf == null || offset < 0 || len <= 0 || offset > buf.length - len) {
            return UNCHANGED;
        }
        char[] tmp = new char[len + Math.max(0, maxExpansion())];
        int res = stemLower(buf, offset, len, tmp, 0);
        if (res < UNCHANGED) {
            tmp = new char[requiredLength(res)];
            res = stemLower(buf, offset, len, tmp, 0);
        }
        if (res < 0) {
            return res;
        }
        if (res > buf.length - offset) {
            return ~res;
        }
        System.arraycopy(tmp, 0, buf, offset, res);
        return res;
    }

    /**
     * Upper bound on how many UTF-16 {@code char} units an output can expand beyond input length
     * for single-character case folding.
     *
     * <p>Callers of {@link #stem(char[], int, int, char[], int)} must still check for a negative
     * {@code ~requiredLen} return value ({@code code < UNCHANGED}) and retry with a buffer of
     * {@link #requiredLength(int)} chars when {@code Locale.ROOT} {@code SpecialCasing} expands
     * multiple {@code U+0130} characters.
     *
     * @return maximum expansion in UTF-16 {@code char} units ({@code >= 0})
     */
    int maxExpansion();

    /**
     * Curated immutable metadata describing this compiled model.
     *
     * @return model metadata descriptor
     */
    ModelInfo modelInfo();

    /**
     * Alias for {@link #stem(String)} matching LemmaJet JS/TS and Python conventions.
     *
     * @param word input token, or {@code null}
     * @return stemmed/lemmatized result
     */
    default String stemWord(String word) {
        return stem(word);
    }

    /**
     * Stem a list of words in order.
     *
     * @param words input list (may be {@code null} or empty)
     * @return new list of stemmed words (or empty list if {@code words} is {@code null}/empty)
     */
    default List<String> stemWords(List<String> words) {
        if (words == null || words.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> out = new ArrayList<String>(words.size());
        for (int i = 0; i < words.size(); i++) {
            out.add(stem(words.get(i)));
        }
        return out;
    }

    /**
     * Stem an array of words in order.
     *
     * @param words input array (may be {@code null} or empty)
     * @return new array of stemmed words (or empty array if {@code words} is {@code null}/empty)
     */
    default String[] stemWords(String[] words) {
        if (words == null || words.length == 0) {
            return new String[0];
        }
        String[] out = new String[words.length];
        for (int i = 0; i < words.length; i++) {
            out[i] = stem(words[i]);
        }
        return out;
    }
}
