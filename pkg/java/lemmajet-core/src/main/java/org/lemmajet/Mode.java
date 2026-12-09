/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import java.util.Locale;

/**
 * Inference mode for LemmaJet models ({@link #STEM} or {@link #LEMMA}).
 */
public enum Mode {
    STEM("stem"),
    LEMMA("lemma");

    private final String id;

    Mode(String id) {
        this.id = id;
    }

    /**
     * Return the canonical lowercase identifier ({@code "stem"} or {@code "lemma"}).
     *
     * @return canonical mode identifier
     */
    public String id() {
        return id;
    }

    @Override
    public String toString() {
        return id;
    }

    /**
     * Parse a {@code Mode} from a string value (case-insensitive via {@link Locale#ROOT}).
     *
     * @param value mode string ({@code "stem"} or {@code "lemma"})
     * @return resolved {@link Mode}
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, or unsupported
     */
    public static Mode fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Mode must not be null (expected 'stem' or 'lemma').");
        }
        String norm = value.trim().toLowerCase(Locale.ROOT);
        switch (norm) {
            case "stem":
                return STEM;
            case "lemma":
                return LEMMA;
            default:
                throw new IllegalArgumentException(
                        "Unsupported LemmaJet mode '" + value + "' (expected 'stem' or 'lemma').");
        }
    }
}
