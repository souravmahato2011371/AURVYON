# AURVYON Browser Runtime

The browser target is a first-class AURVYON development and testing surface. Its desktop prototype lives in 'preview/'.

## Unkernel Linux Lab

The preview now includes a Linux Lab launcher entry backed by Unkernel's documented JavaScript embed API.

- Loads the official embed module only after the user chooses Start Linux.
- Starts Alpine with a 512 MiB guest-memory request and one virtual CPU to keep the default experiment modest.
- Embeds the guest in Unkernel's isolated cross-origin iframe.
- Offers explicit Start and Stop controls; closing the panel does not silently destroy the session.
- Destroys the guest on Stop or page navigation.
- Displays startup failures in the UI without injecting guest output into the page.

The embed API documents embed(element, { distro, mem, cpus }), machine lifecycle methods and its iframe isolation model. See the Unkernel developer documentation: https://unkernel.alsopss.com/developers/ and upstream repository: https://github.com/pithings/unkernel.

## Important boundaries

- Unkernel is a browser-hosted Linux guest, not AURVYON's native kernel.
- It cannot boot the physical device or validate native drivers, battery use, GPU behavior or AURVYON's real idle RAM.
- The embedded service documents that its guest network uses its relay and the embedded machine is not retained between page loads. Do not use it for secrets or personal accounts.
- Browser support requires JSPI. The upstream documentation lists Chrome/Edge 137+, Firefox 153+ and Safari 27+; unsupported browsers may fail to start the guest.
- The current integration uses the provider-hosted embed iframe. It is not a self-hosted/pinned kernel distribution.
- The guest is not started until the user explicitly presses Start Linux.

## Next engineering steps

1. Add a visible compatibility check for JSPI before starting.
2. Add optional user-selected distro and resource settings with conservative limits.
3. Evaluate a self-hosted SDK deployment only after reviewing upstream releases, checksums, license notices and hosting requirements.
4. Keep all guest output isolated; render untrusted output as text, never HTML.
