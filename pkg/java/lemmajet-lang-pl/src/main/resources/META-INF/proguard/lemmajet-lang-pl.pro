# ProGuard / Android R8 keep rules for LemmaJet Polish (pl) language pack
-keep public final class org.lemmajet.lang.pl.PolishLanguageModelProvider {
    public <init>();
    public *;
}
-keep public final class org.lemmajet.lang.pl.** {
    public <init>();
    public static *;
    public *;
}
