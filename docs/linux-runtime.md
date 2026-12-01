# Linux Runtime — Build and Trust Boundary

## Debian image

AURVYON installs the official Debian 13 Trixie ARM64 OCI image through the pinned Android-native PRoot engine. The current reference is pinned to the dated 2026-11-23 ARM64 manifest digest rather than the moving trixie tag.

The PRoot engine's OCI path verifies each downloaded layer against its advertised digest and uses guarded archive extraction. The installation remains inside AURVYON's private app storage.

## Android PRoot requirements

The app uses the Android-specific PRoot engine, not a generic Linux ARM64 executable. The engine includes the Android native libraries, loader, Rust CLI and PTY bridge.

The engine was pinned as a Git submodule. Its upstream source and component licenses are listed in THIRD_PARTY_NOTICES.md.

## User and privilege model

PRoot can emulate a root identity within its traced guest process tree, but that does not grant Android kernel privileges. First-run account provisioning uses PRoot's fake-root mode only to create the guest account and set its password. Ordinary interactive sessions are opened through Debian su as the configured user.

AURVYON verifies the expected username and requires a nonzero guest UID when the account is created and again before starting the terminal or graphical desktop. A failed identity check blocks the session.

The app must never describe PRoot's emulated identity as Android root.

## Data boundaries

- Store the rootfs and account configuration in AURVYON's private app storage.
- Persist only user-selected Storage Access Framework grants.
- Do not bind Android private application data into the guest.
- Treat PRoot as userspace compatibility—not as a VM or a kernel security boundary.
- Keep the downloaded image cache, active rootfs and session data inside the app's private storage.

## Validation status

The APK and its unit-test workflow have passed for development builds. Debian installation, PRoot execution, network access, normal-user setup and terminal interaction still require a physical-device test.
