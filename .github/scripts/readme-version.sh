#!/usr/bin/env bash
# Puts a version of MWUI in the dependencies of the README: readme-version.sh 1.2.0
set -euo pipefail

version="${1:?usage: readme-version.sh <version>}"
[[ "$version" =~ ^[0-9A-Za-z.+_-]+$ ]] || { echo "Not a version: $version" >&2; exit 1; }

# Gradle: com.github.MattyHD0.mwui-fabric:mwui:1.0.0, also mwui-mc26.2
# Maven: the <version> on the line after <artifactId>mwui</artifactId>
sed -E -i \
    -e "s/(com\.github\.MattyHD0\.mwui-fabric:mwui(-mc[0-9.]+)?:)[0-9A-Za-z.+_-]+/\1$version/g" \
    -e "/<artifactId>mwui(-mc[0-9.]+)?<\/artifactId>/{n;s/<version>[^<]*</<version>$version</;}" \
    README.md
