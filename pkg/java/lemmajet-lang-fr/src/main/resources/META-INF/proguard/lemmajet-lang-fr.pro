# ProGuard / Android R8 keep rules for LemmaJet French (fr) language pack
-keep public final class org.lemmajet.lang.fr.FrenchLanguageModelProvider {
    public <init>();
    public *;
}
-keep public final class org.lemmajet.lang.fr.** {
    public <init>();
    public static *;
    public *;
}
