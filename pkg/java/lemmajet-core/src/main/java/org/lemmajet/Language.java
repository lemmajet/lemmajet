/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import java.util.Locale;

/**
 * Tier-1 languages served by LemmaJet per-language Maven packs
 * ({@code org.lemmajet:lemmajet-lang-*}, or {@code org.lemmajet:lemmajet-lang-all}) and discovered
 * at runtime via {@link org.lemmajet.spi.LanguageModelProvider}.
 */
public enum Language {
    PL("pl", "Polish"),
    EN("en", "English"),
    DE("de", "German"),
    ES("es", "Spanish"),
    FR("fr", "French"),
    CS("cs", "Czech");

    private final String isoCode;
    private final String englishName;

    Language(String isoCode, String englishName) {
        this.isoCode = isoCode;
        this.englishName = englishName;
    }

    /**
     * Return the lowercase ISO 639-1 language code (e.g. {@code "pl"}, {@code "en"}).
     *
     * @return ISO 639-1 code
     */
    public String isoCode() {
        return isoCode;
    }

    /**
     * Return the English language name (e.g. {@code "Polish"}, {@code "English"}).
     *
     * @return English language name
     */
    public String englishName() {
        return englishName;
    }

    @Override
    public String toString() {
        return isoCode;
    }

    /**
     * Parse a {@code Language} from an ISO 639-1 code or English name
     * (case-insensitive via {@link Locale#ROOT}).
     *
     * @param value ISO code (e.g. {@code "pl"}) or English name (e.g. {@code "Polish"})
     * @return resolved {@link Language}
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, or unsupported
     */
    public static Language fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Language must not be null (expected one of: pl, en, de, es, fr, cs).");
        }
        String norm = value.trim().toLowerCase(Locale.ROOT);
        switch (norm) {
            case "pl":
            case "polish":
                return PL;
            case "en":
            case "english":
                return EN;
            case "de":
            case "german":
                return DE;
            case "es":
            case "spanish":
                return ES;
            case "fr":
            case "french":
                return FR;
            case "cs":
            case "czech":
                return CS;
            default:
                throw new IllegalArgumentException(
                        "Unsupported LemmaJet language '"
                                + value
                                + "' (expected one of: pl, en, de, es, fr, cs or English names).");
        }
    }
}
