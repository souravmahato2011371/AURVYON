# AURVYON Visual Design System

## Identity

AURVYON's visual identity is **Neo-Constructivist Pop**: confident geometry, expressive typography, vivid but controlled color, original iconography and purposeful motion. The interface should feel designed as one system rather than a collection of unrelated widgets.

Pond is a reference for contextual, relevant, flexible and spatial interaction. Cutefish Reef is a reference for launcher interaction. These references inform principles only; AURVYON must use original layouts, code, assets and branding. The desktop is not a macOS imitation and does not rely on a conventional macOS-style dock for primary navigation.

## Four interaction principles

1. **Context** — a consistent contextual sidebar can surface workspace and system information without scattering controls across the desktop.
2. **Relevance** — information appears when useful; notifications and widgets should not compete for attention.
3. **Flexibility** — panels and components adapt to display size, scaling, orientation, touch, ultrawide screens and multiple monitors.
4. **Spatial** — windows and workspaces are organized spatially and can be rearranged with keyboard, pointer and touchpad.

## Visual language

- Use a small, deliberate palette with strong contrast and semantic colors.
- Use expressive display typography for hierarchy and highly legible UI typography for controls and long text.
- Prefer geometric forms and distinctive silhouettes over generic decoration.
- Define consistent spacing, corner, border, elevation, focus and disabled-state tokens.
- Design every component's hover, focus, pressed, selected, loading, error and disabled states.
- Preserve readability and clear hierarchy at compact sizes and high display scaling.
- Use original AURVYON marks and iconography; track licenses for every third-party asset and font.

## Golden Ratio motion system

Golden Ratio is the signature visual experience, not a CPU or battery profile.

Motion should explain cause and effect: opening, closing, focus changes, spatial movement, progress and state transitions. It should be coherent across the shell, launcher, settings, login and installer.

- Prefer short, purposeful transitions over constant ambient animation.
- Respect reduced-motion settings globally.
- Adapt visual fidelity under GPU or system pressure without breaking layout or interaction.
- Avoid expensive blur, overdraw and perpetual animation in idle views.
- Keep motion settings independent from resource/power policy.
- Provide a useful static or reduced-motion equivalent for every essential animated cue.

## Contextual sidebar

The sidebar is a first-class, configurable surface. Potential modules include clock/calendar, quick controls, notifications, media, workspace overview and system status. Weather and other network-fed modules are optional.

Modules should be lazy-loaded, avoid unnecessary polling, suspend when inactive where practical and expose clear privacy controls.

## Accessibility and input

- Keyboard navigation is a first-class interaction path.
- Focus indicators must be visible and consistent.
- Support text scaling, high contrast and reduced motion.
- Do not rely on color alone to convey state.
- Touch targets and gestures must be deliberate and configurable.
- Test with multiple display sizes, scaling factors and multi-monitor arrangements.

## Validation

A visual milestone is not complete because a mockup looks polished. Test real interaction flows, layout adaptation, keyboard access, reduced motion, GPU load and idle resource use on the implemented shell.
