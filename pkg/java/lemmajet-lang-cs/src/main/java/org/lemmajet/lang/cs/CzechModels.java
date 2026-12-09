/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.lang.cs;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;

/**
 * Statically typed model facade for Czech LemmaJet models.
 *
 * <p>Dispatches via {@code switch (profile)} into nested Initialization-on-Demand {@code Holder}
 * singletons so unused profiles never load or initialize their tables.
 */
public final class CzechModels {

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

    private CzechModels() {}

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
     * Return the {@code xxs_precision} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsPrecisionStemmer() {
        return CzechXxsPrecisionStemmer.xxsPrecision();
    }

    /**
     * Return the {@code xxs_precision} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsPrecisionLemmatizer() {
        return CzechXxsPrecisionLemmatizer.xxsPrecision();
    }

    /**
     * Return the {@code xxs_balanced} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsBalancedStemmer() {
        return CzechXxsBalancedStemmer.xxsBalanced();
    }

    /**
     * Return the {@code xxs_balanced} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsBalancedLemmatizer() {
        return CzechXxsBalancedLemmatizer.xxsBalanced();
    }

    /**
     * Return the {@code xxs_recall} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xxsRecallStemmer() {
        return CzechXxsRecallStemmer.xxsRecall();
    }

    /**
     * Return the {@code xxs_recall} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xxsRecallLemmatizer() {
        return CzechXxsRecallLemmatizer.xxsRecall();
    }

    /**
     * Return the {@code xs_precision} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsPrecisionStemmer() {
        return CzechXsPrecisionStemmer.xsPrecision();
    }

    /**
     * Return the {@code xs_precision} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsPrecisionLemmatizer() {
        return CzechXsPrecisionLemmatizer.xsPrecision();
    }

    /**
     * Return the {@code xs_balanced} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsBalancedStemmer() {
        return CzechXsBalancedStemmer.xsBalanced();
    }

    /**
     * Return the {@code xs_balanced} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsBalancedLemmatizer() {
        return CzechXsBalancedLemmatizer.xsBalanced();
    }

    /**
     * Return the {@code xs_recall} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xsRecallStemmer() {
        return CzechXsRecallStemmer.xsRecall();
    }

    /**
     * Return the {@code xs_recall} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xsRecallLemmatizer() {
        return CzechXsRecallLemmatizer.xsRecall();
    }

    /**
     * Return the {@code sm_precision} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smPrecisionStemmer() {
        return CzechSmPrecisionStemmer.smPrecision();
    }

    /**
     * Return the {@code sm_precision} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smPrecisionLemmatizer() {
        return CzechSmPrecisionLemmatizer.smPrecision();
    }

    /**
     * Return the {@code sm_balanced} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smBalancedStemmer() {
        return CzechSmBalancedStemmer.smBalanced();
    }

    /**
     * Return the {@code sm_balanced} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smBalancedLemmatizer() {
        return CzechSmBalancedLemmatizer.smBalanced();
    }

    /**
     * Return the {@code sm_recall} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer smRecallStemmer() {
        return CzechSmRecallStemmer.smRecall();
    }

    /**
     * Return the {@code sm_recall} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer smRecallLemmatizer() {
        return CzechSmRecallLemmatizer.smRecall();
    }

    /**
     * Return the {@code md_precision} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdPrecisionStemmer() {
        return CzechMdPrecisionStemmer.mdPrecision();
    }

    /**
     * Return the {@code md_precision} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdPrecisionLemmatizer() {
        return CzechMdPrecisionLemmatizer.mdPrecision();
    }

    /**
     * Return the {@code md_balanced} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdBalancedStemmer() {
        return CzechMdBalancedStemmer.mdBalanced();
    }

    /**
     * Return the {@code md_balanced} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdBalancedLemmatizer() {
        return CzechMdBalancedLemmatizer.mdBalanced();
    }

    /**
     * Return the {@code md_recall} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer mdRecallStemmer() {
        return CzechMdRecallStemmer.mdRecall();
    }

    /**
     * Return the {@code md_recall} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer mdRecallLemmatizer() {
        return CzechMdRecallLemmatizer.mdRecall();
    }

    /**
     * Return the {@code lg_precision} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgPrecisionStemmer() {
        return CzechLgPrecisionStemmer.lgPrecision();
    }

    /**
     * Return the {@code lg_precision} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgPrecisionLemmatizer() {
        return CzechLgPrecisionLemmatizer.lgPrecision();
    }

    /**
     * Return the {@code lg_balanced} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgBalancedStemmer() {
        return CzechLgBalancedStemmer.lgBalanced();
    }

    /**
     * Return the {@code lg_balanced} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgBalancedLemmatizer() {
        return CzechLgBalancedLemmatizer.lgBalanced();
    }

    /**
     * Return the {@code lg_recall} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer lgRecallStemmer() {
        return CzechLgRecallStemmer.lgRecall();
    }

    /**
     * Return the {@code lg_recall} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lgRecallLemmatizer() {
        return CzechLgRecallLemmatizer.lgRecall();
    }

    /**
     * Return the {@code xl_precision} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlPrecisionStemmer() {
        return CzechXlPrecisionStemmer.xlPrecision();
    }

    /**
     * Return the {@code xl_precision} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlPrecisionLemmatizer() {
        return CzechXlPrecisionLemmatizer.xlPrecision();
    }

    /**
     * Return the {@code xl_balanced} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlBalancedStemmer() {
        return CzechXlBalancedStemmer.xlBalanced();
    }

    /**
     * Return the {@code xl_balanced} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlBalancedLemmatizer() {
        return CzechXlBalancedLemmatizer.xlBalanced();
    }

    /**
     * Return the {@code xl_recall} Czech {@link Stemmer} singleton.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer xlRecallStemmer() {
        return CzechXlRecallStemmer.xlRecall();
    }

    /**
     * Return the {@code xl_recall} Czech {@link Lemmatizer} singleton.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer xlRecallLemmatizer() {
        return CzechXlRecallLemmatizer.xlRecall();
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) Czech {@link Stemmer}.
     *
     * @return stateless thread-safe {@link Stemmer} instance
     */
    public static Stemmer stemmer() {
        return stemmer(Profile.DEFAULT);
    }

    /**
     * Return the Czech {@link Stemmer} for the given {@link Profile}.
     *
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} instance
     * @throws IllegalArgumentException if {@code profile} is {@code null} or not bundled
     */
    public static Stemmer stemmer(Profile profile) {
        return find(Mode.STEM, profile);
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) Czech {@link Lemmatizer}.
     *
     * @return stateless thread-safe {@link Lemmatizer} instance
     */
    public static Lemmatizer lemmatizer() {
        return lemmatizer(Profile.DEFAULT);
    }

    /**
     * Return the Czech {@link Lemmatizer} for the given {@link Profile}.
     *
     * @param profile model profile
     * @return stateless thread-safe {@link Lemmatizer} instance
     * @throws IllegalArgumentException if {@code profile} is {@code null} or not bundled
     */
    public static Lemmatizer lemmatizer(Profile profile) {
        return (Lemmatizer) find(Mode.LEMMA, profile);
    }

    /**
     * Resolve a bundled Czech model for the given {@link Mode} and {@link Profile}.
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
                                + "' for CzechModels (bundled: "
                                + SUPPORTED_PROFILES
                                + ")");
        }
    }
}
