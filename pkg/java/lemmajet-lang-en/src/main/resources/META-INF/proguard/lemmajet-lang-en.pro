# ProGuard / Android R8 keep rules for LemmaJet English (en) language pack
-keep public final class org.lemmajet.lang.en.EnglishLanguageModelProvider {
    public <init>();
    public *;
}
-keep public final class org.lemmajet.lang.en.** {
    public <init>();
    public static *;
    public *;
}
