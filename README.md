# AURVYON OS

**A new dimension of computing.**

AURVYON is developed for two complementary targets: a browser-accessible desktop experience for development and use without a bootable PC, and a native Arch Linux desktop operating system for x86_64 PCs and laptops. Both share an original experience built around spatial interaction, expressive Neo-Constructivist Pop design, practical customization, privacy and efficient resource use.

## Two development targets\n\n- **AURVYON Browser:** the interactive web desktop in `preview/`, including an optional Unkernel-powered Linux Lab launched on demand. It is the immediate development/testing surface. Unkernel is a browser-hosted Linux guest, not the native OS kernel.\n- **AURVYON OS:** the real, bootable Arch Linux system described below. It requires ISO builds, virtual-machine boot tests and eventually physical-hardware validation.\n\nThe browser preview simulates host system controls; its Linux Lab runs in an isolated browser frame and cannot boot a PC, access all host hardware or prove native OS performance. A GitHub Pages workflow is included; enable **Settings → Pages → Build and deployment → GitHub Actions** to publish the preview. See [the dual-target architecture](docs/dual-target-architecture.md).\n\n## Native OS platform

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

AURVYON is in early development. The browser preview is a prototype; its hardware/system controls are simulated. The native Arch target and any Unkernel integration remain under development. No bootable ISO, installer, desktop session, Unkernel integration or hardware compatibility claim should be considered validated until built and tested.
