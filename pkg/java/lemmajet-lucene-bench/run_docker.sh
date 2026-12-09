#!/usr/bin/env bash
set -euo pipefail

# Self-contained Dockerized 5-perspective Lucene 9.12.3 benchmark.
# Builds the multi-stage Docker image from pkg/java/lemmajet-lucene-bench/Dockerfile
# or streams to a remote Docker context (--remote <context>).
#
# Usage:
#   ./pkg/java/lemmajet-lucene-bench/run_docker.sh [--out-dir ./out] [--max-docs 100] [--threads 4]

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../../.." && pwd)"
IMAGE_TAG="lemmajet-lucene-bench:local"
DOCKER_CONTEXT=""
OUT_DIR=""
BENCH_ARGS=()

while [[ $# -gt 0 ]]; do
  case "$1" in
    --remote)
      DOCKER_CONTEXT="$2"
      shift 2
      ;;
    --out-dir)
      OUT_DIR="$2"
      shift 2
      ;;
    *)
      BENCH_ARGS+=("$1")
      shift
      ;;
  esac
done

DOCKER_CMD=(docker)
EXTRA_RUN_FLAGS=()
if [[ -n "$DOCKER_CONTEXT" ]]; then
  DOCKER_CMD=(docker --context "$DOCKER_CONTEXT")
  EXTRA_RUN_FLAGS=(--cpuset-cpus=0)
fi

"${DOCKER_CMD[@]}" info >/dev/null 2>&1 || {
  echo "ERROR: Docker is not reachable${DOCKER_CONTEXT:+ (context: $DOCKER_CONTEXT)}." >&2
  exit 1
}

"${DOCKER_CMD[@]}" build -f "$SCRIPT_DIR/Dockerfile" -t "$IMAGE_TAG" "$REPO_ROOT" >&2

if [[ -n "$OUT_DIR" ]]; then
  mkdir -p "$OUT_DIR"
  "${DOCKER_CMD[@]}" run --rm "${EXTRA_RUN_FLAGS[@]+"${EXTRA_RUN_FLAGS[@]}"}" \
    -v "$(cd "$OUT_DIR" && pwd):/out" \
    "$IMAGE_TAG" --out-dir /out "${BENCH_ARGS[@]+"${BENCH_ARGS[@]}"}"
else
  "${DOCKER_CMD[@]}" run --rm "${EXTRA_RUN_FLAGS[@]+"${EXTRA_RUN_FLAGS[@]}"}" \
    "$IMAGE_TAG" "${BENCH_ARGS[@]+"${BENCH_ARGS[@]}"}"
fi
