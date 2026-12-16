# Start the initial Wayland session when logging in on the first virtual console.
if [[ -z "${WAYLAND_DISPLAY:-}" && "$(tty 2>/dev/null)" == "/dev/tty1" ]]; then
    exec niri
fi
