# AURVYON Desktop OS

A standalone Linux desktop operating system, developed alongside (not in place of) the existing Android AURVYON application.

## Product direction

- **Targets:** x86_64 first; aarch64 as a supported follow-on target.
- **Foundation:** hybrid Linux userspace with an AURVYON-owned desktop shell and compositor.
- **Base system:** Linux kernel, systemd, Mesa, PipeWire, NetworkManager, libinput, xkbcommon and standard Linux hardware enablement.
- **AURVYON-owned components:** session supervisor, compositor, shell, settings service, notification center, launcher and first-party applications.
- **Language policy:** Rust for system components; UI toolkit selection is isolated behind the shell/application layer.

The compositor is an original AURVYON implementation. This project does not copy Local Desktop and does not depend on Smithay or another full compositor framework. Focused protocol/platform libraries may be used after license, maintenance and platform review.

## Current implementation

The first implementation slice is the Rust session supervisor in `crates/aurvyon-session`. It validates the graphical session environment, starts the compositor, waits for its Wayland socket, then starts the shell. If the shell exits, the supervisor shuts down the compositor.

This is an early foundation, not a bootable ISO yet. Image-building, installer, compositor, shell and hardware validation remain subsequent milestones.

## Build

Requires Rust stable and a Linux development environment.

```sh
cargo build --workspace --release
cargo test --workspace
cargo run -p aurvyon-session -- --check
```

For a local integration run, place `aurvyon-compositor` and `aurvyon-shell` on `PATH`, and set `XDG_RUNTIME_DIR` and `WAYLAND_DISPLAY` to the compositor's private runtime socket.

## Repository layout

- `crates/aurvyon-session` — session lifecycle and process supervision.
- `systemd/` — user-session unit.
- `config/` — default session configuration.
- `docs/architecture/desktop-os.md` — architecture and milestone plan.
