# AURVYON OS

**A new dimension of computing.**

AURVYON OS is an Android-first computing environment that brings Android applications and a Debian ARM64 Linux userspace together in one original desktop experience.

The first implementation targets Android tablets and phones. It is an Android application that hosts a Linux environment; it does not replace Android, install a new kernel, or require device root.

## Product principles

- **Android-first:** the Android host controls lifecycle, permissions, storage, windows, and integration.
- **Two app ecosystems from the first product build:** Android-native and Linux ARM64 applications are both first-class launcher entries, each running in its correct environment.
- **Linux starts as a normal user:** first-run setup creates a named, unprivileged Linux account. The default interactive session must never be root.
- **Desktop-first:** the first interface is AURVYON's original desktop mode. Floating mode follows later.
- **Original visual language:** Neo-Constructivist Pop, designed specifically for AURVYON.
- **Rootless by design:** no bootloader changes, custom kernel, system partition modifications, or Android root requirement.
- **Honest compatibility:** Windows, macOS, and Apple application compatibility are later engineering stages, never assumed.

## Initial platform

| Layer | Initial target |
|---|---|
| Host | Native Android application (Kotlin) |
| Device | Android 16 ARM64 tablet/phone |
| Linux userspace | Debian 13 ARM64 |
| Linux execution | PRoot, subject to device capability tests |
| Default Linux identity | Dedicated unprivileged user |
| Initial interface | Original AURVYON Desktop Mode |
| Android applications | Launched through Android |
| Linux applications | Launched inside Debian |
| Visual direction | Neo-Constructivist Pop |

## Development stages

1. Android native host and desktop-first shell foundation.
2. Debian ARM64 installation, normal-user provisioning, and PRoot runtime.
3. Unified launcher and Linux graphical application integration alongside Android apps.
4. Floating mode with session continuity.
5. Windows applications and games compatibility research.
6. macOS application compatibility research.
7. iOS/iPadOS application compatibility research, subject to platform and licensing restrictions.

## Repository guide

- docs/architecture.md — system architecture and trust boundaries.
- docs/roadmap.md — staged implementation and acceptance criteria.
- docs/decisions.md — recorded product and engineering decisions.

## Current status

This repository is at the project-foundation stage. A design or plan is not a working feature. Each runtime, integration, and compatibility claim must be backed by implementation and a reproducible test on supported hardware.

## Safety and limitations

PRoot is a userspace compatibility mechanism, not a security boundary equivalent to a virtual machine or kernel container. Android's shared kernel remains underneath the Linux userspace. AURVYON must use Android sandboxing, app-private storage, explicit file grants, conservative resource limits, and careful input validation; it must not claim complete isolation from the host kernel.

## APK-first testing workflow

Normal device testing uses installable Android APKs built by GitHub Actions. The intended loop is: commit source -> build APK -> publish an APK artifact or release -> install directly on the Android device -> report test results. Repository ZIP downloads are not part of the normal testing workflow. Early development builds may use the automatically signed debug APK; release builds will use a protected signing setup when appropriate. Never commit signing keys or passwords to the repository.
