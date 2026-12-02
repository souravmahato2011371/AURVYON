# AURVYON OS Architecture

## 1. Product model

AURVYON is an Android application hosting a Linux userspace and presenting an original desktop-oriented experience. Android remains the host operating system and supplies the kernel, application lifecycle, permissions, storage framework, graphics drivers, and hardware access.

The initial product must include two application ecosystems:

- Android-native applications, started by Android through supported intents and package APIs.
- Linux ARM64 applications, started inside the Debian userspace and presented through the Linux display integration.

They share AURVYON's launcher and desktop shell, but they do not share an execution environment.

## 2. Layered architecture

### A. Android Host

Native Kotlin application responsible for:
- Activity and service lifecycle.
- Runtime installation and startup orchestration.
- Android app discovery and launching using supported Android APIs.
- Desktop window surface and input routing.
- Storage Access Framework grants and user-approved file exchange.
- Notifications, clipboard, audio, and other integrations only through explicit Android APIs and permissions.

### B. Host safety and storage

- Keep the Debian root filesystem in app-private storage.
- Do not expose Android private application data to Linux.
- Access shared documents only through user-selected Storage Access Framework grants.
- Validate downloaded manifests, hashes, archive paths, file sizes, and extraction destinations.
- Make installation transactional where practical, with staging, verification, and recovery.
- Apply conservative CPU, memory, process, and storage limits.
- Never request Android root access or modify boot, recovery, system partitions, or the device kernel.

### C. Linux userspace

- Debian 13 ARM64 root filesystem.
- PRoot-based path and identity emulation, after capability and performance tests.
- User-space process supervisor instead of assuming systemd or privileged service managers.
- A first-run account-creation flow that provisions a normal user and home directory.
- Interactive shells and graphical Linux applications run as that normal user by default.
- Administrative tasks, if later supported, must be narrow, explicit, and separated from the normal session.

**Important identity distinction:** PRoot's simulated root view is not Android root. A Linux account created inside the rootfs does not become a kernel-enforced Android UID boundary. The host Android sandbox is the primary security boundary.

### D. Distribution services

- Rootfs manifest and version metadata.
- Package tooling available inside Debian, subject to PRoot compatibility.
- Repository configuration and package verification.
- Backup, restore, update, and rollback workflows.
- Offline startup after a successful installation.

### E. Graphics and desktop

- Original AURVYON desktop shell.
- Desktop Mode is the first mode to implement.
- Windowing/display backend must be selected after Android device testing; do not assume X11, Wayland, GPU acceleration, or nested compositors work identically on every device.
- Linux graphical apps must be rendered through a tested display bridge.
- Android apps remain native Android activities/windows where the device and Android version support them.
- Floating Mode is a later mode and must preserve the same Linux processes, files, and session when switching modes.

### F. macOS application layer

macOS applications are a later compatibility target, not part of the Debian execution environment. The architecture must keep two distinct routes:

- **Remote Mac workspace:** a user-controlled Mac host runs its own macOS applications; AURVYON pairs securely and streams the remote display/input. Remote apps must be labeled remote, and the Mac host remains responsible for execution, licensing, updates, and file permissions.
- **Local compatibility research:** investigate Mach-O executable formats, Apple Silicon ARM64, required Apple frameworks/services, code signing, entitlements, and licensing. Do not assume that ARM64 binaries are portable between Linux and macOS. Do not bundle proprietary macOS components or claim compatibility without per-app testing.

AURVYON must not execute imported `.app`, `.dmg`, or `.pkg` files locally unless a separately validated and legally distributable runtime is implemented. Package inspection is not execution support.

### G. Unified application layer

The launcher presents both Android and Linux applications with clear source/runtime metadata. It routes each launch to the correct system:
- Android package -> Android launch API.
- Linux desktop entry or executable -> Linux runtime manager.

A failed or unavailable application must be reported honestly; the launcher must not imply that every installed app is compatible.

## 3. First-run Linux account

The first successful Linux initialization must:
1. Ask the user to choose a Linux username and password (or another documented authentication method).
2. Validate the username and reject reserved or unsafe values.
3. Create the account and home directory inside the Debian rootfs.
4. Set ownership and shell/profile configuration.
5. Configure the default interactive shell to run as that user.
6. Verify the effective Linux identity before showing the terminal or desktop.
7. Refuse to start the normal session if it resolves to root.

The username shown in examples and tests must be a placeholder, never a hard-coded personal account.

## 4. Desktop-first visual system

Theme: **Neo-Constructivist Pop**.

The visual language is original to AURVYON:
- Strong geometric composition and deliberate asymmetry.
- Mixed geometry: rounded functional surfaces with angular accents and dividers.
- High-contrast typography and clear hierarchy.
- Custom iconography, launcher, dock, system panel, window chrome, and motion.
- No copied desktop layout, icon set, or visual identity from another operating system.

Initial palette tokens (design starting points, subject to design validation):
- Carbon: #171923
- Porcelain: #F1F0EA
- Signal Orange: #F26B45
- Electric Blue: #536BFF
- Lime: #C5E66B
- Lavender: #A99BFF
- Steel: #8993A7
- Ink: #292D3A

## 5. Resource target

Initial engineering target: Android device with 6 GB RAM. This is a design constraint, not a performance guarantee. Measure cold start, warm start, memory use, CPU load, storage growth, and thermal behavior on the actual target device before setting final limits.

## 6. Explicit non-goals for the first build

- Replacing Android or booting a standalone Linux kernel.
- Requiring root, bootloader unlocking, custom recovery, or kernel modules.
- Claiming Windows, macOS, or iOS/iPadOS application compatibility.
- Assuming full desktop Linux hardware access.
- Claiming PRoot provides strong isolation from the Android kernel.
- Treating a UI mockup as evidence that runtime integration works.
