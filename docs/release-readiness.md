# AURVYON Release Readiness

AURVYON is currently a development project. A successful APK build does not make it a public-store release.

## Required before a public release

### Device and runtime QA
- Install on the target Samsung tablet and verify first-run startup, display scaling, input and rotation.
- Verify Android app discovery and launch across system and user-installed apps.
- Install Debian 13 from the pinned OCI manifest on-device.
- Interrupt and retry a Debian download; confirm incomplete roots cannot be started.
- Create a Linux user and verify the guest UID is nonzero.
- Re-open terminal and GUI sessions and confirm the user is re-verified each time.
- Install the optional XFCE package set; verify TigerVNC and noVNC on localhost only.
- Test WebView touch, external keyboard, mouse, resize and screen-off behavior.
- Measure storage use, memory pressure, thermal throttling and battery behavior.
- Test Android SAF folder grants and confirm no private Android app data is exposed.

### Windows compatibility
- Wine and Box64 are not included yet.
- Proton is not included yet.
- DXVK and VKD3D are not included yet.
- Per-application compatibility tests do not exist yet.
- The Windows page is a diagnostic/compatibility assessment screen only.

### Store and security requirements
- Production signing key must be created and stored outside the repository in protected release infrastructure.
- Replace debug signing with a Play App Signing-compatible release workflow.
- Prepare privacy policy, data safety disclosures and a clear explanation of app-private Linux storage and network behavior.
- Complete accessibility, permissions, target API, crash, backup/restore and data-deletion reviews.
- Complete dependency and license review, including the pinned PRoot engine.
- Add crash-safe rootfs install rollback and user-visible recovery.
- Add background process lifecycle handling before promising session continuity.

## Current distribution

Development APKs are debug-signed and published as GitHub prereleases. They are for testing only. They are not production Play Store releases.
