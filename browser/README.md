# AURVYON Browser Runtime

This directory is reserved for browser-specific runtime integrations that must remain separate from the native Linux desktop.

## Planned scope

- A small adapter boundary for optional Unkernel integration.
- Browser capability detection and graceful fallback when required APIs are unavailable.
- Explicit resource limits, lifecycle controls and user-visible start/stop states.
- A clear separation between simulated desktop controls and capabilities actually exposed by the browser or Unkernel.

## Current status

No Unkernel code or SDK has been vendored or integrated yet. Before implementation, verify the upstream repository, current API/SDK, supported browsers and architectures, license, security model, and build instructions. Pin a reviewed upstream version rather than loading untrusted executable code dynamically.

The existing working browser prototype lives in `../preview/`. It does not depend on Unkernel.
