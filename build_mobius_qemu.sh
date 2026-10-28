#!/usr/bin/env bash
# Builds an Android-10-compatible x86_64 guest emulator using Limbo's QEMU 5.1.0 port.
# Run this on Linux with Android SDK/NDK 23.1.7779620 installed. GitHub Actions does this automatically.
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD_DIR="${ROOT}/.build"
LIMBO_DIR="${LIMBO_DIR:-${BUILD_DIR}/limbo}"
mkdir -p "$BUILD_DIR" "${ROOT}/build-output"

PINNED_LIMBO_REF="887c6a68cd6b414377d7f8071bc12bbc16e59809"
LIMBO_REF="${LIMBO_REF:-${PINNED_LIMBO_REF}}"
if [[ ! -d "${LIMBO_DIR}/.git" ]]; then
  mkdir -p "$(dirname "$LIMBO_DIR")"
  git clone --depth 1 --branch master https://github.com/limboemu/limbo.git "$LIMBO_DIR"
fi
if [[ "$(git -C "$LIMBO_DIR" rev-parse HEAD)" != "$LIMBO_REF" ]]; then
  git -C "$LIMBO_DIR" fetch --depth 1 origin "$LIMBO_REF"
  git -C "$LIMBO_DIR" checkout --detach "$LIMBO_REF"
fi

JNI="${LIMBO_DIR}/limbo-android-lib/src/main/jni"
PATCHES="${JNI}/patches"
if [[ ! -d "$JNI" ]]; then echo "ERROR: Limbo jni source directory was not found." >&2; exit 2; fi

# The Android 10-friendly Limbo branch supports QEMU 5.1.0 and NDK r23/clang.
# Download upstream sources; patches are taken from the same Limbo GPL-2.0 source tree.
download() {
  local url="$1" output="$2"
  if [[ ! -s "$output" ]]; then
    echo "Downloading $(basename "$output")"
    curl --fail --location --retry 3 --retry-delay 2 "$url" --output "$output"
  fi
}
extract_dir() {
  local archive="$1" dirname="$2"
  if [[ ! -d "${JNI}/${dirname}" ]]; then
    tar -xf "$archive" -C "$JNI"
    local extracted
    extracted="$(find "$JNI" -maxdepth 1 -mindepth 1 -type d -name "${dirname}*" -print -quit)"
    if [[ -z "$extracted" ]]; then echo "Could not extract ${dirname} from ${archive}" >&2; exit 3; fi
    [[ "$extracted" == "${JNI}/${dirname}" ]] || mv "$extracted" "${JNI}/${dirname}"
  fi
}

TMP="${BUILD_DIR}/downloads"
mkdir -p "$TMP"
download "https://download.qemu.org/qemu-5.1.0.tar.xz" "$TMP/qemu-5.1.0.tar.xz"
download "https://download.gnome.org/sources/glib/2.56/glib-2.56.1.tar.xz" "$TMP/glib-2.56.1.tar.xz"
download "https://sourceware.org/pub/libffi/libffi-3.3.tar.gz" "$TMP/libffi-3.3.tar.gz"
download "https://www.cairographics.org/releases/pixman-0.40.0.tar.gz" "$TMP/pixman-0.40.0.tar.gz"
download "https://www.libsdl.org/release/SDL2-2.0.8.tar.gz" "$TMP/SDL2-2.0.8.tar.gz"

extract_dir "$TMP/qemu-5.1.0.tar.xz" "qemu"
extract_dir "$TMP/glib-2.56.1.tar.xz" "glib"
extract_dir "$TMP/libffi-3.3.tar.gz" "libffi"
extract_dir "$TMP/pixman-0.40.0.tar.gz" "pixman"
extract_dir "$TMP/SDL2-2.0.8.tar.gz" "SDL2"

apply_patch() {
  local dir="$1" file="$2"
  if [[ ! -f "$dir/.mobius_patch_${file}" ]]; then
    echo "Applying ${file}"
    (cd "$dir" && patch --batch --forward -p1 < "${PATCHES}/${file}")
    touch "$dir/.mobius_patch_${file}"
  fi
}
apply_patch "${JNI}/qemu" "qemu-5.1.0.patch"
apply_patch "${JNI}/glib" "glib-2.56.1.patch"
apply_patch "${JNI}/SDL2" "sdl2-2.0.8.patch"

NDK="${ANDROID_NDK_HOME:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/ndk/23.1.7779620}"
if [[ ! -d "$NDK" ]]; then
  echo "ERROR: Android NDK r23b not found at ${NDK}. Install ndk;23.1.7779620." >&2
  exit 4
fi
export NDK_ROOT="$NDK"
export NDK_ENV=linux-x86_64
export USE_GCC=false
export NDK_PLATFORM_API=21
export BUILD_HOST=arm64-v8a
export BUILD_GUEST=x86_64-softmmu
export USE_QEMU_VERSION=5.1.0
export BUILD_THREADS="${BUILD_THREADS:-3}"
export USE_SDL=true
export USE_SDL_AUDIO=true
export USE_AAUDIO=true

printf '\nBuilding QEMU native libraries for ARM64 Android host / x86_64 guest...\n'
make -C "$JNI" limbo

if [[ ! -f "${LIMBO_DIR}/limbo-android-x86/src/main/jniLibs/arm64-v8a/libqemu-system-x86_64.so" ]]; then
  echo "ERROR: QEMU shared library was not produced. Check the build log." >&2
  exit 5
fi

python3 "${ROOT}/scripts/apply_limbo_overlay.py" --limbo-root "$LIMBO_DIR" --project-root "$ROOT"

# Produce the actual APK with QEMU's native frontend and the MOBIUS home shell.
cd "$LIMBO_DIR"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$ANDROID_SDK_ROOT" ]]; then
  echo "ERROR: ANDROID_HOME/ANDROID_SDK_ROOT is not set." >&2
  exit 7
fi
chmod +x ./gradlew
./gradlew --no-daemon :limbo-android-x86:assembleDebug
APK="${LIMBO_DIR}/limbo-android-x86/build/outputs/apk/debug/limbo-android-x86-debug.apk"
if [[ ! -f "$APK" ]]; then
  APK="$(find "${LIMBO_DIR}/limbo-android-x86/build/outputs/apk/debug" -maxdepth 1 -type f -name '*.apk' -print -quit)"
fi
if [[ -z "${APK:-}" || ! -f "$APK" ]]; then echo "ERROR: APK output not found." >&2; exit 6; fi
cp "$APK" "${ROOT}/build-output/MOBIUS_PC_QEMU_x86_64_debug.apk"
cat > "${ROOT}/build-output/BUILD_INFO.txt" <<EOF
MOBIUS PC QEMU Engine Build
App ID: com.mobiuspc.app
Minimum Android: 5.0 (API 21) according to upstream module; target SDK inherited from Limbo 6.x branch.
Host architecture: arm64-v8a (Android tablet)
Guest architecture: x86_64-softmmu
QEMU upstream port: 5.1.0, patched by Limbo for Android
Limbo source ref: ${LIMBO_REF:-master}
Native engine: ${LIMBO_DIR}/limbo-android-x86/src/main/jniLibs/arm64-v8a/libqemu-system-x86_64.so
Limitations: x86_64 is software-emulated on ARM64 and may be slow. No operating system image is bundled.
EOF
printf '\nSUCCESS: %s\n' "${ROOT}/build-output/MOBIUS_PC_QEMU_x86_64_debug.apk"
