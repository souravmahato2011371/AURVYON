# Breadstick Linux Reference Analysis

This document records functionality visible in the user-provided 23-page screenshot PDF of Breadstick 3.1.1 (build 37). It is a behavioral/UI reference only; it does not claim access to Breadstick source code or internal implementation.

## Observed product structure

| Area | Evidence | Observed behavior |
|---|---|---|
| First-run setup | pp. 22–23 | Choose browser; minimal terminal-only install or desktop install; download can wait for Wi-Fi or continue on mobile data. |
| Linux account | p. 22 | Create a username and password before using Linux. |
| Home / Linux system | pp. 20–21 | Shows Debian 13 readiness and offers Desktop, Floating and Emulated Display choices with a Start action. |
| Apps | pp. 18–19 | Separates installed apps from Get apps; offers Debian package collections, browser choices, and importing .deb or AppImage files. |
| Terminal | p. 17 | Full-screen terminal with shell tabs, keyboard shortcut row, font controls and full-screen control. |
| Display | p. 16 | Desktop theme, application scale, per-app scale and pointer size; desktop style and number of desktops. |
| Input | p. 15 | Touchpad mode, on-screen mouse buttons, game controls, stylus, keyboard layout, key remapping and shortcuts. |
| Device access | p. 14 | Microphone, camera, calendar, notifications, printing, clipboard and screen-off runtime controls. |
| Linux system | p. 12 | System updates, language/locale, Linux services, storage cleanup and deleting the Linux system. |
| Resources | p. 11 | CPU, memory, process count, network throughput, power and battery temperature. |
| Graphics | p. 10 | GPU acceleration toggle, device test and graphics details. |
| Network and remote access | p. 9 | Linux DNS, SSH, authorized keys, optional VNC screen sharing, emulated display resolution/password/browser viewer, web terminal and web file browser. |
| Backups | p. 8 | Manual backup, restore, snapshots, file import and multiple Linux systems. |
| Other apps | p. 7 | Permission gate allowing other apps to use Linux. |
| Pro / advanced | pp. 1, 5–6 | Separates free and paid features; diagnostics include process guidance, package repair, DNS repair, audio restart, compatibility reset and force-stop. |

## AURVYON implementation baseline

Verified from the current AURVYON source at the time of writing:

- Debian 13 ARM64 installation through the Android PRoot runtime.
- Normal Linux account creation and guest UID verification.
- XFCE installation and an Xvfb-based X11 desktop process.
- Android-native SurfaceView/OpenGL frame rendering from the XWD framebuffer.
- Debian package search/install and a Linux terminal flow.
- The direct desktop path does not start a VNC server, noVNC, websockify or a browser viewer.

## Important gaps before claiming a usable direct desktop

1. **Input is not bridged yet.** The Android SurfaceView submits rendered frames but does not forward touch, mouse, keyboard or stylus events into Linux. Installing xdotool alone does not provide that bridge.
2. **Display architecture is still a prototype.** The current path is Xvfb plus framebuffer polling, not a native embedded Wayland compositor. Performance, resizing, orientation and sustained rendering require device tests.
3. **Display modes are incomplete.** Breadstick visibly offers Desktop, Floating and Emulated Display. AURVYON should define and implement its own supported modes rather than merely copying labels.
4. **System settings are incomplete.** Resource monitoring, input preferences, device permissions, graphics diagnostics, DNS controls, service management, backup/restore and recovery need explicit implementation and real runtime wiring.
5. **App management is incomplete.** Package search/install exists, but installed-app inventory, update/remove flows, categories, local package import and desktop launcher discovery need verification and completion.
6. **No feature should be marked complete from screenshots or CI alone.** Each runtime feature needs automated tests where possible and on-device verification on the target Android tablet.

## Recommended implementation order

1. Stabilize direct-display startup, framebuffer lifecycle, resize/orientation and error reporting.
2. Add a persistent, validated input bridge for pointer, touch and keyboard events; avoid spawning a new PRoot process for every pointer movement.
3. Add desktop interaction controls: tap/click, drag, scroll, right-click, keyboard invocation and full-screen mode.
4. Complete Linux app inventory, launch, install, update, remove and local package import.
5. Add resource/process monitoring and system recovery controls.
6. Add settings and device integration incrementally, with clear permission boundaries.
7. Consider optional remote sharing only as a separate feature; it must not be a dependency of the direct desktop.

## Reference limitations

The PDF contains screenshots, not executable code, package manifests, protocol traces or source. Details not visible in the screenshots—such as the internal display transport, compositor, input protocol, security model and exact backend APIs—remain unknown and must be designed independently.