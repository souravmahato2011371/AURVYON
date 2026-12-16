# AURVYON Device Profiles and Performance

## Goal

Maximize the memory and computing capacity available to applications while keeping the operating system secure, responsive and reliable. Low idle memory is a measured engineering objective, not a reason to disable essential security or hardware protections.

## Installer device choice

The installer asks whether the target is a **Laptop** or **Desktop**. Hardware detection may recommend a choice, but the user remains in control. The selection determines which profile presets are shown.

## Laptop profiles

| Profile | Intended behavior |
|---|---|
| Eco-friendly | Favor battery life, reduce unnecessary background activity and use efficient supported device power policies. |
| Balanced | Balance responsiveness, battery life and thermal behavior. |
| Performance | Favor responsiveness and throughput within firmware, electrical and thermal limits. |
| Golden Ratio | Enable AURVYON's signature animation, transitions and visual presentation. This is a visual profile, not a power mode. |

## Desktop profiles

| Profile | Intended behavior |
|---|---|
| Minimal | Keep background work and visual overhead low; prioritize available resources for applications. |
| Performance | Favor responsiveness and throughput while retaining sensible idle behavior and hardware safety. |
| Golden Ratio | Enable the full AURVYON visual experience with adaptive effects. This is a visual profile, not a power mode. |

There is no Normal profile.

## Separate control planes

The profile selector must not couple visual quality to power policy.

1. **Resource policy** controls supported CPU/device power preferences, optional background work, memory pressure response and service activation.
2. **Visual policy** controls animation, transitions, effects and rendering quality.

Golden Ratio changes the visual policy only. On laptops it must not silently force maximum performance or override battery preferences. Users can tune both dimensions later in Settings.

## Performance Manager

AURVYON Performance is planned as one authoritative policy service with clearly separated components:

- Hardware discovery: CPU, GPU, memory, battery/AC, thermal zones and supported platform capabilities.
- Profile controller: maps the selected preset to supported system interfaces.
- Resource monitor: observes memory pressure, CPU load, temperature and power state.
- Visual controller: communicates visual-quality policy to the shell and compositor.
- Settings API: reports current state, supported controls and errors.

Do not run competing policy daemons that fight over the same controls. Select and document one owner for each hardware policy. Prefer kernel and firmware-supported interfaces; never bypass thermal protections or invent controls for unsupported hardware.

## Memory strategy

- Start from a minimal Arch package set.
- Avoid duplicate desktop environments and unnecessary always-on daemons.
- Start optional services only when needed.
- Lazy-load sidebar modules and stop needless background polling.
- Avoid heavyweight frameworks for core shell components where a lighter suitable option exists.
- Evaluate ZRAM with Zstandard and PSI-aware memory-pressure handling.
- Measure process resident memory, shared memory and reclaimable cache separately.
- Test application launch, multitasking and memory pressure—not only the empty desktop.

## Benchmark method

Every published result must include hardware, kernel, display resolution/refresh rate, profile, installed package set, test procedure and measurement tool.

Measure at least:

- settled idle memory after login and a defined settling period;
- boot-to-login and login-to-ready time;
- application launch time;
- CPU/GPU utilization at idle and under interaction;
- battery drain and suspend/resume behavior on laptops;
- responsiveness under memory pressure;
- stability across repeated sessions.

An idle-memory target such as under 500 MiB may be tracked as an early aspiration only after the measurement boundary is defined. It is not a compatibility promise or release claim. Report results honestly, including regressions and hardware differences.

## Safety and accessibility

- Never disable thermal limits, security services or essential device management to improve a benchmark.
- Reduced motion remains available in every profile.
- Adaptive visual quality must preserve usable controls and readable content.
- A low-resource preset must not break networking, audio, input, updates or accessibility.
