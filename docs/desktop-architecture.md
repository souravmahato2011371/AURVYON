# AURVYON Desktop Architecture

## Product boundary

AURVYON is a standalone desktop operating system for x86_64 PCs and laptops. Android is not the host platform. The legacy Android application remains in the repository as historical source and is outside the active desktop build.

## Layered architecture

```text
AURVYON EXPERIENCE
  AURVYON Shell · launcher · contextual sidebar · settings · notifications
  Golden Ratio motion system · AURVYON Store
                         |
AURVYON SESSION & SYSTEM SERVICES
  Session lifecycle · Performance Manager · update/recovery integration
  Hardware discovery · permissions · system status · logging
                         |
WAYLAND DESKTOP
  Niri (initial compositor/window manager) · XWayland compatibility
  Future AURVYON compositor based on Smithay, if justified
                         |
LINUX USERSPACE
  Arch Linux · systemd · D-Bus · PipeWire · NetworkManager · BlueZ
  Flatpak runtime · pacman-managed base system
                         |
LINUX KERNEL
  Linux Zen (planned default) · Linux LTS fallback
  Scheduling · memory · filesystems · device drivers · security
                         |
HARDWARE
  x86_64 CPU · GPU · storage · display · input · network · audio
```

## Foundation choices

| Layer | Initial direction | Notes |
|---|---|---|
| Distribution | Arch Linux | Rolling release; signed packages and controlled update policy are essential |
| Architecture | x86_64 | ARM64 only after hardware and boot qualification |
| Kernel | Linux Zen | Planned default; compare against LTS on representative hardware |
| Recovery kernel | Linux LTS | Keep available for diagnosis and fallback |
| Init/services | systemd | Use established system and user service boundaries |
| Display | Wayland + XWayland | Native Wayland with legacy X11 compatibility |
| Compositor | Niri | Initial spatial desktop foundation |
| Future compositor | Rust + Smithay | Only after MVP; require protocol and performance evidence |
| Audio | PipeWire | Integrate controls through supported APIs |
| Networking | NetworkManager | Avoid a second competing network manager |
| Bluetooth | BlueZ | Expose status and controls through supported interfaces |
| System packages | pacman | Base OS and system-level packages |
| GUI applications | Flatpak/Flathub | Show origin, permissions and update status |
| Filesystem | Btrfs | Planned compression and Snapper integration; installer must validate layout |

## Why hybrid

The Linux kernel provides mature hardware support, drivers, scheduling, memory management and security infrastructure. Replacing it would divert the project into recreating years of upstream work.

AURVYON's originality belongs in the desktop experience and system integration: shell, launcher, spatial workflows, contextual sidebar, settings, performance policies, application management, installer and recovery. Kernel changes remain possible when a measured need justifies them.

## Desktop interaction model

- **Context:** a configurable sidebar brings relevant system and workspace information into one consistent place.
- **Relevance:** widgets and notifications appear when useful; inactive modules should not poll or consume resources unnecessarily.
- **Flexibility:** panels and components adapt to screen size, scaling, touch, ultrawide layouts and multiple monitors.
- **Spatial:** windows and workspaces are organized spatially, with keyboard, pointer and touchpad controls.
- **Considered components:** shared rules for typography, spacing, color, icons, surfaces, focus and accessibility.
- **Meaningful motion:** animations communicate state and spatial change; they are adaptive and support reduced motion.

The design reference is inspiration, not a source of copied code, assets or branding. AURVYON's identity is Neo-Constructivist Pop, not a macOS imitation.

## Profiles and control planes

The installer asks whether the target is a laptop or desktop. Hardware detection may recommend a device type, but the user chooses.

- Laptop: Eco-friendly, Balanced, Performance, Golden Ratio.
- Desktop: Minimal, Performance, Golden Ratio.

The profile UI maps to two independent control planes:

1. **Resource policy:** CPU/device power, background work, memory pressure behavior and service activation.
2. **Visual policy:** animation, transitions, rendering effects and visual fidelity.

Golden Ratio selects the visual policy; it is not a power mode. The laptop Golden Ratio preset uses a sensible resource baseline and never overrides thermal safety. Users can change resource and visual settings later.

## Performance and memory

The objective is maximum useful memory for applications with minimum necessary OS overhead—not an unsafe race to a headline idle-RAM number.

- Start from a minimal Arch package set and avoid duplicate desktop environments.
- Start only essential services; activate optional integrations on demand.
- Lazy-load sidebar widgets and avoid constant background polling.
- Prefer lightweight native components for core shell functions.
- Evaluate ZRAM, PSI-based memory-pressure awareness and sensible reclaim behavior.
- Measure settled graphical-session memory, startup, app launch, battery drain and multitasking on named hardware.
- Distinguish resident memory, reclaimable cache, shared memory and process totals in benchmarks.
- Never disable security or thermal protections to improve a benchmark.

Any idle-memory target is provisional until the measurement method and supported hardware are published.

## Privilege and security model

- Desktop applications and the shell run as the unprivileged logged-in user.
- Machine-level operations belong to narrowly scoped system services.
- Privileged actions use authenticated D-Bus/Polkit boundaries where appropriate.
- Package operations verify signatures and show package source.
- Telemetry is off by default; diagnostics require opt-in.
- Installer operations preview destructive changes and require explicit confirmation.
- Snapshots support rollback but are not a substitute for backups.

## Boot and session sequence

1. UEFI firmware starts the bootloader.
2. Linux kernel and initramfs initialize hardware and mount the root filesystem.
3. systemd starts system services.
4. The display/login manager starts the selected user session.
5. Niri starts as the initial Wayland compositor.
6. AURVYON Shell and user services start on demand.
7. Applications connect to the Wayland session.

The initial Archiso image and graphical session must be implemented and tested before adding an installer or replacing Niri.

## Repository boundaries

- `desktop/` — Archiso profile, package lists, image scripts and desktop integration.
- `crates/` (planned) — Rust services and shared system libraries.
- `shell/` (planned) — AURVYON Shell and launcher.
- `docs/` — architecture, decisions, design and validation requirements.
- `app/` — legacy Android source, not part of the active desktop OS build.

## Validation boundary

The previous Debian live-build files are historical scaffolding. The Archiso workflow has not yet been established. No AURVYON ISO, installer, desktop session, profile controller, performance target or hardware compatibility claim is validated until it is built and tested.
