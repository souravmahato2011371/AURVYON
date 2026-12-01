# Linux Runtime — Build and Trust Boundary

## Root filesystem production

The Debian 13 ARM64 root filesystem is built in CI, not assembled on the Android device. The workflow uses Debian's debootstrap foreign-architecture path and QEMU user-mode emulation on an x86-64 builder.

The workflow must verify all of the following before publishing:
- Debian reports architecture `arm64`.
- `/etc/os-release` identifies Debian 13.
- `bash`, `apt-get`, and `useradd` exist.
- `dpkg --audit` reports no package database errors.
- The published archive has a SHA-256 manifest.

The workflow is manual because a root filesystem is a large, relatively infrequent asset. It creates a prerelease asset, not an APK.

## Android PRoot requirements

A PRoot executable built for generic Linux ARM64 is not automatically compatible with Android. The runtime executable must target Android ARM64/Bionic, and any required loader must be packaged and located using an Android-supported executable path.

The app must not enable Linux execution until:
1. The PRoot binary and loader are present and their hashes match the app's pinned manifest.
2. A smoke test runs through PRoot on the current Android device.
3. The rootfs archive hash is verified before extraction.
4. Extraction is confined to a fresh app-private staging directory.
5. Interrupted installation can be discarded or resumed without damaging the last verified rootfs.
6. The default interactive session is started with a non-root emulated UID/GID and verifies that identity before the user shell is shown.

## User and privilege model

PRoot can emulate a root identity within its traced guest process tree, but that does not grant Android kernel privileges. First-run account provisioning may use PRoot's fake-root mode only for creating the guest account; all ordinary interactive sessions must use the configured unprivileged UID/GID. The app must never describe PRoot's emulated identity as Android root.

## Data boundaries

- Store the rootfs and account configuration in AURVYON's private app storage.
- Persist only user-selected Storage Access Framework grants.
- Do not bind Android private application data into the guest.
- Bind only explicitly approved runtime paths, and treat PRoot as userspace compatibility—not as a VM or a kernel security boundary.
- Keep downloaded archives, extracted staging directories, and active rootfs separate until verification is complete.

## Status

The rootfs production workflow is the next build-system component. The Android installer, verified extractor, Android-native PRoot binary/loader, first-run account provisioning, and real-device smoke test are still required before the Linux runtime can be marked installed.
