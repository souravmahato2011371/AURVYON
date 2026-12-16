# AURVYON OS

**A new dimension of computing.**

AURVYON is an independent Linux desktop operating system for x86_64 PCs and laptops. It combines a carefully engineered Arch Linux foundation with an original desktop experience built around spatial interaction, expressive Neo-Constructivist Pop design, practical customization, privacy and efficient resource use.

## Active platform

- **Base:** Arch Linux, rolling release
- **Architecture:** x86_64 first; ARM64 is a future qualification target
- **Kernel:** Linux Zen as the planned default, with Linux LTS as a recovery/fallback option
- **Init and services:** systemd
- **Display:** Wayland, with XWayland for legacy X11 applications
- **Initial compositor:** Niri
- **Future compositor direction:** Rust + Smithay, only when a tested AURVYON implementation provides a clear benefit
- **Audio:** PipeWire
- **Networking:** NetworkManager
- **Applications:** Flatpak/Flathub as the primary graphical app channel; pacman for system packages

These are project decisions and implementation targets, not claims that a working ISO or complete desktop already exists.

## Product identity

AURVYON's visual language is **Neo-Constructivist Pop**: bold geometry, expressive typography, vivid but disciplined color, original iconography and meaningful motion.

The desktop takes inspiration from Pond's contextual, flexible and spatial interaction principles without copying its implementation or branding. Cutefish Reef is an inspiration for launcher interaction only. AURVYON is not a macOS clone and will not use a conventional macOS-style dock as its primary navigation.

## Device profiles

The installer asks whether the target is a laptop or desktop, with hardware detection offering a recommendation.

**Laptop:** Eco-friendly, Balanced, Performance, Golden Ratio.

**Desktop:** Minimal, Performance, Golden Ratio.

Golden Ratio is the signature visual experience—animation, transitions and visual polish—not a CPU or battery mode. Resource policy and visual quality remain separate internally.

## Engineering priorities

1. Boot reliably and install safely.
2. Keep idle memory and background activity low without sacrificing security or usability.
3. Make the desktop coherent, accessible, responsive and original.
4. Integrate applications through a clear, trustworthy app manager.
5. Provide privacy-respecting defaults, recovery and dependable updates.
6. Publish repeatable tests and hardware benchmarks instead of unsupported performance claims.

## Repository map

- `desktop/` — operating-system image and desktop implementation workspace. The earlier Debian live-build files are historical scaffolding and must be replaced by the Archiso workflow before they are presented as the active build.
- `docs/` — architecture, decisions, design, performance and delivery roadmap.
- `app/` — legacy Android application source retained for history; not part of the active desktop OS target.
- `third_party/` — pinned external source dependencies.

## Development status

AURVYON is in early architecture and foundation work. The repository is being aligned with the Arch-based direction. No Arch ISO, installer, desktop session or hardware compatibility claim should be considered validated until it has been built and tested.
