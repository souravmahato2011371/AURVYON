# AURVYON Desktop OS

The active desktop build uses an Archiso profile under desktop/archiso/. The earlier Debian live-build configuration is retained only as historical scaffolding.

## First live-image target

- Arch Linux, x86_64
- Linux Zen and Linux LTS kernels included for testing
- systemd and Wayland with Niri
- Initial AURVYON Shell panel built with Rust, GTK 4 and gtk4-layer-shell
- Waybar retained as a fallback if the AURVYON panel exits
- PipeWire, NetworkManager and BlueZ
- Flatpak-ready foundation; a complete AURVYON Store is not implemented yet

## Build locally

Use an Arch Linux x86_64 build machine. Install the image builder and shell development dependencies:

```sh
sudo pacman -S --needed archiso rust pkgconf gtk4 gtk4-layer-shell
sudo bash ./desktop/scripts/build-archiso.sh
```

The build compiles the shell, stages its binary into the live-image profile, then runs Archiso. The ISO is written to desktop/out/. The temporary build tree is stored under /var/tmp/aurvyon-archiso-work by default. Override it with AURVYON_ARCHISO_WORK_DIR if needed.

The old command remains a compatibility entry point:

```sh
sudo bash ./desktop/scripts/build-iso.sh
```

## AURVYON Shell status

The first Rust/GTK4 panel prototype provides the AURVYON wordmark, a local clock/date and clearly labelled placeholder status indicators. It is not yet a complete desktop shell: device controls, launcher integration, contextual sidebar, workspace overview, notifications and Golden Ratio motion are still pending. Waybar is retained as a fallback.

The shell architecture and component boundaries are documented in docs/shell-architecture.md.

## GitHub Actions

The Archiso workflow builds the shell and live image inside an Arch Linux container, then uploads the ISO as a short-lived workflow artifact. A workflow run must complete successfully before an ISO can be considered built.

## Live-session notes

The image uses a temporary root autologin on tty1 to create and enter an unprivileged aurvyon desktop account. The live account password is aurvyon; this is for disposable testing media only and must never be reused for an installed system. The first login starts Niri and the panel wrapper.

This is a live test image, **not an installer**. It does not repartition or install to a disk. Do not treat it as a finished or hardware-qualified operating system.

## Validation still required

- Confirm the Rust shell compiles against the Arch GTK libraries.
- Confirm the Archiso build succeeds from a clean Arch environment.
- Boot in UEFI virtual machines and verify the live account/session.
- Verify Niri, keyboard, pointer, display, audio and network.
- Check both included kernels can boot.
- Inspect the ISO package list and resulting image size.
- Test on physical hardware before claiming compatibility.
