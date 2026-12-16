# AURVYON Linux Distribution Release Readiness

AURVYON is an early-stage Arch-based Linux distribution for x86_64 UEFI PCs and laptops. It is not yet ready for general installation or production use.

## Required before a public ISO

### Build and boot
- Reproducible Archiso build from a clean supported environment.
- UEFI boot tests in multiple virtual machines.
- Kernel fallback and recovery tests.
- Boot and session validation on representative desktop PCs and laptops.

### Installer and recovery
- Complete Archinstall-based install tests in disposable VMs.
- Safe disk and partition selection with clear destructive-operation confirmation.
- Dual-boot and existing-data preservation tests.
- Optional full-disk encryption.
- Reliable bootloader installation and recovery.
- Btrfs snapshot and rollback testing where supported.
- Failure handling for interrupted installation and updates.

### Hardware
- Graphics acceleration and display scaling.
- Keyboard, pointer, touchpad and multi-monitor support.
- Wi-Fi, Ethernet and Bluetooth.
- Audio, microphone, camera and removable storage.
- Laptop battery reporting, suspend/resume and thermal behavior.

### Security and maintenance
- No root autologin or shared default credentials in installed systems.
- Least-privilege user and service configuration.
- Signed packages and a documented update policy.
- Dependency/license review and security update process.
- Privacy-respecting defaults and opt-in diagnostics.
- Accessibility, localization and reduced-motion review.

### Performance and quality
- Repeatable idle-memory and boot-time measurements.
- Battery and power measurements on laptops.
- Application launch and multitasking tests.
- Comparison against a documented baseline on identical hardware.
- Publish limitations and known hardware issues honestly.

## Current release status

The repository contains a live-image profile, shell prototype and initial guided installer integration. They are not yet validated through end-to-end VM installation or physical hardware testing.
