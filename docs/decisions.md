# AURVYON OS — Architecture Decisions

| ID | Decision | Status |
|---|---|---|
| D-001 | AURVYON is a standalone Linux distribution for PCs and laptops. | Accepted |
| D-002 | x86_64 is the first supported architecture. | Accepted |
| D-003 | Arch Linux is the distribution base. | Accepted |
| D-004 | Linux kernel provides the hardware and core OS foundation; AURVYON builds the desktop and integration. | Accepted |
| D-005 | Linux Zen is the default candidate; Linux LTS is the fallback/recovery option. | Accepted; hardware validation required |
| D-006 | systemd is the service manager. | Accepted |
| D-007 | Wayland is the native display protocol; XWayland supports legacy X11 applications. | Accepted |
| D-008 | Niri is the initial compositor/window manager. | Accepted |
| D-009 | A Rust + Smithay compositor is a future option, not an MVP dependency. | Accepted |
| D-010 | PipeWire provides audio; NetworkManager provides networking; BlueZ provides Bluetooth. | Accepted |
| D-011 | Flatpak/Flathub is the primary graphical application channel; pacman manages system packages. | Accepted |
| D-012 | AURVYON Store should present package sources, permissions and update status clearly. | Planned |
| D-013 | Btrfs with compression and Snapper snapshots/rollback is the planned recovery foundation. | Planned |
| D-014 | No telemetry by default; diagnostics are opt-in and services follow least privilege. | Accepted |
| D-015 | The first milestone is a reproducible Archiso live image. | Accepted |
| D-016 | Destructive installation and partition operations require explicit informed confirmation. | Mandatory |
| D-017 | Hardware and application compatibility claims require repeatable tests. | Mandatory |
| D-018 | The product target is x86_64 desktop PCs and laptops only. | Accepted |
| D-019 | The visual identity is Neo-Constructivist Pop; do not copy other projects' assets or branding. | Accepted |
| D-020 | Golden Ratio is a visual/animation profile, independent from resource and power policy. | Accepted |

## Device and experience profiles

- Laptop: Eco-friendly, Balanced, Performance and Golden Ratio.
- Desktop PC: Minimal, Performance and Golden Ratio.
- There is no Normal profile.
- Golden Ratio selects the signature visual experience. It must not silently force maximum CPU usage or override a user's battery policy.
- Resource policy and visual quality remain separate internally; visual effects adapt to system load and respect reduced-motion accessibility.
