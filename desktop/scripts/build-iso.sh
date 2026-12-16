#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
DESKTOP_DIR="$(cd -- "${SCRIPT_DIR}/.." && pwd)"

if [[ "$(id -u)" -ne 0 ]]; then
  echo "Run this script with sudo: sudo bash ./desktop/scripts/build-iso.sh" >&2
  exit 1
fi

for tool in lb debootstrap xorriso mksquashfs; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    echo "Missing build dependency: $tool" >&2
    exit 1
  fi
done

cd "$DESKTOP_DIR"

lb config \
  --mode debian \
  --distribution trixie \
  --architectures amd64 \
  --binary-images iso-hybrid \
  --bootloaders "grub-efi,syslinux" \
  --archive-areas "main contrib non-free non-free-firmware" \
  --debian-installer false \
  --apt-recommends true \
  --iso-application "AURVYON Desktop" \
  --iso-publisher "AURVYON Project" \
  --iso-volume "AURVYON_DESKTOP" \
  --bootappend-live "boot=live components username=aurvyon quiet splash"

lb build

echo
echo "AURVYON ISO build completed."
find "$DESKTOP_DIR" -maxdepth 1 -type f -name '*.iso' -print
