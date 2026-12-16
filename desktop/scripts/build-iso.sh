#!/usr/bin/env bash
set -Eeuo pipefail

# Backwards-compatible entry point. The old Debian live-build implementation
# is retired; all new images use the Archiso profile.
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
exec bash "$SCRIPT_DIR/build-archiso.sh" "$@"
