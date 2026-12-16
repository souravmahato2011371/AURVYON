# AURVYON Linux Distribution

This directory contains the native PC/laptop distribution build.

## First release target

- x86_64 UEFI desktop PCs and laptops
- Arch Linux rolling base
- Linux Zen default candidate and Linux LTS fallback
- systemd
- Wayland with Niri and XWayland support
- PipeWire, NetworkManager and BlueZ
- pacman for the operating system; Flatpak/Flathub for graphical apps

## Build the live ISO

Use an Arch Linux x86_64 build machine:

```sh
sudo pacman -S --needed archiso rust pkgconf gtk4 gtk4-layer-shell
sudo bash ./desktop/scripts/build-archiso.sh
```

The ISO is written to `desktop/out/`.

## Install AURVYON

The development live image includes an **Install AURVYON** action and the `aurvyon-installer` command. It opens the official Arch guided installer with AURVYON's package, kernel, audio, network and service defaults preselected.

The user must choose the target disk/partition layout and create their own account. The installer must show its own final confirmation before changing disks. The first development flow targets UEFI systems and uses systemd-boot.

The post-install setup script configures greetd/tuigreet, Niri and the Neo-Constructivist Pop Waybar panel. Network access is required for packages and the post-install configuration fetch.

**Important:** this is an early installer integration. It is not yet validated for real installs, dual-boot, encrypted partitions, recovery or a broad hardware matrix. Test in a disposable UEFI virtual machine first. Do not use on a computer containing important data until those tests pass.

## Validation required

- Successful clean Archiso build.
- UEFI boot and guided installation in a disposable virtual machine.
- Confirm installed system starts greetd, Niri, Waybar, audio and networking.
- Test both included kernels.
- Test real desktop and laptop hardware before claiming compatibility.
- Remove development-only credentials and harden the live session before public release.
