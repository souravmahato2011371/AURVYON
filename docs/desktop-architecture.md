# AURVYON Desktop Architecture

## Product boundary

AURVYON is a standalone Linux distribution for x86_64 desktop PCs and laptops. Android application support is an optional desktop capability; AURVYON is not an Android phone OS.

## Layered architecture

```text
AURVYON EXPERIENCE
  AURVYON Shell · launcher · contextual sidebar · settings · notifications
  Golden Ratio motion system · AURVYON Store
  Optional Android app integration
                         |
AURVYON SESSION & SYSTEM SERVICES
  Session lifecycle · Performance Manager · update/recovery integration
  Hardware discovery · permissions · system status · logging
  Android lifecycle and desktop integration (Waydroid, optional)
                         |
OPTIONAL ANDROID RUNTIME
  Waydroid · Android userspace · LXC · Binder
                         |
WAYLAND DESKTOP
  Niri (initial compositor/window manager) · XWayland compatibility
                         |
LINUX USERSPACE
  Arch Linux · systemd · D-Bus · PipeWire · NetworkManager · BlueZ
  Flatpak runtime · pacman-managed base system
                         |
LINUX KERNEL
  Linux Zen (planned default) · Linux LTS fallback
                         |
HARDWARE
  x86_64 CPU · GPU · storage · display · input · network · audio
```

## Foundation choices

| Layer | Initial choice | Notes |
|---|---|---|
| Distribution | Arch Linux | Rolling release; signed packages and controlled update policy are essential |
| Architecture | x86_64 | Initial release target |
| Kernel | Linux Zen | Default candidate; compare against LTS on representative hardware |
| Recovery kernel | Linux LTS | Diagnosis and fallback |
| Init/services | systemd | Established service boundaries |
| Display | Wayland + XWayland | Native Wayland with legacy X11 compatibility |
| Compositor | Niri | Initial spatial desktop foundation |
| Audio | PipeWire | Integrate controls through supported APIs |
| Networking | NetworkManager | Single network manager |
| Bluetooth | BlueZ | Expose state and controls through supported interfaces |
| System packages | pacman | Base OS and system-level packages |
| GUI applications | Flatpak/Flathub | Show origin, permissions and update status |
| Android apps | Waydroid (optional) | Android userspace in a container; requires Wayland and Binder; not installed or started by default |
| Filesystem | Btrfs | Planned compression and Snapper integration; installer must validate layout |

## Android application support

Waydroid is the selected optional Android runtime. It shares the host Linux kernel through Binder and runs Android userspace in a container; it is not a full hardware-virtualized Android VM.

AURVYON's integration layer will manage optional installation, prerequisite checks, container lifecycle, desktop app entries and user-controlled sharing. It must not silently initialize Android or start its container at boot. The default setup should be Google-free, with any Google-services image requiring a separate explicit choice.

Binder availability must be checked on the running kernel. Linux Zen is the first qualification target; Linux LTS must be tested independently. Android app compatibility is limited by CPU architecture, GPU drivers, Google-services dependencies, DRM and hardware-specific APIs. No universal APK compatibility claim is permitted. See [Android layer design](android-layer.md).

## Desktop interaction model

- **Context:** a configurable sidebar brings relevant system and workspace information into one consistent place.
- **Relevance:** widgets and notifications appear when useful; inactive modules should not poll or consume unnecessary resources.
- **Flexibility:** panels and components adapt to display size, scaling, touch, ultrawide layouts and multiple monitors.
- **Spatial:** windows and workspaces are organized spatially with keyboard, pointer and touchpad controls.
- **Considered components:** shared rules for typography, spacing, color, icons, surfaces, focus and accessibility.
- **Meaningful motion:** animations communicate state and spatial change, adapt to system load and respect reduced motion.

## Profiles and control planes

The installer asks whether the target is a laptop or desktop. Hardware detection may recommend a device type, but the user chooses.

- Laptop: Eco-friendly, Balanced, Performance and Golden Ratio.
- Desktop PC: Minimal, Performance and Golden Ratio.

The profile UI maps to two independent control planes:

1. **Resource policy:** CPU/device power, background work, memory pressure behavior and service activation.
2. **Visual policy:** animation, transitions, rendering effects and visual fidelity.

Golden Ratio selects the visual policy; it is not a power mode. It must not override battery preferences or thermal safety.

## Performance and memory

The objective is maximum useful memory for applications with minimum necessary OS overhead—not an unsafe race to a headline idle-RAM number.

- Start from a minimal Arch package set and avoid duplicate desktop environments.
- Start only essential services; activate optional integrations on demand.
- Lazy-load sidebar widgets and avoid constant background polling.
- Keep Waydroid optional and stopped when unused; Android userspace must not consume idle RAM on systems where the user did not request it.
- Prefer lightweight native components for core shell functions.
- Evaluate ZRAM, PSI-based memory-pressure awareness and sensible reclaim behavior.
- Measure settled graphical-session memory, startup, app launch, battery drain and multitasking on named hardware.
- Distinguish resident memory, reclaimable cache, shared memory and process totals in benchmarks.
- Never disable security or thermal protections to improve a benchmark.

## Privilege and security model

- The desktop and apps run as the unprivileged logged-in user.
- Machine-level operations belong to narrowly scoped system services.
- Privileged actions use authenticated D-Bus/Polkit boundaries where appropriate.
- Package operations verify signatures and show package source.
- Telemetry is off by default; diagnostics require opt-in.
- Installer operations preview destructive changes and require explicit confirmation.
- Snapshots support rollback but are not a substitute for backups.
- Android container integration does not grant broad host filesystem access by default; shared resources require explicit user consent.

## Boot and session sequence

1. UEFI firmware starts the bootloader.
2. Linux kernel and initramfs initialize hardware and mount root.
3. systemd starts system services.
4. greetd/tuigreet starts a login session.
5. Niri starts as the Wayland compositor.
6. Waybar and Mako provide the initial panel and notifications.
7. Applications connect to the Wayland session.
8. Waydroid starts only when explicitly requested or when the user launches an Android app and its prerequisites pass.

The initial Archiso image and guided installation flow must be validated before replacing Niri or building a custom installer.

## Repository boundaries

- `desktop/archiso/` — Archiso profile, package lists and live-session integration.
- `desktop/installer/` — default installed-system configuration.
- `desktop/scripts/` — image build and installed-system setup scripts.
- `shell/` — native AURVYON shell.
- `docs/` — architecture, decisions, design and validation requirements.

## Validation boundary

The Archiso workflow is the active build path. The live ISO and guided installer are development components until builds, virtual-machine installs and hardware tests have passed.
