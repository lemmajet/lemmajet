# ProGuard / Android R8 keep rules for LemmaJet Core runtime & SPI
-keep public interface org.lemmajet.Stemmer { *; }
-keep public interface org.lemmajet.Lemmatizer { *; }
-keep public interface org.lemmajet.spi.LanguageModelProvider { *; }
-keep public enum org.lemmajet.Language { *; }
-keep public enum org.lemmajet.Mode { *; }
-keep public enum org.lemmajet.Profile { *; }
-keep public final class org.lemmajet.ModelInfo {
    public <init>(...);
    public *;
}
