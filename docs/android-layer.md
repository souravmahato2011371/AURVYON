# AURVYON Android Layer

## Decision

AURVYON will offer optional Android application support through **Waydroid**. AURVYON will not build or maintain a separate Android emulator or fork the Android operating system for its first release.

Waydroid runs an Android userspace in a Linux container and shares the host Linux kernel through Android Binder. It is not a conventional full virtual machine. It requires a working Wayland desktop session and a kernel with usable Binder support.

## Product goals

- Let users install and launch supported Android applications from AURVYON.
- Show Android applications in the AURVYON launcher and application search.
- Prefer multi-window mode so supported apps behave like desktop windows; retain full Android UI mode for apps that need it.
- Support clipboard, notifications and file sharing only through explicit, documented integration boundaries.
- Keep Android optional and stopped when unused to protect idle RAM, battery life and startup time.
- Provide clear status, start, stop, update and reset controls in AURVYON Settings.

## Layer design

```text
AURVYON Shell / Launcher / Settings
  Android app entries · runtime status · user controls
                    |
AURVYON Android Integration (planned)
  lifecycle · desktop entries · notifications · clipboard/file policy
                    |
Waydroid
  Android userspace · app runtime · LXC container
                    |
Linux host
  Wayland · systemd · Binder · networking · GPU drivers
                    |
Hardware
  x86_64 CPU · GPU · memory · storage · input
```

Waydroid remains an independently maintained upstream component. AURVYON integration should use its supported CLI, service and desktop integration rather than patching Android internals.

## Installation and first-run policy

- Do not include Waydroid or an Android system image in the default live ISO.
- Offer Waydroid as an optional AURVYON Store component after the host OS is installed.
- Before installation, check architecture, active Wayland session, Binder availability, free storage, GPU support and network availability.
- Download the Android image only after the user chooses to set up Android.
- Offer a Google-free image as the default. Any Google-services image is a separate, explicit choice and must explain its additional components and terms.
- Do not silently start or initialize Android during OS installation or first boot.

## Kernel and hardware compatibility

The initial Linux Zen kernel is a promising foundation because Arch's kernel configuration includes Binder support, but AURVYON must verify the actual running kernel and Binder interface at runtime. The Linux LTS fallback must be tested independently; do not assume its Binder configuration matches Zen.

Intel and AMD graphics are the initial acceleration targets. NVIDIA systems and virtual machines may need software rendering or may have limitations. Hardware acceleration must be detected rather than promised.

Waydroid runs native-architecture Android code; it does not automatically translate every ARM-only APK on an x86_64 PC. Some applications may also depend on Google services, device certification, DRM, telephony, sensors or other hardware that a desktop does not provide. AURVYON must never advertise universal Android-app compatibility.

## Resource policy

- Android is opt-in, not an always-on background service.
- Start the container when the user launches an Android app or explicitly starts Android.
- Stop the session when requested; offer an inactivity policy that users can disable.
- Expose Android's memory and CPU usage in the system monitor.
- Respect laptop Eco-friendly and Balanced policies; do not bypass thermal or power controls.
- Do not preload the Android image or services just to make the launcher appear faster.

## Security and privacy boundaries

Android applications run inside a container but share the host kernel. Treat this as an additional isolation boundary, not as a separate physical machine or a guarantee that Android apps are harmless.

- Keep the container unprivileged where supported and use upstream defaults.
- Do not grant broad host filesystem access by default.
- Make shared folders, clipboard, microphone, camera, location and network access explicit user-controlled integrations.
- Explain that Android app permissions and host-level sharing controls are separate layers.
- Keep Android image downloads and updates separate from the base OS update transaction where practical.
- Provide a clear stop, reset and uninstall path that explains what Android app data will be erased.
- Do not bundle Google apps or proprietary Android images without appropriate licensing and user consent.

## Delivery milestones

1. **Compatibility probe:** verify Binder, Wayland, kernel, GPU and storage prerequisites on the installed system.
2. **Optional installation:** install the distribution's Waydroid package and let the user initialize an upstream image.
3. **Lifecycle controls:** start, stop, status, update and reset with clear error reporting.
4. **Desktop integration:** discover app launchers, multi-window behavior, notifications and clipboard/file integration.
5. **Policy integration:** permissions, firewall behavior, power profiles, resource reporting and inactivity controls.
6. **Qualification:** test Intel, AMD and supported NVIDIA configurations; test both Zen and LTS kernels; test suspend/resume, logout, upgrades and uninstall.

## Acceptance criteria

Android support is not release-ready until:
- Waydroid can be installed and removed without damaging the base desktop.
- Unsupported kernels and hardware are detected with actionable explanations.
- Android remains stopped after boot unless the user chooses otherwise.
- App launchers and multi-window behavior work reliably in Niri.
- File and clipboard sharing are disabled until explicitly enabled.
- Container networking follows the host firewall policy.
- Stop, update, reset and uninstall paths are tested.
- Resource usage is measured on representative low-memory laptops.

## Upstream references

- [Waydroid project](https://waydro.id/)
- [Waydroid desktop installation documentation](https://docs.waydro.id/usage/install-on-desktops)
- [ArchWiki: Waydroid](https://wiki.archlinux.org/title/Waydroid)
