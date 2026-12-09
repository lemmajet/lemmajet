# ProGuard / Android R8 keep rules for LemmaJet German (de) language pack
-keep public final class org.lemmajet.lang.de.GermanLanguageModelProvider {
    public <init>();
    public *;
}
-keep public final class org.lemmajet.lang.de.** {
    public <init>();
    public static *;
    public *;
}
