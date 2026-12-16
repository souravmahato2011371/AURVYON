# AURVYON Desktop OS

This directory is being migrated from an earlier Debian live-build experiment to the active Arch Linux + Archiso target.

## Active target

- Arch Linux, x86_64 first
- Linux Zen planned as the default kernel; Linux LTS fallback
- systemd
- Wayland with Niri as the initial compositor/window manager
- PipeWire, NetworkManager and BlueZ
- Flatpak/Flathub for graphical applications; pacman for the base system

## Important status

The scripts and configuration currently present in this directory were written for the earlier Debian live-build approach. They are **not** the active AURVYON build workflow and must not be used as evidence that an Arch ISO can be produced.

The next implementation step is to add a reviewed Archiso profile, package manifest and reproducible build script. Until that work is committed and tested, there is no validated AURVYON ISO build.

## Safety and development

- Preserve the legacy Android application source outside the active desktop build.
- Do not run disk partitioning or installation operations as part of ISO creation.
- Test live images in a virtual machine before using removable media.
- Keep build inputs traceable and document package sources.
- A successful ISO build is not proof of hardware compatibility.
