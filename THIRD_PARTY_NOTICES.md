# Third-Party Notices

AURVYON includes or references the following third-party components.

## Android PRoot engine

Repository: https://github.com/oonid/pr
Pinned commit: 4ee28730225dddce0d942f84fbc2ad9431a68241

The pinned source maps components as follows:
- Android integration: MIT
- PRoot core: GPL-2.0-or-later
- pr-cli: GPL-3.0-or-later
- PTY/terminal library: Apache-2.0
- Other vendored components retain their upstream licenses.

The PRoot source notice is included in app assets. The complete corresponding source is available through the pinned submodule revision in the AURVYON repository and the upstream repository above. The upstream repository's LICENSE file contains the component license map and source references.

## Google Fonts

- Space Grotesk — SIL Open Font License 1.1.
- IBM Plex Mono — SIL Open Font License 1.1.

The font license texts are included in app/src/main/assets/licenses.

## Google Material Design Icons

The icon SVG sources and native Android vector equivalents are based on Google Material Design Icons, licensed under Apache License 2.0. The license text is included in app/src/main/assets/licenses.

## Debian userspace

The Debian 13 ARM64 image is downloaded by the user from the official Debian Docker image distribution and installed inside AURVYON's private storage. Its package licenses remain those provided by Debian and the respective upstream projects.

## Windows compatibility research

AURVYON currently does not bundle Wine, Box64, Proton, DXVK or VKD3D. The Windows compatibility screen is a diagnostics interface only.
