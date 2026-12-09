# Multi-stage Dockerfile for LemmaJet Lucene 9.12.3 Benchmark
# Build context: repository root (.)
#   docker build -f pkg/java/lemmajet-lucene-bench/Dockerfile -t lemmajet-lucene-bench .
#   docker run --rm lemmajet-lucene-bench

FROM maven:3.9-eclipse-temurin-21-alpine AS builder

ARG SOURCE_DIR=""
WORKDIR /build
COPY pkg/java /build/pkg/java

RUN set -eu; \
    SD="$SOURCE_DIR"; \
    if [ -z "$SD" ]; then \
      if [ -d /build/pkg/java/lemmajet-lang-en/src/main/java ]; then \
        SD="src/main/java"; \
      else \
        SD="src/seed/java"; \
      fi; \
    fi; \
    echo "Building LemmaJet Java packages from $SD"; \
    cd /build/pkg/java; \
    mvn -B -q -Dmaven.test.skip=true -Dlemmajet.sourceDirectory="$SD" \
      -pl lemmajet-core,lemmajet-models,lemmajet-lang-en,lemmajet-lang-pl,lemmajet-lucene \
      -am install; \
    cd /build/pkg/java/lemmajet-lucene-bench; \
    mvn -B -q compile dependency:copy-dependencies -DoutputDirectory=/opt/libs; \
    jar_kb() { [ $# -gt 0 ] || { echo "0.0"; return; }; wc -c "$@" | awk 'END{printf "%.1f", $1/1024.0}'; }; \
    EN_JAR=$(ls /opt/libs/lemmajet-lang-en-*.jar 2>/dev/null | head -1 || true); \
    PL_JAR=$(ls /opt/libs/lemmajet-lang-pl-*.jar 2>/dev/null | head -1 || true); \
    CORE_JAR=$(ls /opt/libs/lemmajet-core-*.jar 2>/dev/null | head -1 || true); \
    STEMPEL_JARS=$(ls /opt/libs/*stempel*.jar 2>/dev/null || true); \
    MORFO_JARS=$(ls /opt/libs/*morfologik*.jar 2>/dev/null || true); \
    echo "lemmajet-en=$(jar_kb ${EN_JAR:+"$EN_JAR"} ${CORE_JAR:+"$CORE_JAR"}),lemmajet-pl=$(jar_kb ${PL_JAR:+"$PL_JAR"} ${CORE_JAR:+"$CORE_JAR"}),stempel=$(jar_kb $STEMPEL_JARS),morfologik=$(jar_kb $MORFO_JARS)" > /opt/artifact_sizes.txt; \
    echo "$SD" > /opt/source_dir.txt

FROM eclipse-temurin:21-jdk-alpine

WORKDIR /opt/lemmajet-bench
COPY --from=builder /build/pkg/java/lemmajet-lucene-bench/target/classes /opt/lemmajet-bench/classes
COPY --from=builder /opt/libs /opt/lemmajet-bench/libs
COPY --from=builder /opt/artifact_sizes.txt /opt/lemmajet-bench/artifact_sizes.txt
COPY --from=builder /opt/source_dir.txt /opt/lemmajet-bench/source_dir.txt
COPY pkg/java/lemmajet-lucene-bench/datasets /opt/lemmajet-bench/datasets

ENTRYPOINT ["sh", "-c", "exec java -Xms1g -Xmx1g -XX:+UseG1GC -cp /opt/lemmajet-bench/classes:/opt/lemmajet-bench/libs/* org.lemmajet.bench.LuceneBench --data-dir /opt/lemmajet-bench/datasets --source-dir \"$(cat /opt/lemmajet-bench/source_dir.txt)\" --artifact-sizes \"$(cat /opt/lemmajet-bench/artifact_sizes.txt)\" \"$@\"", "--"]
