/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.en;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;

/**
 * Statically typed model facade for English LemmaJet models.
 *
 * <p>Dispatches via {@code switch (profile)} into nested Initialization-on-Demand {@code Holder}
 * singletons so unused profiles never load or initialize their tables.
 */
public final class EnglishModels {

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

    private EnglishModels() {}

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
     * Return the {@code xxs_precision} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsPrecisionStemmer() {
        return EnglishXxsPrecisionStemmer.xxsPrecision();
    }

    /**
     * Return the {@code xxs_precision} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsPrecisionLemmatizer() {
        return EnglishXxsPrecisionLemmatizer.xxsPrecision();
    }

    /**
     * Return the {@code xxs_balanced} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsBalancedStemmer() {
        return EnglishXxsBalancedStemmer.xxsBalanced();
    }

    /**
     * Return the {@code xxs_balanced} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsBalancedLemmatizer() {
        return EnglishXxsBalancedLemmatizer.xxsBalanced();
    }

    /**
     * Return the {@code xxs_recall} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsRecallStemmer() {
        return EnglishXxsRecallStemmer.xxsRecall();
    }

    /**
     * Return the {@code xxs_recall} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsRecallLemmatizer() {
        return EnglishXxsRecallLemmatizer.xxsRecall();
    }

    /**
     * Return the {@code xs_precision} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsPrecisionStemmer() {
        return EnglishXsPrecisionStemmer.xsPrecision();
    }

    /**
     * Return the {@code xs_precision} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsPrecisionLemmatizer() {
        return EnglishXsPrecisionLemmatizer.xsPrecision();
    }

    /**
     * Return the {@code xs_balanced} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsBalancedStemmer() {
        return EnglishXsBalancedStemmer.xsBalanced();
    }

    /**
     * Return the {@code xs_balanced} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsBalancedLemmatizer() {
        return EnglishXsBalancedLemmatizer.xsBalanced();
    }

    /**
     * Return the {@code xs_recall} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsRecallStemmer() {
        return EnglishXsRecallStemmer.xsRecall();
    }

    /**
     * Return the {@code xs_recall} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsRecallLemmatizer() {
        return EnglishXsRecallLemmatizer.xsRecall();
    }

    /**
     * Return the {@code sm_precision} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smPrecisionStemmer() {
        return EnglishSmPrecisionStemmer.smPrecision();
    }

    /**
     * Return the {@code sm_precision} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smPrecisionLemmatizer() {
        return EnglishSmPrecisionLemmatizer.smPrecision();
    }

    /**
     * Return the {@code sm_balanced} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smBalancedStemmer() {
        return EnglishSmBalancedStemmer.smBalanced();
    }

    /**
     * Return the {@code sm_balanced} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smBalancedLemmatizer() {
        return EnglishSmBalancedLemmatizer.smBalanced();
    }

    /**
     * Return the {@code sm_recall} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smRecallStemmer() {
        return EnglishSmRecallStemmer.smRecall();
    }

    /**
     * Return the {@code sm_recall} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smRecallLemmatizer() {
        return EnglishSmRecallLemmatizer.smRecall();
    }

    /**
     * Return the {@code md_precision} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdPrecisionStemmer() {
        return EnglishMdPrecisionStemmer.mdPrecision();
    }

    /**
     * Return the {@code md_precision} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdPrecisionLemmatizer() {
        return EnglishMdPrecisionLemmatizer.mdPrecision();
    }

    /**
     * Return the {@code md_balanced} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdBalancedStemmer() {
        return EnglishMdBalancedStemmer.mdBalanced();
    }

    /**
     * Return the {@code md_balanced} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdBalancedLemmatizer() {
        return EnglishMdBalancedLemmatizer.mdBalanced();
    }

    /**
     * Return the {@code md_recall} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdRecallStemmer() {
        return EnglishMdRecallStemmer.mdRecall();
    }

    /**
     * Return the {@code md_recall} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdRecallLemmatizer() {
        return EnglishMdRecallLemmatizer.mdRecall();
    }

    /**
     * Return the {@code lg_precision} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgPrecisionStemmer() {
        return EnglishLgPrecisionStemmer.lgPrecision();
    }

    /**
     * Return the {@code lg_precision} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgPrecisionLemmatizer() {
        return EnglishLgPrecisionLemmatizer.lgPrecision();
    }

    /**
     * Return the {@code lg_balanced} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgBalancedStemmer() {
        return EnglishLgBalancedStemmer.lgBalanced();
    }

    /**
     * Return the {@code lg_balanced} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgBalancedLemmatizer() {
        return EnglishLgBalancedLemmatizer.lgBalanced();
    }

    /**
     * Return the {@code lg_recall} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgRecallStemmer() {
        return EnglishLgRecallStemmer.lgRecall();
    }

    /**
     * Return the {@code lg_recall} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgRecallLemmatizer() {
        return EnglishLgRecallLemmatizer.lgRecall();
    }

    /**
     * Return the {@code xl_precision} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlPrecisionStemmer() {
        return EnglishXlPrecisionStemmer.xlPrecision();
    }

    /**
     * Return the {@code xl_precision} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlPrecisionLemmatizer() {
        return EnglishXlPrecisionLemmatizer.xlPrecision();
    }

    /**
     * Return the {@code xl_balanced} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlBalancedStemmer() {
        return EnglishXlBalancedStemmer.xlBalanced();
    }

    /**
     * Return the {@code xl_balanced} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlBalancedLemmatizer() {
        return EnglishXlBalancedLemmatizer.xlBalanced();
    }

    /**
     * Return the {@code xl_recall} English {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlRecallStemmer() {
        return EnglishXlRecallStemmer.xlRecall();
    }

    /**
     * Return the {@code xl_recall} English {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlRecallLemmatizer() {
        return EnglishXlRecallLemmatizer.xlRecall();
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) English {@link Stemmer}.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer stemmer() {
        return stemmer(Profile.DEFAULT);
    }

    /**
     * Return the English {@link Stemmer} for the given {@link Profile}.
     *
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} instance
     * @throws IllegalArgumentException if {@code profile} is {@code null} or not bundled
     */
    public static Stemmer stemmer(Profile profile) {
        return find(Mode.STEM, profile);
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) English {@link Lemmatizer}.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lemmatizer() {
        return lemmatizer(Profile.DEFAULT);
    }

    /**
     * Return the English {@link Lemmatizer} for the given {@link Profile}.
     *
     * @param profile model profile
     * @return stateless thread-safe {@link Lemmatizer} instance
     * @throws IllegalArgumentException if {@code profile} is {@code null} or not bundled
     */
    public static Lemmatizer lemmatizer(Profile profile) {
        return (Lemmatizer) find(Mode.LEMMA, profile);
    }

    /**
     * Resolve a bundled English model for the given {@link Mode} and {@link Profile}.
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
                                + "' for EnglishModels (bundled: "
                                + SUPPORTED_PROFILES
                                + ")");
        }
    }
}
