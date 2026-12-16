#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." && pwd)"
PROFILE_DIR="$ROOT_DIR/desktop/archiso"
OUTPUT_DIR="$ROOT_DIR/desktop/out"
WORK_DIR="${AURVYON_ARCHISO_WORK_DIR:-/var/tmp/aurvyon-archiso-work}"
SHELL_MANIFEST="$ROOT_DIR/shell/Cargo.toml"
SHELL_BINARY="$ROOT_DIR/shell/target/release/aurvyon-shell"
PROFILE_BINARY="$PROFILE_DIR/airootfs/usr/local/bin/aurvyon-shell"

if [[ "$(id -u)" -ne 0 ]]; then
    echo "Run with sudo: sudo bash ./desktop/scripts/build-archiso.sh" >&2
    exit 1
fi

for tool in mkarchiso cargo pkg-config; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        echo "Required build tool is missing: $tool" >&2
        exit 1
    fi
done

if ! pkg-config --exists gtk4-layer-shell-0; then
    echo "gtk4-layer-shell development files are missing. Install gtk4-layer-shell." >&2
    exit 1
fi

if [[ ! -f "$PROFILE_DIR/profiledef.sh" || ! -f "$PROFILE_DIR/packages.x86_64" ]]; then
    echo "Archiso profile is incomplete: $PROFILE_DIR" >&2
    exit 1
fi

echo "Building the AURVYON Shell..."
cargo build --release --manifest-path "$SHELL_MANIFEST"
install -Dm755 "$SHELL_BINARY" "$PROFILE_BINARY"

mkdir -p "$OUTPUT_DIR"
rm -rf -- "$WORK_DIR"
mkdir -p "$WORK_DIR"

mkarchiso -v -w "$WORK_DIR" -o "$OUTPUT_DIR" "$PROFILE_DIR"

echo
echo "AURVYON live image build finished:"
find "$OUTPUT_DIR" -maxdepth 1 -type f -name '*.iso' -printf '%p (%s bytes)\n'
