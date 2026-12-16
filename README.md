# AURVYON OS

**A Linux distribution for PCs and laptops.**

AURVYON is an independent desktop Linux distribution built on **Arch Linux**. It targets x86_64 desktop PCs and laptops, with an original desktop experience focused on clarity, speed, customization, privacy and efficient resource use.

## Platform

- **Base:** Arch Linux, rolling release
- **Architecture:** x86_64 PCs and laptops
- **Kernel:** Linux Zen as the planned default; Linux LTS for fallback and recovery
- **Init:** systemd
- **Display:** Wayland, with XWayland compatibility
- **Compositor:** Niri for the first release
- **Audio:** PipeWire
- **Networking:** NetworkManager
- **Bluetooth:** BlueZ
- **System packages:** pacman
- **Graphical applications:** Flatpak/Flathub as the primary app channel

These are project design decisions. Hardware compatibility, performance and release readiness must be established through repeatable builds and tests.

## AURVYON identity

The visual direction is **Neo-Constructivist Pop**: bold geometry, expressive typography, vivid but disciplined color, original iconography and meaningful motion.

The desktop is designed around contextual information, flexible components and spatial window management. It is an original AURVYON experience, not a reskin of another operating system.

## Device profiles

The installer will detect hardware and ask the user to confirm the device type.

**Laptop**
- Eco-friendly
- Balanced
- Performance
- Golden Ratio

**Desktop PC**
- Minimal
- Performance
- Golden Ratio

Golden Ratio is the signature visual and animation experience, not a CPU or battery mode. Visual quality and resource policy remain separate controls.

## Engineering priorities

1. Build a reliable, bootable Arch-based live image.
2. Create a safe installer for desktop PCs and laptops.
3. Keep idle memory and background activity low without sacrificing security or usability.
4. Deliver a coherent, accessible Wayland desktop and original AURVYON shell.
5. Provide dependable updates, recovery and application management.
6. Measure performance and hardware support instead of making unverified claims.

## Repository layout

- `desktop/archiso/` — Archiso profile and live-image configuration.
- `desktop/scripts/` — local image build scripts.
- `shell/` — native AURVYON desktop shell.
- `docs/` — architecture, design, performance and development roadmap.
- `.github/workflows/archiso.yml` — automated Archiso build.

## Current status

AURVYON is in early development. The repository contains an initial Archiso live-image profile and a starter shell implementation. A complete installer, finished desktop shell, profile manager, update/recovery system and hardware qualification are not yet complete. No ISO should be considered validated until the build and boot tests pass.

## Build

Build on an Arch Linux x86_64 machine with the dependencies listed in [desktop/README.md](desktop/README.md):

```sh
sudo bash ./desktop/scripts/build-archiso.sh
```

The resulting development ISO is written to `desktop/out/`. The current image is a live development image, not yet a disk installer.
