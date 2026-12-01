# Windows Application Compatibility

## Planned runtime routes

AURVYON distinguishes the following layers:

- Wine: the Windows API compatibility layer.
- Box64: x86-64 Linux executable translation on ARM64; used by Android Wine stacks to run x86-64 Wine binaries.
- DXVK / VKD3D: Direct3D-to-Vulkan translation layers for different Direct3D generations.
- Proton: a game-focused Wine distribution and integration stack. Proton is not a drop-in replacement for an Android Wine runtime.

## GPU and device constraints

The Windows page probes Android's reported Vulkan feature level and the OpenGL renderer/vendor. This is an initial screening signal only. It does not establish that the driver exposes all Vulkan extensions or that Direct3D translation is working.

The commonly documented Winlator WB64 baseline is Snapdragon/Adreno with Vulkan 1.1 or later. Non-Adreno paths such as Vortek and VirGL are experimental and vary by Mali GPU and driver. Some VirGL profiles are limited to older 2D/OpenGL/Direct3D paths; modern Direct3D 12 is not assumed.

## AURVYON status

- GPU/Vulkan diagnostics: implemented in source.
- Windows compatibility UI: implemented in source.
- Wine runtime: not integrated.
- Box64 runtime: not integrated.
- DXVK/VKD3D: not integrated.
- Proton: not integrated.
- Per-application installation, profiles, file access, graphics settings and launch: not implemented.
- Windows app compatibility: not tested.

AURVYON must not display a Windows executable as launchable until a supported runtime is installed and the specific app has a recorded pass result on the relevant device/GPU profile.

## References

- Winlator WB64 project: https://github.com/winebox64/winlator
- Winlator official project: https://www.winlator.org/
- Winlator Mali compatibility research: https://github.com/LLazari/Winlator-Frost
