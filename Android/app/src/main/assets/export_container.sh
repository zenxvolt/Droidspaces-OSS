#!/system/bin/sh
# export_container.sh - Export a container as a .tar.gz or .tar.zst archive
# Copyright (c) 2026 ravindu644
#
# Usage: export_container.sh <name> <archive> [--format=gz|zst] [--with-env]
#
# --format picks the compression and defaults to gz, which every tool opens. zst is smaller and
# several times faster to create, but whoever unpacks it needs zstd.
#
# --with-env also packs the container's .env as container.env. It is opt-in, because .env files tend
# to hold passwords and tokens.
#
# An image is mounted read-only for it, so neither kind of rootfs is changed.

. "$(dirname "$0")/operation.sh"

ARCHIVE="$2"
use_container "$1"
USAGE="Usage: export_container.sh <name> <archive> [--format=gz|zst] [--with-env]"
[ -n "$ARCHIVE" ] || fail "$USAGE"
shift 2
WITH_ENV=
FORMAT=gz
for option in "$@"; do
    case "$option" in
        --with-env) WITH_ENV=1 ;;
        --format=gz|--format=zst) FORMAT="${option#--format=}" ;;
        *) fail "$USAGE" ;;
    esac
done
# Before the container is stopped for nothing
[ "$FORMAT" != zst ] || [ -x "$ZSTD" ] || fail "Droidspaces' zstd is missing. Reinstall the backend in Settings."
[ -f "$CONFIG" ] || fail "Could not read the configuration of $NAME."
ROOTFS=$(rootfs_path)
[ -n "$ROOTFS" ] || fail "Could not read where the rootfs of $NAME is."

stop_container

echo "Starting export..."
[ -d "$(dirname "$ARCHIVE")" ] || fail "The folder for the archive is gone."

# The config as it is now, edits made since this rootfs was imported included. tidy() removes it.
HEADER="$DIR/.export-config"
# Once this ran, tidy() removes the archive of a run that does not finish
ours() { printf '%s\n' export "$ARCHIVE" > "$NOTE"; }
# The empty file a save dialog made is ours from the start. An older archive that was picked to be
# replaced is not until we write to it: a run that fails before that must leave it alone.
mkdir -m 700 "$HEADER" && "$BB" cp "$CONFIG" "$HEADER/container.config" && { not_empty "$ARCHIVE" || ours; } ||
    fail "The container's folder cannot be written to, so nothing was exported."
MEMBERS="container.config"
if [ -n "$WITH_ENV" ]; then
    # The config names the .env it uses, and the CLI can point that anywhere
    env=$(config_value env_file)
    if [ -n "$env" ] && [ -f "$env" ]; then
        "$BB" cp "$env" "$HEADER/container.env" || fail "The environment variables could not be read from $env."
        MEMBERS="container.config container.env"
        echo "[INFO] Including environment variables from $env"
    else
        echo "[INFO] No environment file to include"
    fi
fi

echo "[INFO] Rootfs: $ROOTFS"
echo "[INFO] Archive: $ARCHIVE"
if [ -f "$ROOTFS" ]; then
    wait_until_free "$ROOTFS"
    echo "[INFO] Checking filesystem integrity..."
    check_image "$ROOTFS" || fail "The image is damaged and could not be repaired (e2fsck), so it cannot be exported safely."
    sleep 1
    echo "[INFO] Mounting the image read-only..."
    mount_image "$ROOTFS" ro || fail "The image could not be mounted."
    TREE="$MNT"
elif [ -d "$ROOTFS" ]; then
    TREE="$ROOTFS"
else
    fail "There is no rootfs at $ROOTFS."
fi

# Level 6 keeps most of what level 9 gains (about 2% on a rootfs) at half the memory per thread, which
# matters with -T0 on a phone. There is no --long, so the window stays inside the 128 MiB any zstd
# accepts by default and the archive opens anywhere.
compress() {
    case "$FORMAT" in
        zst) "$ZSTD" -q -T0 -6 ;;
        *)   "$BB" gzip ;;
    esac
}

# The first $1 blocks of the header tar, then the rootfs. BusyBox applies only the last -C, so the
# header is a small tar of its own, without its end blocks, and no copy of the rootfs is needed.
pack() {
    set -o pipefail
    {
        "$BB" dd if="$HEADER/header.tar" bs=512 count="$1" 2>/dev/null &&
            "$BB" tar -cf - --exclude=./container.config --exclude=./container.env -C "$TREE" .
    } | compress > "$ARCHIVE"
}

echo "[INFO] Creating archive... (this may take a while)"
# MEMBERS is split into words on purpose, both names are fixed and have no spaces
"$BB" tar -cf "$HEADER/header.tar" -C "$HEADER" $MEMBERS || fail "The archive could not be started."
blocks=0
for member in $MEMBERS; do
    size=$("$BB" stat -c %s "$HEADER/$member")
    blocks=$((blocks + 1 + (size + 511) / 512))
done
ours || fail "The container's folder cannot be written to, so nothing was exported."
if ! try pack $blocks; then
    said 'no space left' && fail "The archive could not be finished: no space left on the phone. What was written is removed."
    fail "The archive could not be finished. What was written is removed."
fi
not_empty "$ARCHIVE" || fail "The archive came out empty and is removed."
"$BB" sync
rm -f "$NOTE"
# Its size, not du: through /storage/emulated a new file has no blocks yet, and du counts those
echo "[INFO] Export complete: $("$BB" ls -lnhL "$ARCHIVE" | "$BB" awk '{ print $5 }')"
