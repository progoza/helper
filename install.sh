#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

machine="$(uname -s)"
echo "Detected os: ${machine}"

case "$machine" in
    Linux*)
        echo "for LINUX: compiling and installing rentcalc"
        mvn clean install

        install_dir="$HOME/.local/bin"
        jar_dir="$install_dir/jar"
        mkdir -p "$jar_dir"
        cp ./target/helper-1.0-SNAPSHOT.jar "$jar_dir/helper.jar"

        # Install every dependency Maven resolved for runtime, including
        # transitive Jackson dependencies, so the launcher's classpath is complete.
        libs_tmp="$(mktemp -d "$jar_dir/.helper-libs.XXXXXX")"
        trap 'rm -rf "$libs_tmp"' EXIT
        cp ./target/libs/*.jar "$libs_tmp/"
        rm -rf "$jar_dir/helper-libs"
        mv "$libs_tmp" "$jar_dir/helper-libs"
        trap - EXIT

        install -m 755 ./script/h-rentcalc.sh "$install_dir/h-rentcalc.sh"
        echo "App installed in $install_dir/h-rentcalc.sh"
        ;;
    Darwin*)
        echo "for MacOS: installing backupdocs"
        mkdir -p "$HOME/.local/bin"
        install -m 755 ./script/h-backupdocs.sh "$HOME/.local/bin/h-backupdocs.sh"
        ;;
    *)
        echo "Unsupported operating system: $machine" >&2
        exit 1
        ;;
esac
