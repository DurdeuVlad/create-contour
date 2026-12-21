#!/usr/bin/env bash
# Runs a Gradle invocation up to 4 times, 60s apart. Used only for the
# dependency-resolving warm-up step: maven.neoforged.net (which serves the
# Forge/MCP toolchain for ModDevGradle) and the Create mirrors return
# short-lived 502s, and one bad response must not fail a release.
# Real build or test failures happen in the next, non-retried step.
set -u
for attempt in 1 2 3 4; do
  ./gradlew "$@" && exit 0
  echo "::warning::gradle $* failed (attempt $attempt of 4), retrying in 60s"
  sleep 60
done
exit 1
