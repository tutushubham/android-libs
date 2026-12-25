#!/usr/bin/env bash
# Releases every module at the one version in gradle.properties, from a tag name "vX.Y.Z".
# Without --publish it runs every check and publishes nothing.
set -euo pipefail

usage="usage: release.sh [--publish] vX.Y.Z"
fail() { echo "release: $*" >&2; exit 1; }

publish=0
if [[ "${1:-}" == "--publish" ]]; then publish=1; shift; fi
tag="${1:?$usage}"
[[ "$tag" =~ ^v([0-9]+\.[0-9]+\.[0-9]+)$ ]] || fail "tag '$tag' is not vX.Y.Z"
version="${BASH_REMATCH[1]}"

declared="$(sed -n 's/^libsVersion=\([^[:space:]]*\).*/\1/p' gradle.properties)"
[[ "$declared" == "$version" ]] || fail "gradle.properties declares version $declared, the tag says $version"

if [[ "$publish" == "1" ]]; then
    ./gradlew publishAllPublicationsToGitHubPackagesRepository "-PlibsVersion=$version"
else
    ./gradlew check "-PlibsVersion=$version"
    echo "release: $version passed the checks (nothing published)"
fi
