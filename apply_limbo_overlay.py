#!/usr/bin/env python3
"""Patch the official Limbo Android x86 frontend with the MOBIUS PC home shell.
The upstream native QEMU library is kept intact; only the Android launcher UI and labels are patched.
"""
from __future__ import annotations
import argparse
import shutil
from pathlib import Path
import xml.etree.ElementTree as ET

ANDROID = "http://schemas.android.com/apk/res/android"
TOOLS = "http://schemas.android.com/tools"
ET.register_namespace("android", ANDROID)
ET.register_namespace("tools", TOOLS)


def attr(name: str) -> str:
    return f"{{{ANDROID}}}{name}"


def patch_manifest(path: Path) -> None:
    tree = ET.parse(path)
    root = tree.getroot()
    # Keep APK metadata aligned with the branded MOBIUS build.
    root.set(attr("versionCode"), "50001")
    root.set(attr("versionName"), "0.5.0-qemu-x86_64")
    app = root.find("application")
    if app is None:
        raise RuntimeError(f"<application> not found in {path}")

    app.set(attr("label"), "MOBIUS PC")
    app.set(attr("icon"), "@drawable/mobius_launcher")

    found_limbo = False
    for activity in list(app.findall("activity")):
        name = activity.get(attr("name"), "")
        if name.endswith("LimboEmuActivity"):
            found_limbo = True
            for intent_filter in list(activity.findall("intent-filter")):
                actions = [a.get(attr("name"), "") for a in intent_filter.findall("action")]
                categories = [c.get(attr("name"), "") for c in intent_filter.findall("category")]
                if "android.intent.action.MAIN" in actions and "android.intent.category.LAUNCHER" in categories:
                    activity.remove(intent_filter)

    if not found_limbo:
        raise RuntimeError("LimboEmuActivity entry was not found; upstream manifest changed")

    # Ensure repeated runs do not duplicate the MOBIUS launcher activity.
    for activity in list(app.findall("activity")):
        if activity.get(attr("name"), "").endswith("MobiusHomeActivity"):
            app.remove(activity)

    launcher = ET.Element("activity", {
        attr("name"): ".MobiusHomeActivity",
        attr("label"): "MOBIUS PC",
        attr("configChanges"): "orientation|screenSize|keyboardHidden",
        attr("screenOrientation"): "sensorLandscape",
        attr("theme"): "@android:style/Theme.Material.NoActionBar",
    })
    filt = ET.SubElement(launcher, "intent-filter")
    ET.SubElement(filt, "action", {attr("name"): "android.intent.action.MAIN"})
    ET.SubElement(filt, "category", {attr("name"): "android.intent.category.LAUNCHER"})
    app.insert(0, launcher)

    path.write_bytes(b'<?xml version="1.0" encoding="UTF-8"?>\n' + ET.tostring(root, encoding="utf-8"))


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--limbo-root", required=True, type=Path)
    parser.add_argument("--project-root", required=True, type=Path)
    args = parser.parse_args()

    limbo = args.limbo_root.resolve()
    project = args.project_root.resolve()
    module = limbo / "limbo-android-x86"
    assets = module / "src/main/assets/mobius"
    java_dir = module / "src/main/java/com/limbo/emu/main"
    res_dir = module / "src/main/res/drawable-nodpi"
    manifest = module / "src/main/AndroidManifest.xml"
    gradle = module / "build.gradle"
    strings = module / "src/main/res/values/strings.xml"

    if not manifest.exists() or not gradle.exists():
        raise RuntimeError("Upstream Limbo layout does not match expected project structure")

    assets.mkdir(parents=True, exist_ok=True)
    java_dir.mkdir(parents=True, exist_ok=True)
    res_dir.mkdir(parents=True, exist_ok=True)
    shutil.copy2(project / "app/src/main/assets/index.html", assets / "index.html")
    shutil.copy2(project / "engine-overlay/MobiusHomeActivity.java", java_dir / "MobiusHomeActivity.java")
    shutil.copy2(project / "assets/mobius_launcher.png", res_dir / "mobius_launcher.png")

    # Brand the app without changing upstream Java package names used by native JNI glue.
    gradle_text = gradle.read_text()
    gradle_text = gradle_text.replace('applicationId "com.limbo.emu.main"', 'applicationId "com.mobiuspc.app"')
    gradle_text = gradle_text.replace('versionCode 60001', 'versionCode 50001')
    gradle_text = gradle_text.replace('versionName "6.0.1-x86"', 'versionName "0.5.0-qemu-x86_64"')
    gradle.write_text(gradle_text)

    if strings.exists():
        string_text = strings.read_text()
        string_text = string_text.replace('<string name="app_name">Limbo x86 PC Emulator</string>', '<string name="app_name">MOBIUS PC</string>')
        string_text = string_text.replace('<string name="app_short_name">Limbo x86</string>', '<string name="app_short_name">MOBIUS PC QEMU</string>')
        strings.write_text(string_text)

    patch_manifest(manifest)
    print("MOBIUS overlay applied: launcher activity + web shell + app branding.")


if __name__ == "__main__":
    main()
