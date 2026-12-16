#!/usr/bin/env bash
# Archiso profile definition for AURVYON live media.
# shellcheck disable=SC2034
iso_name="aurvyon"
iso_label="AURVYON_$(date --date="@${SOURCE_DATE_EPOCH:-$(date +%s)}" +%Y%m)"
iso_publisher="AURVYON Project <https://github.com/souravmahato2011371/AURVYON>"
iso_application="AURVYON Arch Linux Live Environment"
iso_version="$(date --date="@${SOURCE_DATE_EPOCH:-$(date +%s)}" +%Y.%m.%d)"
install_dir="aurvyon"
buildmodes=('iso')
bootmodes=('uefi.systemd-boot')
arch="x86_64"
pacman_conf="pacman.conf"
airootfs_image_type="squashfs"
airootfs_image_tool_options=('-comp' 'zstd' '-Xcompression-level' '15')
file_permissions=(
  ["/root"]="0:0:750"
  ["/root/.bash_profile"]="0:0:644"
  ["/etc/sudoers.d/aurvyon-live"]="0:0:440"
  ["/usr/local/bin/aurvyon-shell"]="0:0:755"
  ["/usr/local/bin/aurvyon-session-panel"]="0:0:755"
  ["/usr/local/bin/aurvyon-installer"]="0:0:755"
)
