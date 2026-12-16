#!/usr/bin/env bash
set -Eeuo pipefail

RAW_BASE="${AURVYON_INSTALLER_RAW_BASE:-https://raw.githubusercontent.com/souravmahato2011371/AURVYON/d073e401caa435e4827bf7e1a05f60b8ef059cb1/desktop/installer/config}"
tmp_dir="$(mktemp -d)"
trap 'rm -rf "$tmp_dir"' EXIT

fetch_config() {
    local source="$1"
    local destination="$2"
    curl --fail --location --silent --show-error --retry 2 "$RAW_BASE/$source" --output "$destination"
}

fetch_config "greetd/config.toml" "$tmp_dir/greetd.toml"
fetch_config "niri/config.kdl" "$tmp_dir/niri.kdl"
fetch_config "waybar/config.jsonc" "$tmp_dir/waybar.jsonc"
fetch_config "waybar/style.css" "$tmp_dir/waybar.css"

install -D -m 0644 "$tmp_dir/greetd.toml" /etc/greetd/config.toml
install -D -m 0644 "$tmp_dir/niri.kdl" /etc/skel/.config/niri/config.kdl
install -D -m 0644 "$tmp_dir/waybar.jsonc" /etc/skel/.config/waybar/config.jsonc
install -D -m 0644 "$tmp_dir/waybar.css" /etc/skel/.config/waybar/style.css

for home_dir in /home/*; do
    [[ -d "$home_dir" ]] || continue
    username="${home_dir##*/}"
    user_group="$(id -gn "$username")"
    install -d -m 0755 -o "$username" -g "$user_group" \
        "$home_dir/.config/niri" "$home_dir/.config/waybar"
    install -m 0644 -o "$username" -g "$user_group" \
        "$tmp_dir/niri.kdl" "$home_dir/.config/niri/config.kdl"
    install -m 0644 -o "$username" -g "$user_group" \
        "$tmp_dir/waybar.jsonc" "$home_dir/.config/waybar/config.jsonc"
    install -m 0644 -o "$username" -g "$user_group" \
        "$tmp_dir/waybar.css" "$home_dir/.config/waybar/style.css"
done

systemctl enable greetd.service
