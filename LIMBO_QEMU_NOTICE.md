# MOBIUS PC — QEMU/Limbo engine notices

The engine build workflow fetches the public `limboemu/limbo` source tree at build time and applies the MOBIUS PC launcher overlay. The Limbo project states that its source is licensed under GNU GPL version 2; QEMU also carries its own licensing and notices. The build therefore retains the upstream project's license and must not be redistributed as a closed-source derivative without meeting the relevant license terms.

Upstream source: https://github.com/limboemu/limbo
Upstream developer build documentation: https://github.com/limboemu/limbo/blob/master/README.developers

The MOBIUS PC overlay added by this project consists of:
- `engine-overlay/MobiusHomeActivity.java`
- `scripts/apply_limbo_overlay.py`
- `app/src/main/assets/index.html`
- `assets/mobius_launcher.png`

The workflow downloads QEMU 5.1.0 and the exact dependency versions documented by the selected Limbo branch. The OS ISO is not bundled. Anyone redistributing the resulting APK should retain these notices and provide the corresponding modified source/patches as required by the upstream licenses.
