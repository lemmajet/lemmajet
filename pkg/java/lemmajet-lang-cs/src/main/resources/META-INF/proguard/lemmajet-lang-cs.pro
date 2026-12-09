# ProGuard / Android R8 keep rules for LemmaJet Czech (cs) language pack
-keep public final class org.lemmajet.lang.cs.CzechLanguageModelProvider {
    public <init>();
    public *;
}
-keep public final class org.lemmajet.lang.cs.** {
    public <init>();
    public static *;
    public *;
}
