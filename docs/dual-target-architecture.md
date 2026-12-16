# AURVYON Dual-Target Architecture

AURVYON is developed for two environments: a browser-accessible experience and a native, bootable Linux operating system. They share product identity and design principles, but they are not the same runtime.

## Targets

### 1. AURVYON Browser

Purpose: let development and testing continue from a browser without requiring a spare PC or bootable USB.

- Entry point: `preview/index.html`, with its CSS and JavaScript assets.
- Runtime: ordinary modern browser APIs.
- First milestone: a polished, interactive desktop prototype using simulated system state.
- Later milestone: optional Unkernel integration for browser-hosted Linux experiments, subject to its current SDK, browser compatibility, resource requirements and security model.
- Browser limitations: it cannot directly control host hardware, boot the computer, load normal Linux kernel drivers, or faithfully benchmark native graphics, power and memory behavior.
- Any simulated Wi-Fi, battery, audio, brightness, system settings or performance values must be labelled as simulated until connected to a real supported API.

Unkernel is an optional browser-hosted Linux execution environment. It is not the native AURVYON kernel, not a replacement for Arch Linux, and not required for the desktop preview to work.

### 2. AURVYON OS

Purpose: the real operating system installed or booted on x86_64 desktops and laptops.

- Base: Arch Linux.
- Kernel direction: Linux Zen default candidate, Linux LTS recovery/fallback.
- Init: systemd.
- Display: Wayland; Niri is the initial compositor.
- Shell and system services: native Linux processes, with Rust used where appropriate.
- Installer, drivers, networking, audio, power management, storage, updates and recovery operate against actual hardware and Linux interfaces.
- This target must be built as an ISO and tested in virtual machines and on physical hardware before being called boot-ready.

## Shared product layer

Both targets should share:
- Neo-Constructivist Pop visual identity and AURVYON design tokens.
- Information architecture: launcher, contextual sidebar, windows, quick settings and workspace concepts.
- Interaction principles: Context, Relevance, Flexibility and Spatial.
- Golden Ratio as the signature visual/animation experience, separate from resource and power policies.
- Accessibility, keyboard navigation, responsive layout and reduced-motion behavior.

The browser implementation may be used as a visual and interaction reference for the native shell, but browser code is not automatically native shell code. Keep shared design tokens and documented interaction contracts portable; implement platform-specific behavior separately.

## Repository layout

- `preview/` — browser desktop prototype.
- `browser/` — future browser-target integration and Unkernel adapter, kept separate from the static preview.
- `desktop/` — Archiso profile, native shell and bootable OS implementation.
- `shell/` — native AURVYON shell prototype.
- `docs/` — architecture, design and delivery decisions.
- `app/` — legacy Android source, retained but outside the active targets.

## Delivery order

1. Keep the browser preview usable and improve its real interactions.
2. Establish shared design tokens and interaction specifications.
3. Add Unkernel as an isolated, optional browser experiment only after validating its upstream project and supported integration API.
4. Continue the Archiso and native shell work in parallel through CI.
5. Test the native ISO in a virtual machine; then validate on physical PCs when hardware becomes available.
6. Clearly label what is simulated, built, boot-tested and hardware-tested.

## Quality gates

- Browser: HTML/CSS/JavaScript checks, accessibility checks, responsive testing and browser compatibility.
- Unkernel: upstream version pinning, license review, SDK/API validation, isolation review and explicit resource limits.
- Native OS: reproducible Archiso build, package and service validation, boot test in a VM, installer tests, rollback tests and hardware qualification.
- Performance claims must identify the machine, profile, workload and measurement method. Browser performance must not be presented as native OS performance.
