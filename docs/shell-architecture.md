# AURVYON Shell Architecture

## Goal

AURVYON Shell is the original desktop experience layered over Niri. It owns panels, the contextual sidebar, launcher, quick controls, notifications, workspace overview and shell settings. It does not replace the Linux kernel, systemd, Niri or application windows.

The first release should be small, fast to start, keyboard-accessible and useful without optional widgets.

## Initial technology choices

| Area | Initial choice | Reason |
|---|---|---|
| Language | Rust | Strong types, memory safety and good Linux integration |
| UI toolkit | GTK 4 through gtk-rs | Mature native widgets, accessibility and text infrastructure |
| Wayland panels | gtk4-layer-shell | Places panels and popovers as Wayland layer surfaces |
| Window/workspace control | Niri IPC | Keep Niri as the single authority for spatial window management |
| System integration | D-Bus and documented service APIs | Avoid shell-side privileged commands and duplicate managers |
| Theme | GTK CSS plus shared design tokens | One visual language across shell components |
| Configuration | Versioned TOML, validated before applying | Human-editable settings with safe defaults |

Niri implements the wlr-layer-shell protocol, making this approach suitable for the initial compositor. Keep a capability check and graceful fallback: the shell must not pretend a panel works if the compositor lacks a required protocol.

## Process boundaries

    AURVYON Shell (unprivileged user process)
      Panel · Launcher · Context Sidebar · Quick Controls
      Notifications UI · Workspace Overview · Shell Settings
                 |                       |
            Niri IPC                 D-Bus APIs
                 |                       |
              Niri              system services / portals
                                      |
                        NetworkManager · PipeWire · BlueZ
                        UPower · Polkit · AURVYON Performance

- The shell never runs as root.
- UI components request actions through supported APIs.
- Privileged work stays in narrowly scoped system services protected by Polkit.
- Niri remains responsible for window layout, focus and workspace state.
- Avoid shell code that shells out to arbitrary command strings.
- Do not duplicate NetworkManager, PipeWire, BlueZ or power-management daemons.

## Component plan

1. Top bar: AURVYON menu at the left, clock/date/calendar in the center, system status and quick controls at the right.
2. Launcher: searchable application launcher inspired by Reef's clarity, with original AURVYON layout and identity.
3. Context sidebar: on-demand surface for calendar, notifications, media, workspace overview and system status.
4. Quick controls: network, audio, Bluetooth, brightness and power actions through system APIs.
5. Workspace overview: Niri workspace and window information, with safe navigation and rearrangement actions.
6. Notifications: notification UI backed by the freedesktop notification service.
7. Settings: shell appearance, keyboard shortcuts, accessibility, profiles and privacy controls.

Optional modules are lazy-loaded. Closing a surface should release transient UI state and stop avoidable polling. A closed sidebar must not leave a hidden animation loop running.

## Golden Ratio motion

Golden Ratio is the AURVYON visual profile, not a CPU or battery policy.

- Motion describes opening, closing, focus, navigation and spatial change.
- Use a small shared set of timing and easing tokens.
- Animate only when a state changes; do not continuously animate idle UI.
- Respect system reduced-motion preferences.
- Adapt blur, shadows and decorative effects to GPU/system pressure.
- Preserve layout, contrast and interaction when effects are reduced.

## Performance budgets

Budgets are measurement gates, not marketing claims. Establish a reproducible baseline before setting final numeric limits.

Measure separately:
- shell process RSS and proportional set size (PSS);
- total graphical-session memory after settling;
- idle CPU and wakeups with all panels closed;
- top-bar and launcher interaction latency;
- GPU frame time while opening and moving surfaces;
- memory and CPU cost of each optional module.

A component that does not justify its idle cost should be event-driven, lazy-loaded or removed. Never hide resource usage by excluding helper processes from measurements.

## Security and privacy

- Treat Niri IPC and Wayland layer-shell access as powerful capabilities.
- Do not accept commands from unauthenticated network sources.
- Do not expose clipboard contents, window titles or notification bodies to telemetry.
- Network-fed widgets are opt-in and disclose their data source.
- Screen sharing should have a clear visible state and privacy-aware notification behavior.
- Use Polkit for privileged operations; never put passwords in shell configuration.

## First implementation milestones

### Shell 0 — Foundation
- Create a Rust workspace and build a minimal GTK4 application.
- Add a layer-shell capability check.
- Load shared theme tokens and provide a static top-bar surface.
- Add a graceful error/fallback path when layer-shell is unavailable.

### Shell 1 — Useful panel
- Implement the AURVYON menu, clock/date and status placeholders.
- Read time locally; no network service is needed for the clock.
- Add keyboard focus, screen-reader labels and high-contrast states.
- Verify multi-monitor behavior and fractional scaling.

### Shell 2 — Real controls
- Integrate Niri IPC and read-only workspace state first.
- Add D-Bus integrations one at a time.
- Add explicit error, disconnected and unsupported-device states.

### Shell 3 — Context and motion
- Add the on-demand contextual sidebar and launcher.
- Implement Golden Ratio motion with reduced-motion support.
- Profile idle cost and interaction latency before enabling optional modules by default.

## Validation rule

A screenshot or successful compilation does not prove that the shell works. Each milestone requires a running Niri session, real input tests, keyboard accessibility checks, multi-monitor testing and resource measurements. Keep Waybar as a temporary live-image fallback until the AURVYON panel passes those tests.
