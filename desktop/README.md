# AURVYON Desktop OS

AURVYON Desktop is the standalone PC operating-system distribution in this repository. It is separate from the retired Android application direction.

## First bring-up target

- Debian 13 Trixie
- AMD64 / x86_64
- Debian Linux kernel and systemd
- Wayland session
- labwc as a temporary bring-up compositor
- Waybar, Wofi, Foot and Thunar as initial desktop utilities
- Debian live-build produces a hybrid bootable ISO

The temporary compositor is a bootstrapping choice, not the final AURVYON desktop. The long-term target is an AURVYON-owned Wayland compositor and shell, with Linux retained as the hardware/kernel foundation.

## Build on Debian 13

Install the build dependencies:

```sh
sudo apt update
sudo apt install --no-install-recommends live-build debootstrap \
  xorriso squashfs-tools dosfstools mtools grub-pc-bin grub-efi-amd64-bin \
  grub-efi-amd64-signed shim-signed
```

From the repository root:

```sh
sudo ./desktop/scripts/build-iso.sh
```

The generated ISO is written under `desktop/` by live-build (normally `live-image-amd64.hybrid.iso`).

Builds must be performed on a Debian 13 AMD64 host or a compatible Debian build environment. The repository CI will later reproduce this build in a clean runner.

## Current scope

This is the first bootable distribution foundation, not a finished desktop OS. The initial image provides a Debian live system and a basic Wayland desktop session. AURVYON's native shell, compositor, installer, update service, settings center and recovery tooling are subsequent milestones.

## Safety

The build script requires root because live-build uses chroot and mount operations. It builds an ISO; it does not install to or repartition the machine. Test the ISO in a virtual machine before writing it to removable media.
