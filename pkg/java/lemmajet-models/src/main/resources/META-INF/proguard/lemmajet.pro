# ProGuard / Android R8 keep rules for LemmaJet Models ServiceLoader router
-keep public final class org.lemmajet.models.LemmaJetModels {
    public static *;
}
-keep public interface org.lemmajet.spi.LanguageModelProvider { *; }
