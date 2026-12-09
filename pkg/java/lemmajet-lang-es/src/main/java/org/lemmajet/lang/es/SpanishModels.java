/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.es;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;

/**
 * Statically typed model facade for Spanish LemmaJet models.
 *
 * <p>Dispatches via {@code switch (profile)} into nested Initialization-on-Demand {@code Holder}
 * singletons so unused profiles never load or initialize their tables.
 */
public final class SpanishModels {

    private static final Set<Profile> SUPPORTED_PROFILES =
            Collections.unmodifiableSet(
            EnumSet.of(
                    Profile.XXS_PRECISION,
                    Profile.XXS_BALANCED,
                    Profile.XXS_RECALL,
                    Profile.XS_PRECISION,
                    Profile.XS_BALANCED,
                    Profile.XS_RECALL,
                    Profile.SM_PRECISION,
                    Profile.SM_BALANCED,
                    Profile.SM_RECALL,
                    Profile.MD_PRECISION,
                    Profile.MD_BALANCED,
                    Profile.MD_RECALL,
                    Profile.LG_PRECISION,
                    Profile.LG_BALANCED,
                    Profile.LG_RECALL,
                    Profile.XL_PRECISION,
                    Profile.XL_BALANCED,
                    Profile.XL_RECALL));

    private SpanishModels() {}

    /**
     * Return the immutable set of {@link Profile}s bundled in this language pack, preserving
     * {@link Profile} declaration order.
     *
     * @return unmodifiable set of supported profiles
     */
    public static Set<Profile> supportedProfiles() {
        return SUPPORTED_PROFILES;
    }

    /**
     * Return the {@code xxs_precision} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsPrecisionStemmer() {
        return SpanishXxsPrecisionStemmer.xxsPrecision();
    }

    /**
     * Return the {@code xxs_precision} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsPrecisionLemmatizer() {
        return SpanishXxsPrecisionLemmatizer.xxsPrecision();
    }

    /**
     * Return the {@code xxs_balanced} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsBalancedStemmer() {
        return SpanishXxsBalancedStemmer.xxsBalanced();
    }

    /**
     * Return the {@code xxs_balanced} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsBalancedLemmatizer() {
        return SpanishXxsBalancedLemmatizer.xxsBalanced();
    }

    /**
     * Return the {@code xxs_recall} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsRecallStemmer() {
        return SpanishXxsRecallStemmer.xxsRecall();
    }

    /**
     * Return the {@code xxs_recall} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsRecallLemmatizer() {
        return SpanishXxsRecallLemmatizer.xxsRecall();
    }

    /**
     * Return the {@code xs_precision} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsPrecisionStemmer() {
        return SpanishXsPrecisionStemmer.xsPrecision();
    }

    /**
     * Return the {@code xs_precision} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsPrecisionLemmatizer() {
        return SpanishXsPrecisionLemmatizer.xsPrecision();
    }

    /**
     * Return the {@code xs_balanced} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsBalancedStemmer() {
        return SpanishXsBalancedStemmer.xsBalanced();
    }

    /**
     * Return the {@code xs_balanced} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsBalancedLemmatizer() {
        return SpanishXsBalancedLemmatizer.xsBalanced();
    }

    /**
     * Return the {@code xs_recall} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsRecallStemmer() {
        return SpanishXsRecallStemmer.xsRecall();
    }

    /**
     * Return the {@code xs_recall} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsRecallLemmatizer() {
        return SpanishXsRecallLemmatizer.xsRecall();
    }

    /**
     * Return the {@code sm_precision} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smPrecisionStemmer() {
        return SpanishSmPrecisionStemmer.smPrecision();
    }

    /**
     * Return the {@code sm_precision} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smPrecisionLemmatizer() {
        return SpanishSmPrecisionLemmatizer.smPrecision();
    }

    /**
     * Return the {@code sm_balanced} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smBalancedStemmer() {
        return SpanishSmBalancedStemmer.smBalanced();
    }

    /**
     * Return the {@code sm_balanced} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smBalancedLemmatizer() {
        return SpanishSmBalancedLemmatizer.smBalanced();
    }

    /**
     * Return the {@code sm_recall} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smRecallStemmer() {
        return SpanishSmRecallStemmer.smRecall();
    }

    /**
     * Return the {@code sm_recall} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smRecallLemmatizer() {
        return SpanishSmRecallLemmatizer.smRecall();
    }

    /**
     * Return the {@code md_precision} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdPrecisionStemmer() {
        return SpanishMdPrecisionStemmer.mdPrecision();
    }

    /**
     * Return the {@code md_precision} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdPrecisionLemmatizer() {
        return SpanishMdPrecisionLemmatizer.mdPrecision();
    }

    /**
     * Return the {@code md_balanced} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdBalancedStemmer() {
        return SpanishMdBalancedStemmer.mdBalanced();
    }

    /**
     * Return the {@code md_balanced} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdBalancedLemmatizer() {
        return SpanishMdBalancedLemmatizer.mdBalanced();
    }

    /**
     * Return the {@code md_recall} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdRecallStemmer() {
        return SpanishMdRecallStemmer.mdRecall();
    }

    /**
     * Return the {@code md_recall} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdRecallLemmatizer() {
        return SpanishMdRecallLemmatizer.mdRecall();
    }

    /**
     * Return the {@code lg_precision} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgPrecisionStemmer() {
        return SpanishLgPrecisionStemmer.lgPrecision();
    }

    /**
     * Return the {@code lg_precision} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgPrecisionLemmatizer() {
        return SpanishLgPrecisionLemmatizer.lgPrecision();
    }

    /**
     * Return the {@code lg_balanced} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgBalancedStemmer() {
        return SpanishLgBalancedStemmer.lgBalanced();
    }

    /**
     * Return the {@code lg_balanced} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgBalancedLemmatizer() {
        return SpanishLgBalancedLemmatizer.lgBalanced();
    }

    /**
     * Return the {@code lg_recall} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgRecallStemmer() {
        return SpanishLgRecallStemmer.lgRecall();
    }

    /**
     * Return the {@code lg_recall} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgRecallLemmatizer() {
        return SpanishLgRecallLemmatizer.lgRecall();
    }

    /**
     * Return the {@code xl_precision} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlPrecisionStemmer() {
        return SpanishXlPrecisionStemmer.xlPrecision();
    }

    /**
     * Return the {@code xl_precision} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlPrecisionLemmatizer() {
        return SpanishXlPrecisionLemmatizer.xlPrecision();
    }

    /**
     * Return the {@code xl_balanced} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlBalancedStemmer() {
        return SpanishXlBalancedStemmer.xlBalanced();
    }

    /**
     * Return the {@code xl_balanced} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlBalancedLemmatizer() {
        return SpanishXlBalancedLemmatizer.xlBalanced();
    }

    /**
     * Return the {@code xl_recall} Spanish {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlRecallStemmer() {
        return SpanishXlRecallStemmer.xlRecall();
    }

    /**
     * Return the {@code xl_recall} Spanish {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlRecallLemmatizer() {
        return SpanishXlRecallLemmatizer.xlRecall();
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) Spanish {@link Stemmer}.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer stemmer() {
        return stemmer(Profile.DEFAULT);
    }

    /**
     * Return the Spanish {@link Stemmer} for the given {@link Profile}.
     *
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} instance
     * @throws IllegalArgumentException if {@code profile} is {@code null} or not bundled
     */
    public static Stemmer stemmer(Profile profile) {
        return find(Mode.STEM, profile);
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) Spanish {@link Lemmatizer}.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lemmatizer() {
        return lemmatizer(Profile.DEFAULT);
    }

    /**
     * Return the Spanish {@link Lemmatizer} for the given {@link Profile}.
     *
     * @param profile model profile
     * @return stateless thread-safe {@link Lemmatizer} instance
     * @throws IllegalArgumentException if {@code profile} is {@code null} or not bundled
     */
    public static Lemmatizer lemmatizer(Profile profile) {
        return (Lemmatizer) find(Mode.LEMMA, profile);
    }

    /**
     * Resolve a bundled Spanish model for the given {@link Mode} and {@link Profile}.
     *
     * @param mode inference mode ({@link Mode#STEM} or {@link Mode#LEMMA})
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} (also implements {@link Lemmatizer} when
     *     {@code mode == Mode.LEMMA})
     * @throws IllegalArgumentException if {@code mode} or {@code profile} is {@code null} or not bundled
     */
    public static Stemmer find(Mode mode, Profile profile) {
        if (mode == null) {
            throw new IllegalArgumentException(
                    "Mode must not be null (expected Mode.STEM or Mode.LEMMA).");
        }
        if (profile == null) {
            throw new IllegalArgumentException("Profile must not be null.");
        }
        switch (profile) {
            case XXS_PRECISION:
                return (mode == Mode.LEMMA) ? xxsPrecisionLemmatizer() : xxsPrecisionStemmer();
            case XXS_BALANCED:
                return (mode == Mode.LEMMA) ? xxsBalancedLemmatizer() : xxsBalancedStemmer();
            case XXS_RECALL:
                return (mode == Mode.LEMMA) ? xxsRecallLemmatizer() : xxsRecallStemmer();
            case XS_PRECISION:
                return (mode == Mode.LEMMA) ? xsPrecisionLemmatizer() : xsPrecisionStemmer();
            case XS_BALANCED:
                return (mode == Mode.LEMMA) ? xsBalancedLemmatizer() : xsBalancedStemmer();
            case XS_RECALL:
                return (mode == Mode.LEMMA) ? xsRecallLemmatizer() : xsRecallStemmer();
            case SM_PRECISION:
                return (mode == Mode.LEMMA) ? smPrecisionLemmatizer() : smPrecisionStemmer();
            case SM_BALANCED:
                return (mode == Mode.LEMMA) ? smBalancedLemmatizer() : smBalancedStemmer();
            case SM_RECALL:
                return (mode == Mode.LEMMA) ? smRecallLemmatizer() : smRecallStemmer();
            case MD_PRECISION:
                return (mode == Mode.LEMMA) ? mdPrecisionLemmatizer() : mdPrecisionStemmer();
            case MD_BALANCED:
                return (mode == Mode.LEMMA) ? mdBalancedLemmatizer() : mdBalancedStemmer();
            case MD_RECALL:
                return (mode == Mode.LEMMA) ? mdRecallLemmatizer() : mdRecallStemmer();
            case LG_PRECISION:
                return (mode == Mode.LEMMA) ? lgPrecisionLemmatizer() : lgPrecisionStemmer();
            case LG_BALANCED:
                return (mode == Mode.LEMMA) ? lgBalancedLemmatizer() : lgBalancedStemmer();
            case LG_RECALL:
                return (mode == Mode.LEMMA) ? lgRecallLemmatizer() : lgRecallStemmer();
            case XL_PRECISION:
                return (mode == Mode.LEMMA) ? xlPrecisionLemmatizer() : xlPrecisionStemmer();
            case XL_BALANCED:
                return (mode == Mode.LEMMA) ? xlBalancedLemmatizer() : xlBalancedStemmer();
            case XL_RECALL:
                return (mode == Mode.LEMMA) ? xlRecallLemmatizer() : xlRecallStemmer();
            default:
                throw new IllegalArgumentException(
                        "Unsupported bundled profile '"
                                + profile.id()
                                + "' for SpanishModels (bundled: "
                                + SUPPORTED_PROFILES
                                + ")");
        }
    }
}
