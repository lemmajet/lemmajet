# ProGuard / Android R8 keep rules for LemmaJet Spanish (es) language pack
-keep public final class org.lemmajet.lang.es.SpanishLanguageModelProvider {
    public <init>();
    public *;
}
-keep public final class org.lemmajet.lang.es.** {
    public <init>();
    public static *;
    public *;
}
