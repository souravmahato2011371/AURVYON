# ADR 0001: Hybrid Linux foundation

- Status: Accepted
- Date: 2026-12-16
- Decision owners: AURVYON project

## Context

AURVYON needs a native desktop OS with broad hardware support and room for an original system experience. Writing and maintaining a new kernel would make drivers, power management, filesystems, networking and security a long-term prerequisite before the desktop could become useful.

The existing AURVYON Android app is a separate product track and does not constitute a native PC operating system.

## Decision

Use the upstream Linux kernel and a supported Linux userspace as the initial platform. Build AURVYON's differentiating components in user space, primarily in Rust.

AURVYON owns its shell, graphical session experience, service APIs, settings model, integration, branding and release experience. It does not fork the kernel or replace mature system components without a measured need.

## Consequences

### Positive

- Inherits broad driver and hardware support.
- Can use established Linux security, networking and filesystem interfaces.
- Allows early testing in virtual machines and on real hardware.
- Keeps AURVYON-specific innovation focused in maintainable user-space components.

### Trade-offs

- Must track upstream kernel and base-distribution updates.
- Some behavior is constrained by Linux and the selected base userspace.
- The base distribution and image builder still need to be selected.

## Deferred decisions

- Base distribution and image builder.
- Init/service manager.
- Package format and application sandbox.
- Display manager and session manager.
- Smithay backend and compositor scope.
- Whether any kernel modules or patches are ever justified.

## Revisit criteria

Revisit a kernel-level customization only when a documented hardware or product requirement cannot be met through an upstream interface or user-space component, and when the maintenance and security costs are understood.
