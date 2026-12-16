# AURVYON Desktop Architecture

## Product boundary

AURVYON is a standalone desktop operating system for x86_64 PCs and laptops. Android is not the host platform. The old Android application remains in the repository as historical source and is outside the active build.

## Layered architecture

```text
AURVYON EXPERIENCE
  Desktop shell · launcher · settings · notifications · app center
                         |
AURVYON SESSION
  Session supervisor · user session · startup · shutdown · recovery
                         |
AURVYON SYSTEM SERVICES
  Settings APIs · network/audio integration · power · update · logging
                         |
WAYLAND DISPLAY STACK
  AURVYON compositor (target) · Xwayland compatibility
                         |
LINUX USERSPACE
  Debian 13 Trixie · systemd · D-Bus · PipeWire · NetworkManager
                         |
LINUX KERNEL
  Scheduling · memory · filesystems · device drivers · security
                         |
HARDWARE
  x86_64 CPU · GPU · storage · display · input · networking · audio
```

## Foundation choices

| Layer | Initial implementation | Long-term ownership |
|---|---|---|
| Distribution | Debian 13 Trixie | AURVYON image and repository policy |
| Architecture | AMD64 / x86_64 | Additional architectures after qualification |
| Kernel | Debian Linux kernel | Linux kernel initially; custom patches only when justified |
| Init/services | systemd | AURVYON service definitions and management APIs |
| Display protocol | Wayland | Wayland |
| Compositor | labwc for first boot | AURVYON-owned compositor |
| Shell/panel | Initial Waybar configuration | AURVYON shell |
| Audio | PipeWire + WirePlumber | AURVYON settings and policy integration |
| Networking | NetworkManager | AURVYON settings and policy integration |
| Core services | Rust is preferred | AURVYON-maintained services |

## Why hybrid

The Linux kernel already provides broad CPU, GPU, storage, networking, power and input support. Replacing it now would delay a useful OS for years and force the project to recreate mature driver and security work.

AURVYON's originality belongs above the kernel: the compositor, shell, session model, settings, system services, application experience, update policy and recovery experience. Kernel work remains possible later as isolated, justified contributions; it is not a prerequisite for owning the OS.

## Boot sequence

1. UEFI or legacy firmware loads the bootloader from the ISO or installed disk.
2. Linux kernel and initramfs start.
3. systemd brings up the live or installed system.
4. greetd starts the graphical login/session boundary.
5. The AURVYON user session starts the compositor.
6. The shell and system-status services start inside the user session.
7. Applications connect to the Wayland compositor and user services.

The first live image uses labwc as temporary bring-up infrastructure. The AURVYON compositor replaces it only after protocol, rendering, input and lifecycle tests pass.

## Privilege and security model

- Normal desktop applications run as the logged-in unprivileged user.
- systemd system services own machine-level operations.
- Privileged actions use narrow D-Bus or Polkit-authorized interfaces.
- The shell does not run as root.
- Package installation and system updates require authorization and signature verification.
- Installer operations must preview destructive changes and require explicit confirmation.
- The live ISO is a test environment; it is not an installed-system security claim.

## Repository layout

- `desktop/` — live-build configuration, image scripts and initial desktop session.
- `desktop/core/` — future Rust system services and compositor workspace.
- `docs/desktop-architecture.md` — active architecture.
- `docs/roadmap.md` — implementation milestones.
- Existing `app/` and Android-specific documents — legacy source retained for history, not active product work.

## Current validation boundary

The live-build configuration has been committed, but no ISO build or boot test has yet been performed. Package availability, greetd autologin, graphics acceleration, audio, networking and input must be verified on a clean build and in virtual machines before calling the first image functional.
