#!/usr/bin/env bash
# Build the JNI resource with Xcode Command Line Tools and a macOS JDK.
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:=$(/usr/libexec/java_home)}"
out=target/native-resources/macOS/libgurux.serial.java.dylib
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
for arch in arm64 x86_64; do
    xcrun clang++ -std=c++17 -O2 -fvisibility=hidden -dynamiclib \
        -arch "$arch" -mmacosx-version-min=11.0 \
        -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/darwin" \
        -install_name "@rpath/${out##*/}" dll/src/gurux.serial.cpp -o "$tmp/$arch.dylib"
done
xcrun lipo -create "$tmp/arm64.dylib" "$tmp/x86_64.dylib" -output "$tmp/universal.dylib"
xcrun lipo "$tmp/universal.dylib" -verify_arch arm64 x86_64
codesign --force --sign - "$tmp/universal.dylib"
codesign --verify --all-architectures "$tmp/universal.dylib"
mkdir -p "$(dirname "$out")"
cp "$tmp/universal.dylib" "$out"
xcrun lipo -info "$out"
