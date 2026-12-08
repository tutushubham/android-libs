#!/usr/bin/env bash
# Publishes one module to GitHub Packages from a tag name "<module>/vX.Y.Z".
# DRY_RUN=1 does every check and stops before publishing.
set -euo pipefail

tag="${1:?usage: release.sh <module>/vX.Y.Z}"
fail() { echo "release: $*" >&2; exit 1; }

[[ "$tag" =~ ^([a-z][a-z-]*)/v([0-9]+\.[0-9]+\.[0-9]+)$ ]] || fail "tag '$tag' is not <module>/vX.Y.Z"
module="${BASH_REMATCH[1]}"
version="${BASH_REMATCH[2]}"
[[ -f "$module/build.gradle.kts" ]] || fail "no module '$module'"
grep -q 'factory.publish' "$module/build.gradle.kts" || fail "'$module' is not a published module"

declared="$(./gradlew -q ":$module:properties" --property version | sed -n 's/^version: //p')"
[[ "$declared" == "$version" ]] || fail "$module declares version $declared, the tag says $version"

./gradlew ":$module:check" ":$module:generatePomFileForReleasePublication"
pom="$module/build/publications/release/pom-default.xml"
# A release must not depend on anything that is still changing, such as an unreleased sibling module.
if grep -q -- '-SNAPSHOT</version>' "$pom"; then
    fail "$module depends on a SNAPSHOT; release its dependencies first"
fi

if [[ "${DRY_RUN:-0}" == "1" ]]; then
    echo "release: $module $version passed the checks (dry run, nothing published)"
    exit 0
fi
./gradlew ":$module:publishReleasePublicationToGitHubPackagesRepository"
