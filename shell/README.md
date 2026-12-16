# AURVYON Shell

AURVYON Shell is the native desktop interface layered over Niri.

## Current implementation

The current Rust + GTK 4 prototype builds a Wayland layer-shell top panel with the AURVYON wordmark, live local clock/date and an **Install AURVYON** action on the live image.

It is intentionally small. The launcher, contextual sidebar, system controls, notification center, workspace overview and Golden Ratio motion system remain to be implemented. Waybar is retained as the fallback and as the initial installed-session panel.

## Build

On Arch Linux:

```sh
sudo pacman -S --needed rust pkgconf gtk4 gtk4-layer-shell
cargo build --release --manifest-path shell/Cargo.toml
```

## Rules

- Run as the logged-in user, never as root.
- Keep Niri as the window/workspace authority during the first release.
- Use system APIs instead of privileged shell commands.
- Lazy-load optional surfaces and avoid idle polling.
- Respect reduced motion, keyboard navigation and screen readers.
- Keep the shell useful when optional services or hardware are unavailable.
