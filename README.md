<p align="center">
  <img src="assets/Filion.svg" alt="Filion Logo" width="120"/>
</p>

<h1 align="center"><a href="https://qtremors.github.io/filion/">Filion</a></h1>

<p align="center">
  A private, modern Android 3D model viewer.
</p>

<p align="center">
  <a href="https://github.com/qtremors/filion/releases/latest">
    <img src="https://img.shields.io/github/v/release/qtremors/filion?label=Download%20APK&color=2da44e&logo=android&logoColor=white" alt="Download APK" height="32">
  </a>
</p>

<p align="center">
  <a href="https://github.com/qtremors/filion/releases"><img src="https://img.shields.io/github/downloads/qtremors/filion/total?label=Total%20Downloads&color=0969da" alt="Total Downloads"></a>
  <a href="https://github.com/qtremors/filion/releases"><img src="https://img.shields.io/github/downloads/qtremors/filion/latest/total?label=Latest%20Downloads&color=2da44e" alt="Latest Downloads"></a>
</p>
<p align="center">
  <img src="https://img.shields.io/badge/Android-11%2B-34A853?logo=android" alt="Android 11+">
  <img src="https://img.shields.io/badge/License-MIT-blue" alt="License">
</p>

> [!NOTE]
> **Privacy first:** Filion does not request `android.permission.INTERNET`. Your 3D models and usage data stay on your device.

## Why Filion

Filion is an offline Android 3D model viewer built for inspecting `.glb`, `.gltf`, `.stl`, `.obj`, `.ply`, `.3mf`, and `.off` models with smooth touch controls, real-time rendering, and folder scanning. It has no ads, trackers, accounts, network access, or hidden data collection.

## Download

Download the latest APK from [GitHub Releases](https://github.com/qtremors/filion/releases) and install it on a device running Android 11 or newer.

Filion uses Android's Storage Access Framework to access chosen folders and scan for supported 3D models safely.

## Features

- **Private and offline:** No ads, accounts, trackers, cloud backup, or internet permission.
- **Multi-format 3D rendering:** Load `.glb`, `.gltf`, `.stl`, `.obj` (with `.mtl` colors), `.ply`, `.3mf`, and `.off`/`.coff` models offline, with shading modes, ground grid, dimensions HUD, saved camera views, and offline GLB export.
- **3D model inspection:** 360-degree free orbit, 2-finger pan, pinch zoom, roll rotation, double-tap reset, and built-in animation playback.
- **Auto-rotate and showcase:** Smooth turntable presentation mode with customizable rotation speeds and full-screen showcase view.
- **Studio lighting and environment:** Tactile circular brightness and 360-degree light orbit dials, tone presets, and theme, dark, or light backdrops.
- **Library organization:** Recursive SAF folder scanning, live search, format filters, custom collections, favorites, multi-select batch actions, and cached 3D thumbnails.
- **System intent integration:** Open supported 3D model files directly from file managers, downloads, or external applications via `ACTION_VIEW` intents.
- **Model information:** Inspect file names, byte sizes, mesh/triangle stats, bounding-box dimensions, print estimates, and document URI references.
- **Sharing and export:** Share models, save 3D renders to `Pictures/Filion`, or export non-glTF meshes as portable `.glb` files.
- **Canvas sketchbook:** Multi-page vector sketchbook with pens, shapes, arrows, text, eyedropper, image underlays, aspect-ratio crop, PNG/PDF export, and `.filioncanvas` project files.
- **Material 3 Expressive UI:** System, Light, Dark, and true pure-black OLED themes with six Accent Color presets, dynamic Material You wallpaper matching, and fluid spring motion.

## Community and Support

- Join the [Discord community](https://discord.gg/QgUjuNj9U8).
- Report bugs or request features through [GitHub Issues](https://github.com/qtremors/filion/issues).
- Review changes in the [changelog](CHANGELOG.md).
- Read the [privacy policy](PRIVACY.md).

## Credits

Filion is built by [Tremors](https://github.com/qtremors) with Kotlin and the Android platform. Thanks to the maintainers of:

- [Google Filament](https://github.com/google/filament) and [SceneView](https://github.com/SceneView/sceneview) for 3D graphics rendering and glTF/GLB loading
- [AndroidX](https://developer.android.com/jetpack/androidx), [Jetpack Compose](https://developer.android.com/compose), and [Material 3](https://m3.material.io/)
- [Kotlin](https://kotlinlang.org/) and [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines)

The app's **Settings → About → Open Source Licenses** screen lists its runtime libraries and their licenses. Third-party notices are documented in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## For Developers

Architecture, project structure, technology choices, setup, build commands, testing, convention checks, and release signing live in [DEVELOPMENT.md](DEVELOPMENT.md).

## License

Filion is available as open source under the [MIT License](LICENSE.md).

---

<p align="center">
  Made by <a href="https://github.com/qtremors">Tremors</a>
</p>
