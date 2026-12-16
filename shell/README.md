# AURVYON Shell

This directory is the home of the original AURVYON desktop shell.

The shell is planned as a Rust + GTK 4 application using gtk4-layer-shell for Wayland panels and Niri IPC for spatial desktop integration. It will provide the AURVYON top bar, launcher, contextual sidebar, quick controls, notifications and workspace overview.

**Status: architecture and visual foundation only.** No functional shell binary exists yet. The live ISO continues to use Waybar, Fuzzel and the other starter utilities until the replacement is implemented and tested.

See the shell architecture document for process boundaries, component milestones, security and validation requirements.

## Rules

- Run as the logged-in user, never as root.
- Keep Niri as the window/workspace authority during the first release.
- Use system APIs instead of privileged shell commands.
- Lazy-load optional surfaces and avoid idle polling.
- Respect reduced motion, keyboard navigation and screen readers.
- Keep the shell useful when optional services or hardware are unavailable.
