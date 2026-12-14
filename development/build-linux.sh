#!/usr/bin/env bash
# Build all four Linux targets from an x86-64 host with GNU cross compilers.
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:?Set JAVA_HOME to a Linux JDK}"
out=target/native-resources
build() {
    local folder=$1 compiler=$2
    mkdir -p "$out/$folder"
    "$compiler" -std=c++17 -O2 -fPIC -shared -Wl,-z,defs \
        -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" \
        dll/src/gurux.serial.cpp -o "$out/$folder/libgurux.serial.java.so"
}
build linux64Amd g++
build linux86Amd i686-linux-gnu-g++
build linux32Arm arm-linux-gnueabihf-g++
build linux64Arm aarch64-linux-gnu-g++
# Preserve both historic directory names used by ARM64 JVMs.
mkdir -p "$out/aarch64"
cp "$out/linux64Arm/libgurux.serial.java.so" "$out/aarch64/"
