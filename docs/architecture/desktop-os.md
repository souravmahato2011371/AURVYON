# AURVYON Desktop OS Architecture

## Product boundary

AURVYON Desktop is a standalone PC operating system. It is a sibling product to the existing Android AURVYON application, not a replacement for that application. Shared branding and selected user-space components are welcome; Android-only runtime code must not become a dependency of the PC boot path.

## Hybrid foundation

AURVYON uses the Linux kernel and mature hardware-facing services while owning the user-facing desktop and session experience.

| Area | Foundation / ownership |
| --- | --- |
| Kernel and drivers | Upstream Linux kernel and distribution hardware enablement |
| Boot and service supervision | systemd |
| Graphics drivers | Mesa, DRM/KMS and upstream GPU drivers |
| Audio | PipeWire and WirePlumber |
| Network | NetworkManager |
| Input | libinput and xkbcommon |
| Display protocol | Wayland |
| Compositor | AURVYON-owned implementation |
| Desktop shell | AURVYON-owned implementation |
| Session lifecycle | AURVYON-owned Rust service |
| Settings and control center | AURVYON-owned applications/services |
| Legacy application compatibility | Xwayland, enabled only after native Wayland is stable |
| Applications | AURVYON applications plus standard Linux application formats |

## Process architecture

```text
UEFI / firmware
  -> Linux kernel + initramfs
  -> systemd (PID 1)
  -> display manager / login
  -> aurvyon-session (user service)
       -> aurvyon-compositor
            -> Wayland clients
       -> aurvyon-shell
       -> AURVYON session services
```

The compositor owns DRM/KMS access through the supported logind/seat integration, input device access through libinput, and presentation through Mesa/EGL. The shell is a Wayland client and does not own display hardware.

The initial compositor will be a small, original Wayland server. Focused Wayland protocol and platform libraries are allowed after license, maintenance and distribution review. Do not use Smithay, copy Local Desktop, or embed another full compositor framework.

## Security model

- Normal desktop applications run as the logged-in unprivileged user.
- Privileged operations go through narrowly scoped system services with explicit authorization.
- The compositor and shell do not run as root.
- Session sockets live under the user's mode-0700 runtime directory.
- No remote display listener is enabled by default.
- Updates are signed and verified before installation.
- Secrets are stored through the desktop keyring, not in environment files or logs.

## Implementation milestones

### D0 — Repository foundation (started)
- Separate the PC OS source tree from Android app source.
- Add a Rust workspace and session supervisor.
- Add a systemd user-session unit and build/test instructions.

### D1 — Reproducible developer image
- Choose a reproducible Debian-based image pipeline.
- Build x86_64 boot media with kernel, firmware, systemd, Mesa, PipeWire, NetworkManager, libinput and diagnostic tools.
- Boot in QEMU/OVMF and capture serial + graphical logs.

### D2 — Native compositor bring-up
- Create an AURVYON-owned Wayland display and socket.
- Implement wl_compositor, wl_shm, wl_output, wl_seat and xdg-shell minimum lifecycle.
- Add protocol conformance tests and a tiny test client.
- Render shared-memory buffers first; add accelerated buffer paths only after format/synchronization validation.

### D3 — Shell MVP
- Implement background, panel, launcher, window switcher, notifications and session controls as Wayland clients.
- Add keyboard navigation and accessibility baseline.

### D4 — Hardware and session integration
- Add logind/seat, libinput, xkbcommon, Mesa/EGL, PipeWire and NetworkManager integration.
- Test suspend/resume, multi-monitor, HiDPI, hotplug, audio and networking.

### D5 — Installer and update system
- Add partitioning and installation with explicit destructive-action confirmation.
- Add signed, rollback-capable system updates and recovery media.

### D6 — Beta readiness
- Test on real x86_64 hardware, then validate aarch64.
- Publish hardware compatibility, known limitations and recovery instructions.

## Architecture decision records

- **ADR-001:** Linux kernel + curated userspace, with AURVYON-owned shell/compositor/session.
- **ADR-002:** x86_64 first; aarch64 follows once the desktop stack is stable.
- **ADR-003:** No Smithay and no copied Local Desktop implementation.
- **ADR-004:** Wayland native-first; Xwayland is a compatibility layer, not the primary session.
