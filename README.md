# AURVYON OS

**A Linux distribution for PCs and laptops.**

AURVYON is an independent desktop Linux distribution built on **Arch Linux**. It targets x86_64 UEFI desktop PCs and laptops, with an original desktop experience focused on clarity, speed, customization, privacy and efficient resource use.

## Platform

- **Base:** Arch Linux, rolling release
- **Architecture:** x86_64 PCs and laptops (UEFI first)
- **Kernel:** Linux Zen as the planned default; Linux LTS for fallback and recovery
- **Init:** systemd
- **Display:** Wayland, with XWayland compatibility
- **Compositor:** Niri for the first release
- **Audio:** PipeWire
- **Networking:** NetworkManager
- **Bluetooth:** BlueZ
- **System packages:** pacman
- **Graphical applications:** Flatpak/Flathub as the primary app channel
- **Android apps:** optional Waydroid integration, planned; not part of the default install

These are project decisions, not claims of validated hardware coverage or release readiness.

## AURVYON identity

The visual direction is **Neo-Constructivist Pop**: bold geometry, expressive typography, vivid but disciplined color, original iconography and meaningful motion.

The desktop is designed around contextual information, flexible components and spatial window management. AURVYON is an original experience, not a reskin of another operating system.

## Device profiles

**Laptop:** Eco-friendly, Balanced, Performance, Golden Ratio.

**Desktop PC:** Minimal, Performance, Golden Ratio.

Golden Ratio is the signature visual and animation experience, not a CPU or battery mode. Visual quality and resource policy remain separate controls.

## Optional Android layer

AURVYON plans to support Android applications through Waydroid, an Android userspace running in a Linux container. Android remains optional and does not start in the background unless the user enables it. Compatibility depends on kernel Binder support, Wayland, graphics drivers and app architecture; not every Android app will work. See [the Android layer design](docs/android-layer.md).

## Current capabilities

The repository contains an initial Archiso live-image profile, a Rust/GTK panel prototype and an Archinstall-based guided installation entry point. The guided installer preselects AURVYON package and session defaults while leaving disk layout and user credentials to the person installing.

The live image and installer are development software. They require clean-build, virtual-machine install and hardware validation before they can be called reliable. Android integration is currently a design decision, not an implemented feature.

## Engineering priorities

1. Boot reliably and install safely.
2. Keep idle memory and background activity low without sacrificing security or usability.
3. Complete the original AURVYON shell and its accessibility behavior.
4. Implement device-aware laptop/desktop profiles.
5. Provide dependable updates, recovery and application management.
6. Add optional Android integration without burdening the base system.
7. Publish repeatable tests and hardware benchmarks.

## Repository layout

- `desktop/archiso/` — Archiso profile and live-image configuration.
- `desktop/installer/` — installed-system defaults.
- `desktop/scripts/` — image build and system-setup scripts.
- `shell/` — native AURVYON desktop shell.
- `docs/` — architecture, design, performance and delivery roadmap.
- `.github/workflows/archiso.yml` — automated ISO build.

## Build

On an Arch Linux x86_64 machine, follow [desktop/README.md](desktop/README.md). The build script writes the development ISO to `desktop/out/`.

No ISO build, installation, hardware compatibility or performance target should be considered validated until repeatable tests pass.
