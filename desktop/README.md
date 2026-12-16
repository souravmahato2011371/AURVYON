# AURVYON Linux Distribution

This directory contains the native PC/laptop Linux distribution build. The active base is Arch Linux; the old Debian live-build scaffold has been removed.

## Current target

- x86_64 desktop PCs and laptops
- Arch Linux rolling base
- Linux Zen default candidate and Linux LTS fallback
- systemd
- Wayland with Niri and XWayland
- PipeWire, NetworkManager and BlueZ
- pacman for the operating system; Flatpak/Flathub for graphical applications

## Build the development ISO

Use an Arch Linux x86_64 build machine. Install the build dependencies:

```sh
sudo pacman -S --needed archiso rust pkgconf gtk4 gtk4-layer-shell
sudo bash ./desktop/scripts/build-archiso.sh
```

The script compiles the native shell, stages it into the Archiso profile and builds the image. The ISO is written to `desktop/out/`. The temporary build directory defaults to `/var/tmp/aurvyon-archiso-work` and can be changed with `AURVYON_ARCHISO_WORK_DIR`.

## What this image is

The current target is a **live development image** for boot testing. It is not a disk installer and must not be used as a finished distribution release. The live-session account and temporary permissions are for disposable testing media only.

## Validation required

- Build successfully from a clean Arch Linux environment.
- Boot in UEFI virtual machines.
- Validate both included kernels.
- Verify Niri session startup, keyboard, pointer, graphics, networking, audio and Bluetooth.
- Test on real desktop and laptop hardware.
- Review live-session security and remove all development-only credentials before release.
- Build and test the guided installer, partitioning, encryption and recovery workflow before offering installation.
