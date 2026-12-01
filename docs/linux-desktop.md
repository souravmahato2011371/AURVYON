# AURVYON Linux Desktop

## Architecture

AURVYON's optional Linux graphical desktop runs inside the same Debian 13 ARM64 root filesystem and Linux home directory used by the terminal.

The GUI package layer is installed on demand:
- XFCE desktop and terminal
- TigerVNC standalone server and tools
- D-Bus session support
- noVNC and websockify
- X11 utilities and base fonts

The desktop session is started as the configured Debian user via su -l username. The app performs a fresh id -u and id -un check before opening a desktop session; UID 0 is rejected.

## Local display bridge

- XFCE runs on X display :100.
- TigerVNC listens on the Android app's loopback network only.
- websockify exposes noVNC on the Android app's loopback network only.
- AURVYON's WebView loads the local noVNC page.
- VNC authentication uses a generated eight-character VNC password. The password is private to AURVYON's app storage.
- Android cleartext networking remains disabled by default and is allowed only for the localhost domain required by the in-app viewer.

This is a local graphical desktop surface, not an externally accessible VNC server. It does not expose the Debian desktop to the LAN.

## Operational considerations

- XFCE packages require additional free storage and are installed separately from the Debian base image.
- A graphical session consumes substantially more memory than a terminal.
- The app and its PTY process must remain alive while the desktop session is open.
- Closing the desktop session closes the PTY; the process supervisor and PRoot kill-on-exit behavior terminate the guest desktop processes.
- Android may stop background app processes. Persistent sessions across app backgrounding or process death require a future foreground-session service.

## Validation status

The code and APK build pipeline are in place. The XFCE install, TigerVNC launch, noVNC WebView connection, keyboard/touch behavior, resize behavior, and memory/performance on the target tablet have not yet been confirmed by a physical-device test.
