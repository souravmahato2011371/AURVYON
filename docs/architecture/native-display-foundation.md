# Native display foundation (Milestone 1)

This milestone adds an ARM64 Android SurfaceView backed by a native EGL/GLES2 render thread. It is a small graphics-path spike: it validates rendering into an Android-owned surface without a browser or VNC.

## What this does

- Packages libaurvyon_display.so for arm64-v8a through Android CMake/NDK.
- Attaches an Android Surface to EGL and renders a low-cost diagnostic frame.
- Stops and joins the native render thread when the surface is destroyed.
- Keeps the existing Linux/VNC desktop path unchanged while the compositor is built.

## What this does not do

This is not a Wayland compositor and does not display Linux applications. There is no Wayland socket, Xwayland, Linux input forwarding, or PRoot bind mount in this milestone. Do not switch the desktop UI to this surface yet.

## Next steps

1. Add a lifecycle-safe Wayland compositor runtime on this EGL surface.
2. Create a private Unix Wayland socket and bind it into Debian PRoot.
3. Forward touch, pointer, keyboard and Android IME input to Wayland.
4. Launch Xwayland and XFCE as the normal Linux user.
5. Validate rendering, input, rotation and recovery on physical ARM64 devices.
6. Only then remove the VNC/noVNC implementation and make direct display default.
