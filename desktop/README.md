# AURVYON Desktop OS

The active desktop build now uses an Archiso profile under `desktop/archiso/`. The earlier Debian live-build configuration is retained only as historical scaffolding and is no longer used by the build entry point.

## First live-image target

- Arch Linux, x86_64
- Linux Zen and Linux LTS kernels included for testing
- systemd
- Wayland with Niri
- PipeWire, NetworkManager and BlueZ
- Flatpak-ready desktop foundation; Flatpak is not yet configured as a complete store
- A small starter set of Wayland utilities and desktop applications

## Build locally

Use an Arch Linux x86_64 build machine with the `archiso` package installed:

```sh
sudo pacman -S --needed archiso
sudo bash ./desktop/scripts/build-archiso.sh
```

The ISO is written to `desktop/out/`. The temporary build tree is stored under `/var/tmp/aurvyon-archiso-work` by default. Override it with `AURVYON_ARCHISO_WORK_DIR` if needed.

The old command remains as a compatibility entry point:

```sh
sudo bash ./desktop/scripts/build-iso.sh
```

## GitHub Actions

The `Archiso live image` workflow builds the profile inside an Arch Linux container and uploads the resulting ISO as a short-lived workflow artifact. The workflow has been added but has not yet been observed completing successfully.

## Live-session notes

The image currently uses a temporary root autologin on tty1 to create and enter an unprivileged `aurvyon` desktop account. The live account password is `aurvyon`; this is for disposable testing media only and must never be reused for an installed system. The first login starts Niri from the supplied starter configuration.

This is a live test image, **not an installer**. It does not repartition or install to a disk. Do not treat it as a finished or hardware-qualified operating system.

## Validation still required

- Confirm the Archiso build succeeds from a clean Arch environment.
- Boot in UEFI virtual machines and verify the live account/session.
- Verify Niri, keyboard, pointer, display, audio and network.
- Check both included kernels can boot.
- Inspect the ISO package list and resulting image size.
- Test on physical hardware before claiming compatibility.
