# Filion Releases

> **Project:** Filion
> **Version:** 0.3.0
> **Last Updated:** 2026-12-06

| Version | Release Date | Key Focus |
| :--- | :--- | :--- |
| [v0.3.0](#v030) | 2026-12-06 | Seven 3D formats, circular Studio Lighting dials, multi-page Canvas Sketchbook, Collections, Material 3 Expressive UI, and security hardening |
| [v0.1.0](#v010) | 2026-08-30 | Horizontal folder navigation, recently opened shelf, turntable auto-rotation, multi-touch 360 viewer, splash preloading, and CPU split optimization |
| [v0.0.5](#v005) | 2026-08-01 | Initial public release with vector branding, per-ABI APK splits, debug/release separation, settings, and documentation website |

---

# v0.3.0

**Release Date:** December 6, 2026

**Previous Public Release:** v0.1.0

**Development Range Included:** v0.1.1 through v0.3.0

Filion v0.3.0 expands Filion from a GLB-only viewer into a multi-format offline 3D inspector and vector sketchbook, built with Material 3 Expressive controls, physically calibrated Studio Lighting dials, library collections, and hardened privacy and storage safety.

## Highlights

- **Seven 3D Formats Offline:** Open `.glb`, `.gltf`, `.stl`, `.obj` (with `.mtl` colors), `.ply` (vertex colors and point clouds), `.3mf` (materials and multi-file builds), and `.off`/`.coff` files directly on device, with offline Export as GLB.
- **Circular Studio Lighting Dials:** Adjust scene brightness (`35%` to `300%`) with a rotary dial and orbit the key light 360 degrees with a top-down compass ring and tone presets, tuned so dark metallic PBR models stay clear.
- **Multi-Page Canvas Sketchbook:** Draw with pens, highlighters, shapes, arrows, text, eyedropper, and image underlays across multiple saved sketches, then crop and export PNG, print-scaled PDF, or `.filioncanvas` projects.
- **Material 3 Expressive Redesign:** Unified Light, Dark, and true pure-black OLED themes with six Accent Color palettes, dynamic wallpaper colors, connected button groups, quick-action FAB menu, and refined adaptive/splash icons.
- **Library Collections and Thumbnails:** Browse cached 3D render thumbnails in list or adaptive grid views, filter by folder, collection, format, or favorites, sort naturally, and act on multiple models at once.
- **Privacy and Storage Hardening:** Disables Android cloud backup (`allowBackup="false"`), blocks sibling path traversal, caps malformed archives, and enables full R8 shrinking (15 MB ARM64 APK).

## What's New Since v0.1.0

### Multi-Format 3D Viewer and Studio Lighting

- **Seven Supported Formats:** Added offline parsing and rendering for `.gltf`, `.stl` (including dense binary meshes), `.obj` + `.mtl`, `.ply`, `.3mf`, and `.off`/`.coff` alongside `.glb`.
- **Circular Lighting Controls:** Replaced lighting sliders with a 270-degree Brightness dial, 360-degree Light Orbit ring, and Neutral, Warm, Cool, and Rim presets.
- **Inspection Tools:** Added Solid, Wireframe, and Overlay shading modes, toggleable Ground Grid, Dimensions HUD (size, volume, and print estimate), and Mesh Finish swatches.
- **Camera and Showcase:** Added Front, Side, Top, and Iso presets, persistent Saved Camera Views, built-in animation clip selection, full-screen Showcase Mode, and Previous/Next playlist browsing.
- **Capture and Export:** Added `Save Render` to `Pictures/Filion`, `Sketch on View` to trace over a 3D angle in Canvas, and offline `Export as GLB` for non-glTF meshes.

### Canvas Sketchbook and Export

- **Vector Drawing Tools:** Added freehand Pen (Normal, Smooth, Rough), Highlighter, stroke Eraser, Arrow, Line, Rectangle, Circle, Triangle, Text, and world-space Eyedropper.
- **Stylus and Gestures:** Added stylus pressure width, tilt opacity, hover cursor, hardware eraser tip support, stylus-only mode, and unified pinch-to-zoom and pan gestures.
- **Multi-Page Sketchbook:** Added a Sketchbook gallery with live previews, creating, renaming, duplicating, and deleting sketches, plus `.filioncanvas` import and export.
- **Crop, Paper, and Export:** Added resizable aspect-ratio cropping, adjustable-opacity image underlays, plain/dots/grid/transparent backgrounds, PNG saving, and single-page PDF export.

### Library Organization and Material 3 Expressive UI

- **Collections and Multi-Select:** Added custom Collections, persistent Favorites, auto-appearing format filters, long-press multi-select batch actions, and a Library Overview summary sheet.
- **Adaptive Grid and Thumbnails:** Added cached 3D render thumbnails with a Settings cache manager, adaptive 2-to-4-column grid view, and natural numeric sorting.
- **Expressive Controls:** Replaced legacy chips and headers with Material 3 Expressive connected button groups, pill search with circular action containers, and a Quick Actions FAB menu.
- **Branding and Screens:** Refined the adaptive launcher and splash icons, added an in-app Privacy Policy screen, refreshed About and Open Source Licenses, and updated the project website.

### Privacy, Security, and Performance

- **Strict Offline Storage:** Disabled cloud and device backup transfer (`allowBackup="false"`), released superseded folder grants, and routed app-storage sharing through `FileProvider`.
- **Safe Parsing and Persistence:** Added path-traversal blocking, header and decompression size caps, atomic debounced sketchbook writes, and off-main-thread thumbnail loading.
- **Rendering and Build Hygiene:** Fixed GPU asset leaks across playlist navigation, enabled full R8 bytecode shrinking, upgraded to AGP 9.5.3 / Kotlin 2.4.21 / Filament 1.77.1 / SceneView 4.52.0, and expanded unit and build-convention tests.

---

# v0.1.0

**Release Date:** August 30, 2026

**Previous public release:** v0.0.5

**Development range included:** v0.0.6 through v0.1.0

Filion v0.1.0 introduces a comprehensive overhaul of the Home Screen browsing experience with horizontal folder navigation, real-time model counts, a recently opened models shelf, smooth screensaver turntable auto-rotation, 360-degree multi-touch gestures, startup preloading, and major performance optimizations.

## Highlights

- **Horizontal Folder Navigation**: Browse added storage folders in a horizontal scrolling row with live model count badges, one-tap filtering, and direct folder creation.
- **Recently Opened Shelf**: Instantly access and reopen recently inspected 3D models from a dedicated horizontal shelf located below folders.
- **Turntable Auto-Rotation Mode**: Inspect models hands-free with smooth 360-degree turntable rotation, custom speed presets (Slow, Smooth, Fast), and immersive fullscreen viewing.
- **Multi-Touch 360 Orbit Controls**: Full 1-finger orbit, 2-finger pan translation, 2-finger pinch zoom, 2-finger roll rotation, and double-tap orientation reset.
- **Startup Preload & Fast Scrollbar**: Asynchronous model and folder preloading during the splash screen, combined with a spring-physics fast scrollbar with alphabet index scrubbing.
- **Optimized APK Splits**: Dedicated CPU architecture builds (ARM64, ARMv7, x86, x86_64) reducing download and install size by 60% down to ~12.6 MB.

## What's New Since v0.0.5

### Home Screen & Library Navigation

- **Horizontal Folders Row**: Added interactive filter chips for "All" and each configured scan folder with real-time model count badges and instant "+ Add Folder" creation.
- **One-Tap Folder Filtering**: Selecting a folder filters the model collection below, updating the header to `Models in <Folder>` with a quick "Show all" reset button and folder-specific empty states.
- **Recently Opened Shelf**: Added a horizontal shelf beneath folders for immediate access to recently inspected models, with persistent history saved across sessions.
- **Empty State Display Fix**: Fixed the Home Screen empty state by suppressing the "Models Discovered" header when no models are scanned.
- **Collapsible Top App Bar**: Integrated a collapsible `LargeTopAppBar` with search, refresh, and settings actions that smoothly transitions on list scroll.
- **Pull-to-Refresh**: Added swipe-to-refresh to rescan configured storage roots and refresh discovered models on demand.
- **Fast Scroll Scrubbing**: Integrated `FilionFastScrollbar` with tactile spring stretch, thumb feedback, and dynamic alphabet index tooltips for large collections.

### 3D Viewer & Gesture Controls

- **Turntable Screensaver Mode**: Added hands-free continuous turntable auto-rotation with speed presets (Slow, Smooth, Fast) and active toolbar indicators.
- **Multi-Touch Orbit & Pan**: Added 1-finger unconstrained pitch/yaw orbit, 2-finger pan translation, 2-finger pinch zoom, 2-finger roll rotation, and double-tap orientation reset.
- **Screen Wake Lock**: Integrated automatic display wake locks during 3D model inspection and turntable rotation to prevent screen timeouts.
- **Cross-Screen Motion**: Added smooth fade and scale transitions when entering and leaving the 3D model viewer while preserving list scroll position.

### Performance, Storage & Build Engineering

- **Splash Screen Preloading**: Preloaded themes, scan folders, and local GLB models during the AndroidX splash screen to eliminate startup empty-state flicker.
- **Folder Hierarchy Pruning**: Smart folder management automatically prunes redundant child folders when parent folders are added, avoiding duplicate scans.
- **Path Deduplication**: Canonical document and file path deduplication ensures models never duplicate across overlapping storage roots.
- **CPU Architecture Splits**: Configured split APKs for ARM64-v8a, ARMeabi-v7a, x86, and x86_64 alongside a universal fallback build.
- **R8 & ProGuard Optimization**: Enabled release R8 minification and resource shrinking with dedicated keep rules for Google Filament native C++ bindings and SceneView.
- **Updated Toolchain**: Upgraded Android build toolchain to AGP 9.3.1, Kotlin 2.4.10, and Jetpack Compose BOM 2026.08.00.

---

# v0.0.5

**Release Date:** August 1, 2026

**Initial Public Release**

**Development range included:** v0.0.1 through v0.0.5

Filion v0.0.5 is the initial public release of Filion as a standalone, offline-first 3D GLB model viewer for Android, featuring polished vector branding, custom folder scanning, Storage Access Framework compatibility, package separation, and complete application settings.

## Highlights

- **Google Filament 3D Rendering**: Render 3D GLB models with realistic physically based rendering (PBR) powered by Google Filament and SceneView.
- **Content URI Byte Streaming**: Stream model bytes directly through Android ContentResolver into a direct ByteBuffer for full Storage Access Framework compatibility.
- **Custom Scan Folders**: Select custom directories on device storage to scan and index GLB models recursively with persistent read permissions.
- **Vector Branding & Identity**: Rebuilt the Filion mark as an editable SVG with full-color and themed monochrome Android launcher icons.
- **Settings & Theming**: 4-mode theme selector (System, Light, Dark, OLED Pure Black) with Material 3 dynamic color toggle.
- **Documentation & Privacy**: Dedicated GitHub Pages guide, MIT license, and offline-first processing with zero network permissions.
