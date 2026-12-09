/*
 * LemmaJet (https://lemmajet.org)
 * Ultra-fast, zero-dependency micro-stemmers and micro-lemmatizers.
 * License: MIT
 */
package org.lemmajet.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import org.lemmajet.Language;
import org.lemmajet.Lemmatizer;
import org.lemmajet.Mode;
import org.lemmajet.Profile;
import org.lemmajet.Stemmer;
import org.lemmajet.spi.LanguageModelProvider;

/**
 * {@link ServiceLoader}-backed lookup facade for Tier-1 LemmaJet language packs
 * ({@code org.lemmajet:lemmajet-lang-*}).
 *
 * <p>Providers are discovered once via {@code ServiceLoader.load(LanguageModelProvider.class,
 * LemmaJetModels.class.getClassLoader())} inside a lazy Initialization-on-Demand {@code
 * ProviderHolder} class so unused languages and profiles never initialize their model tables.
 */
public final class LemmaJetModels {

    private static final class ProviderHolder {
        static final Map<Language, LanguageModelProvider> PROVIDERS =
                discoverProviders(LemmaJetModels.class.getClassLoader());
        static final Set<Language> SUPPORTED_LANGUAGE_ENUMS =
                buildSupportedLanguageEnums(PROVIDERS);
        static final List<String> SUPPORTED_LANGUAGES =
                buildSupportedLanguages(SUPPORTED_LANGUAGE_ENUMS);

        private static Set<Language> buildSupportedLanguageEnums(
                Map<Language, LanguageModelProvider> providers) {
            if (providers.isEmpty()) {
                return Collections.emptySet();
            }
            return Collections.unmodifiableSet(EnumSet.copyOf(providers.keySet()));
        }

        private static List<String> buildSupportedLanguages(Set<Language> langs) {
            if (langs.isEmpty()) {
                return Collections.emptyList();
            }
            List<String> codes = new ArrayList<String>(langs.size());
            for (Language lang : langs) {
                codes.add(lang.isoCode());
            }
            return Collections.unmodifiableList(codes);
        }
    }

    private LemmaJetModels() {}

    /**
     * Discover {@link LanguageModelProvider} implementations visible to {@code classLoader}.
     *
     * <p>Deterministic: preserves {@link Language} declaration order via {@link EnumMap} and keeps
     * the first discovered provider if duplicate registrations exist for the same language.
     *
     * @param classLoader class loader passed explicitly to {@link ServiceLoader#load(Class, ClassLoader)}
     * @return immutable map of discovered languages to providers
     */
    static Map<Language, LanguageModelProvider> discoverProviders(ClassLoader classLoader) {
        EnumMap<Language, LanguageModelProvider> map =
                new EnumMap<Language, LanguageModelProvider>(Language.class);
        ServiceLoader<LanguageModelProvider> loader =
                ServiceLoader.load(LanguageModelProvider.class, classLoader);
        for (LanguageModelProvider provider : loader) {
            if (provider == null) {
                continue;
            }
            Language lang = provider.language();
            if (lang != null && !map.containsKey(lang)) {
                map.put(lang, provider);
            }
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Resolve a model from the supplied {@code providers} map.
     *
     * @param providers discovered provider map
     * @param lang Tier-1 language enum constant
     * @param mode inference mode ({@link Mode#STEM} or {@link Mode#LEMMA})
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} (also implements {@link Lemmatizer} when
     *     {@code mode == Mode.LEMMA})
     * @throws IllegalArgumentException if {@code lang}, {@code mode}, or {@code profile} is null,
     *     or if {@code profile} is not bundled in the resolved pack
     * @throws IllegalStateException if no language pack for {@code lang} is present in {@code providers}
     */
    static Stemmer findIn(
            Map<Language, LanguageModelProvider> providers,
            Language lang,
            Mode mode,
            Profile profile) {
        if (lang == null) {
            throw new IllegalArgumentException("Language must not be null.");
        }
        if (mode == null) {
            throw new IllegalArgumentException(
                    "Mode must not be null (expected Mode.STEM or Mode.LEMMA).");
        }
        if (profile == null) {
            throw new IllegalArgumentException("Profile must not be null.");
        }
        LanguageModelProvider provider = (providers != null) ? providers.get(lang) : null;
        if (provider == null) {
            throw missingPackException(lang);
        }
        return provider.find(mode, profile);
    }

    private static IllegalStateException missingPackException(Language lang) {
        return new IllegalStateException(
                "No LemmaJet language pack found on the classpath for language '"
                        + lang.isoCode()
                        + "' ("
                        + lang.englishName()
                        + "). Add org.lemmajet:lemmajet-lang-"
                        + lang.isoCode()
                        + " or org.lemmajet:lemmajet-lang-all to your dependencies.");
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) stemmer for a supported Tier-1 language.
     *
     * @param lang ISO 639-1 code (e.g. {@code "pl"}) or English language name (e.g. {@code "polish"})
     * @return stateless thread-safe {@link Stemmer} instance
     * @throws IllegalArgumentException if {@code lang} is null, empty, or unsupported
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Stemmer stemmer(String lang) {
        return find(lang, Mode.STEM.id(), Profile.DEFAULT.id());
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) stemmer for a supported Tier-1 {@link Language}.
     *
     * @param lang Tier-1 language enum constant
     * @return stateless thread-safe {@link Stemmer} instance
     * @throws IllegalArgumentException if {@code lang} is null
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Stemmer stemmer(Language lang) {
        return stemmer(lang, Profile.DEFAULT);
    }

    /**
     * Return the stemmer for a supported Tier-1 {@link Language} and {@link Profile}.
     *
     * @param lang Tier-1 language enum constant
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} instance
     * @throws IllegalArgumentException if {@code lang} or {@code profile} is null, or {@code profile} is not bundled
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Stemmer stemmer(Language lang, Profile profile) {
        return find(lang, Mode.STEM, profile);
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) lemmatizer for a supported Tier-1 language.
     *
     * @param lang ISO 639-1 code (e.g. {@code "pl"}) or English language name (e.g. {@code "polish"})
     * @return stateless thread-safe {@link Lemmatizer} instance
     * @throws IllegalArgumentException if {@code lang} is null, empty, or unsupported
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Lemmatizer lemmatizer(String lang) {
        return (Lemmatizer) find(lang, Mode.LEMMA.id(), Profile.DEFAULT.id());
    }

    /**
     * Return the default ({@link Profile#DEFAULT}) lemmatizer for a supported Tier-1 {@link Language}.
     *
     * @param lang Tier-1 language enum constant
     * @return stateless thread-safe {@link Lemmatizer} instance
     * @throws IllegalArgumentException if {@code lang} is null
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Lemmatizer lemmatizer(Language lang) {
        return lemmatizer(lang, Profile.DEFAULT);
    }

    /**
     * Return the lemmatizer for a supported Tier-1 {@link Language} and {@link Profile}.
     *
     * @param lang Tier-1 language enum constant
     * @param profile model profile
     * @return stateless thread-safe {@link Lemmatizer} instance
     * @throws IllegalArgumentException if {@code lang} or {@code profile} is null, or {@code profile} is not bundled
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Lemmatizer lemmatizer(Language lang, Profile profile) {
        return (Lemmatizer) find(lang, Mode.LEMMA, profile);
    }

    /**
     * Look up a pre-generated Tier-1 model by language, mode, and profile without arbitrary reflection.
     *
     * @param lang ISO 639-1 code or English language name (case-insensitive via {@code Locale.ROOT})
     * @param mode {@code "stem"} or {@code "lemma"}
     * @param profile profile identifier (e.g. {@code "md_balanced"} or {@code "md-balanced"}; defaults to {@code "md_balanced"} when null/blank)
     * @return stateless thread-safe {@link Stemmer} (also implements {@link Lemmatizer} when {@code mode} is {@code "lemma"})
     * @throws IllegalArgumentException if any argument is unsupported
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Stemmer find(String lang, String mode, String profile) {
        Language resolvedLang = Language.fromString(lang);
        Mode resolvedMode = Mode.fromString(mode);
        Profile resolvedProfile =
                (profile == null || profile.trim().isEmpty())
                        ? Profile.DEFAULT
                        : Profile.fromString(profile);
        return find(resolvedLang, resolvedMode, resolvedProfile);
    }

    /**
     * Look up a pre-generated Tier-1 model by typed {@link Language}, {@link Mode}, and {@link Profile}
     * without arbitrary reflection.
     *
     * @param lang Tier-1 language enum constant
     * @param mode inference mode ({@link Mode#STEM} or {@link Mode#LEMMA})
     * @param profile model profile
     * @return stateless thread-safe {@link Stemmer} (also implements {@link Lemmatizer} when {@code mode} is {@code "lemma"})
     * @throws IllegalArgumentException if any argument is null or {@code profile} is not bundled
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Stemmer find(Language lang, Mode mode, Profile profile) {
        return findIn(ProviderHolder.PROVIDERS, lang, mode, profile);
    }

    /**
     * Return the immutable set of {@link Profile}s bundled for {@code lang} by its discovered provider.
     *
     * @param lang Tier-1 language enum constant
     * @return unmodifiable set of supported profiles
     * @throws IllegalArgumentException if {@code lang} is null
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Set<Profile> supportedProfiles(Language lang) {
        if (lang == null) {
            throw new IllegalArgumentException("Language must not be null.");
        }
        LanguageModelProvider provider = ProviderHolder.PROVIDERS.get(lang);
        if (provider == null) {
            throw missingPackException(lang);
        }
        return provider.supportedProfiles();
    }

    /**
     * Return the immutable set of {@link Profile}s bundled for {@code lang} by its discovered provider.
     *
     * @param lang ISO 639-1 code or English language name
     * @return unmodifiable set of supported profiles
     * @throws IllegalArgumentException if {@code lang} is null, blank, or unsupported
     * @throws IllegalStateException if the corresponding {@code org.lemmajet:lemmajet-lang-<iso>} pack is absent
     */
    public static Set<Profile> supportedProfiles(String lang) {
        return supportedProfiles(Language.fromString(lang));
    }

    /**
     * Return an unmodifiable list of ISO 639-1 codes for language packs discovered on the classpath,
     * preserving {@link Language} declaration order.
     *
     * @return supported ISO language codes
     */
    public static List<String> supportedLanguages() {
        return ProviderHolder.SUPPORTED_LANGUAGES;
    }

    /**
     * Return an unmodifiable set of {@link Language} enum constants for language packs discovered
     * on the classpath, preserving {@link Language} declaration order.
     *
     * @return unmodifiable set of supported {@link Language} values
     */
    public static Set<Language> supportedLanguageEnums() {
        return ProviderHolder.SUPPORTED_LANGUAGE_ENUMS;
    }

    /**
     * Return {@code true} if {@code lang} resolves to a Tier-1 language whose pack is discovered on
     * the classpath.
     *
     * @param lang ISO code or English language name
     * @return whether {@code lang} is supported on the current classpath
     */
    public static boolean isSupportedLanguage(String lang) {
        if (lang == null) {
            return false;
        }
        try {
            return isSupportedLanguage(Language.fromString(lang));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    /**
     * Return {@code true} if {@code lang} is non-null and its language pack is discovered on the
     * classpath.
     *
     * @param lang language enum constant
     * @return whether {@code lang} is non-null and supported on the current classpath
     */
    public static boolean isSupportedLanguage(Language lang) {
        return lang != null && ProviderHolder.PROVIDERS.containsKey(lang);
    }
}
