# AURVYON OS — Architecture Decisions

This file records active decisions for the standalone desktop operating system. Earlier Android-first decisions are retained in Git history but are superseded for the active product direction.

| ID | Decision | Status |
|---|---|---|
| D-001 | The active product is a standalone desktop OS for PCs and laptops. | Accepted |
| D-002 | The initial supported architecture is AMD64 / x86_64. | Accepted |
| D-003 | Debian 13 Trixie is the initial distribution base. | Accepted |
| D-004 | Linux is the initial kernel foundation; AURVYON owns the user experience and system architecture above it. | Accepted |
| D-005 | systemd is the initial service manager. | Accepted |
| D-006 | Wayland is the native display protocol. | Accepted |
| D-007 | labwc is temporary bring-up infrastructure, not the final AURVYON compositor. | Accepted |
| D-008 | AURVYON will develop and maintain its own compositor and desktop shell. | Accepted |
| D-009 | Rust is the preferred language for core system services and compositor infrastructure. | Accepted |
| D-010 | The first deliverable is a reproducible bootable live ISO, not an installer. | Accepted |
| D-011 | Destructive installation and partition operations must require explicit informed confirmation. | Mandatory |
| D-012 | Hardware and application compatibility claims require repeatable tests. | Mandatory |
| D-013 | The existing Android application source is retained as legacy repository history and is not the active development target. | Accepted |

## Superseded direction

The earlier decisions describing Android as the primary host, PRoot as the Linux runtime, Debian ARM64 guest userspace, APK-first delivery, and Android-native UI are no longer active product requirements. Their source code and historical documentation are preserved; they must not constrain the standalone desktop architecture.

## Technical principles

- Prefer upstream Linux drivers and kernel interfaces over maintaining hardware drivers ourselves.
- Keep the system bootable and useful at each milestone.
- Separate the compositor, shell, session supervisor and privileged system services.
- Keep privileged interfaces narrow, authenticated and auditable.
- Build reproducibly and pin release inputs.
- Do not treat a successful build as proof of hardware compatibility.
