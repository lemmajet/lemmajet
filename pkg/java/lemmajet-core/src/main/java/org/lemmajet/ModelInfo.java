/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet;

import java.util.Objects;

/**
 * Curated, immutable runtime metadata for a compiled LemmaJet stemmer or lemmatizer model.
 */
public final class ModelInfo {

    private final String name;
    private final String language;
    private final String languageName;
    private final String mode;
    private final String size;
    private final String variant;
    private final String version;
    private final String createdAt;
    private final Integer vocabularySize;
    private final Integer uniqueExceptions;
    private final Double precision;
    private final Double recall;
    private final Double f1;

    /**
     * Construct an immutable {@code ModelInfo} descriptor.
     *
     * @param name model profile/identifier name (e.g. {@code "md-balanced"})
     * @param language ISO language code (e.g. {@code "pl"}, {@code "en"}), or {@code ""}
     * @param languageName human-readable language name (e.g. {@code "Polish"})
     * @param mode inference mode ({@code "stem"} or {@code "lemma"})
     * @param size profile size tier ({@code "xxs"}..{@code "xl"}), or {@code ""}
     * @param variant optimization variant (e.g. {@code "balanced"})
     * @param version model version string, or {@code null}
     * @param createdAt ISO-8601 creation timestamp, or {@code null}
     * @param vocabularySize training vocabulary size, or {@code null}
     * @param uniqueExceptions number of unique irregular exceptions, or {@code null}
     * @param precision evaluation precision score, or {@code null}
     * @param recall evaluation recall score, or {@code null}
     * @param f1 evaluation F1 score, or {@code null}
     */
    public ModelInfo(
            String name,
            String language,
            String languageName,
            String mode,
            String size,
            String variant,
            String version,
            String createdAt,
            Integer vocabularySize,
            Integer uniqueExceptions,
            Double precision,
            Double recall,
            Double f1) {
        this.name = name;
        this.language = language;
        this.languageName = languageName;
        this.mode = mode;
        this.size = size;
        this.variant = variant;
        this.version = version;
        this.createdAt = createdAt;
        this.vocabularySize = vocabularySize;
        this.uniqueExceptions = uniqueExceptions;
        this.precision = precision;
        this.recall = recall;
        this.f1 = f1;
    }

    public String name() {
        return name;
    }

    public String language() {
        return language;
    }

    public String languageName() {
        return languageName;
    }

    public String mode() {
        return mode;
    }

    public String size() {
        return size;
    }

    public String variant() {
        return variant;
    }

    public String version() {
        return version;
    }

    public String createdAt() {
        return createdAt;
    }

    public Integer vocabularySize() {
        return vocabularySize;
    }

    public Integer uniqueExceptions() {
        return uniqueExceptions;
    }

    public Double precision() {
        return precision;
    }

    public Double recall() {
        return recall;
    }

    public Double f1() {
        return f1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ModelInfo)) {
            return false;
        }
        ModelInfo other = (ModelInfo) o;
        return Objects.equals(name, other.name)
                && Objects.equals(language, other.language)
                && Objects.equals(languageName, other.languageName)
                && Objects.equals(mode, other.mode)
                && Objects.equals(size, other.size)
                && Objects.equals(variant, other.variant)
                && Objects.equals(version, other.version)
                && Objects.equals(createdAt, other.createdAt)
                && Objects.equals(vocabularySize, other.vocabularySize)
                && Objects.equals(uniqueExceptions, other.uniqueExceptions)
                && Objects.equals(precision, other.precision)
                && Objects.equals(recall, other.recall)
                && Objects.equals(f1, other.f1);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                name,
                language,
                languageName,
                mode,
                size,
                variant,
                version,
                createdAt,
                vocabularySize,
                uniqueExceptions,
                precision,
                recall,
                f1);
    }

    @Override
    public String toString() {
        return "ModelInfo{name="
                + name
                + ", language="
                + language
                + ", mode="
                + mode
                + ", size="
                + size
                + ", variant="
                + variant
                + "}";
    }
}
