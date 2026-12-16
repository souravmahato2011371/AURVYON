# AURVYON OS

**A new dimension of computing.**

AURVYON is a standalone Linux-based desktop operating system for x86_64 PCs and laptops. Its architecture is hybrid: the Linux kernel supplies hardware support, drivers, scheduling and memory management; AURVYON owns the desktop experience, system services, shell, compositor roadmap and product identity.

## Current development target

- Debian 13 Trixie base
- AMD64 / x86_64 desktop PCs
- Linux kernel and systemd
- Wayland display protocol
- Bootable hybrid live ISO built with Debian live-build
- labwc as a temporary bring-up compositor
- AURVYON-owned compositor and desktop shell as the target

The standalone distribution lives in `desktop/`. It is intentionally separate from the legacy Android application source, which is no longer the active product target.

## Build the first ISO

On a Debian 13 AMD64 build host, install the dependencies documented in [desktop/README.md](desktop/README.md), then run:

```sh
sudo bash ./desktop/scripts/build-iso.sh
```

The build produces a bootable live ISO. It does not install to or repartition the build machine. Test it in a virtual machine first.

## Architecture

See [docs/desktop-architecture.md](docs/desktop-architecture.md) for the system architecture and [docs/roadmap.md](docs/roadmap.md) for implementation milestones.

## Development principles

- Linux is the initial kernel foundation, not the definition of the AURVYON user experience.
- AURVYON owns its shell, compositor direction, session policy, settings, update workflow and system integration.
- Use established components to get the first image booting; replace temporary desktop components with AURVYON implementations through tested milestones.
- Prefer Rust for system services and compositor infrastructure, with narrowly scoped native dependencies.
- Do not claim hardware, graphics, installer or application compatibility without repeatable tests.
- Keep the legacy Android application intact as repository history; do not extend it as part of the desktop OS work.

## Status

The repository now contains the initial Debian live-build configuration and first-session desktop configuration. The ISO has not yet been built or boot-tested. This is an early development foundation, not a finished operating system.
