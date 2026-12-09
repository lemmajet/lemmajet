/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import java.util.Locale;

/**
 * Canonical LemmaJet model profiles across all size tiers ({@code xxs}..{@code xl}) and
 * optimization variants ({@code precision}, {@code balanced}, {@code recall}).
 *
 * <p>Full-corpus {@code org.lemmajet:lemmajet-lang-*} release packs bundle all 18 profiles across
 * both stemmer and lemmatizer modes (36 models per language), while clean-checkout seed builds
 * bundle {@link #DEFAULT} ({@link #MD_BALANCED}).
 */
public enum Profile {
    XXS_PRECISION("xxs", "precision"),
    XXS_BALANCED("xxs", "balanced"),
    XXS_RECALL("xxs", "recall"),
    XS_PRECISION("xs", "precision"),
    XS_BALANCED("xs", "balanced"),
    XS_RECALL("xs", "recall"),
    SM_PRECISION("sm", "precision"),
    SM_BALANCED("sm", "balanced"),
    SM_RECALL("sm", "recall"),
    MD_PRECISION("md", "precision"),
    MD_BALANCED("md", "balanced"),
    MD_RECALL("md", "recall"),
    LG_PRECISION("lg", "precision"),
    LG_BALANCED("lg", "balanced"),
    LG_RECALL("lg", "recall"),
    XL_PRECISION("xl", "precision"),
    XL_BALANCED("xl", "balanced"),
    XL_RECALL("xl", "recall");

    /** Default profile ({@link #MD_BALANCED}), always bundled in both seed and full-corpus packs. */
    public static final Profile DEFAULT = MD_BALANCED;

    private static final Profile[] VALUES = values();

    private final String id;
    private final String size;
    private final String variant;

    Profile(String size, String variant) {
        this.size = size;
        this.variant = variant;
        this.id = size + "_" + variant;
    }

    /**
     * Return the canonical underscore-separated profile identifier (e.g. {@code "md_balanced"}).
     *
     * @return canonical profile identifier
     */
    public String id() {
        return id;
    }

    /**
     * Return the size tier (e.g. {@code "xxs"}, {@code "xs"}, {@code "sm"}, {@code "md"}, {@code "lg"}, {@code "xl"}).
     *
     * @return size tier string
     */
    public String size() {
        return size;
    }

    /**
     * Return the optimization variant ({@code "precision"}, {@code "balanced"}, or {@code "recall"}).
     *
     * @return variant string
     */
    public String variant() {
        return variant;
    }

    @Override
    public String toString() {
        return id;
    }

    /**
     * Parse a {@code Profile} from a string accepting both {@code '_'} and {@code '-'} separators
     * (case-insensitive via {@link Locale#ROOT}).
     *
     * @param value profile string (e.g. {@code "md_balanced"} or {@code "md-balanced"})
     * @return resolved {@link Profile}
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, or unsupported
     */
    public static Profile fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Profile must not be null (expected <size>_<variant> with sizes xxs..xl and variants precision, balanced, recall, e.g. 'md_balanced').");
        }
        String norm = value.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (!norm.isEmpty()) {
            for (int i = 0; i < VALUES.length; i++) {
                Profile p = VALUES[i];
                if (p.id.equals(norm)) {
                    return p;
                }
            }
        }
        throw new IllegalArgumentException(
                "Unsupported LemmaJet profile '"
                        + value
                        + "' (expected <size>_<variant> or <size>-<variant>, e.g. 'md_balanced').");
    }
}
