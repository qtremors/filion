# Filion Developer Documentation

> Architecture, implementation notes, conventions, and verification guidance for Filion development.

**Version:** 0.3.0 | **Last Updated:** 2026-12-06
**Scope:** Internal development, 3D rendering architecture, Canvas engine, UI paradigms, testing, and release maintenance.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Runtime Flow](#runtime-flow)
- [Core Concepts](#core-concepts)
  - [Model Loading and 3D Rendering](#model-loading-and-3d-rendering)
  - [Folder Scanning and SAF Grants](#folder-scanning-and-saf-grants)
  - [Viewer Controls and Studio Lighting](#viewer-controls-and-studio-lighting)
  - [Canvas Engine and Sketchbook Persistence](#canvas-engine-and-sketchbook-persistence)
- [Naming Conventions](#naming-conventions)
- [Configuration](#configuration)
- [Security and Privacy Practices](#security-and-privacy-practices)
- [Error Handling](#error-handling)
- [Testing Suite](#testing-suite)
- [Build and Release Engineering](#build-and-release-engineering)
- [Website](#website)
- [Project Auditing and Quality Standards](#project-auditing-and-quality-standards)

---

## Architecture Overview

Filion is an **offline Android 3D model viewer and vector sketchbook** built with Jetpack Compose (Material 3 Expressive), Kotlin Coroutines, and Google Filament / SceneView. It uses immutable UI state models, explicit Storage Access Framework (SAF) URI handling, and on-device multi-format mesh conversion.

```mermaid
graph TD
    A["Compose UI (MainActivity + Screens)"] -->|user actions / intents| B["Navigation & State (AppNavigation + ModelViewerState + CanvasState)"]
    B -->|content URI streams| C["ModelViewerLoader + Mesh Parsers (GLB / glTF / STL / OBJ / PLY / 3MF / OFF)"]
    C -->|ByteBuffer + MeshGlbBuilder| D["SceneView + Filament Engine (3D Scene Graph + Studio Lighting)"]
    B -->|persisted preferences| E["FilionPreferences (SharedPreferences)"]
    E -->|recursive SAF cursor scan| F["Storage Access Framework (DocumentsContract)"]
    B -->|Mutex atomic storage| G["CanvasSketchbookStore & ModelThumbnailCache"]
```

### Key Architectural Decisions

| Decision | Rationale |
|----------|-----------|
| **Content URI Streaming to ByteBuffer** | Direct file paths fail on modern Android document providers. Streaming bytes through `ContentResolver` into a `ByteBuffer` works reliably across SAF, downloads, and third-party file managers. |
| **Offline Multi-Format GLB Builder** | STL, OBJ (+MTL), PLY, 3MF, and OFF/COFF meshes are parsed on device with validation and size caps, then packaged into glTF 2.0 binary (`MeshGlbBuilder`) so Filament renders every format with unified PBR shading, wireframe overlays, and one-tap GLB export. |
| **Independent Viewer State** | Model loading, touch gestures, circular Studio Lighting dials, shading modes, and backdrop selection are decoupled so control updates never trigger redundant model reloads. |
| **Offline-First Privacy** | The manifest omits `android.permission.INTERNET` and disables Android cloud/device backup (`android:allowBackup="false"`) so 3D assets, preferences, and sketches stay strictly on device. |
| **Persistent Folder Grants** | Android SAF tree URIs are saved with persistable read permissions, deduplicated hierarchically, and scanned recursively via `DocumentsContract` cursors. |
| **ProGuard and R8 Optimization** | R8 minification and resource shrinking shrink app bytecode while keeping Filament JNI bridges, SceneView classes, and Compose reflection targets intact. |
| **CPU Architecture Splits** | Per-ABI APK splits reduce download and install size on 64-bit ARM devices while still shipping a universal fallback APK. |

---

## Technology Stack

| Area | Technology |
|------|------------|
| Language and Toolchain | Kotlin 2.4.21, Java 21 Gradle daemon, JVM 11 bytecode target, Gradle 9.8.2, Android Gradle Plugin 9.5.3 |
| Android Platform | compileSdk/targetSdk 37, minSdk 30, AndroidX Core KTX, Core Splashscreen 1.2.0, Lifecycle Runtime KTX, Activity Compose |
| UI and Design | Jetpack Compose BOM 2026.09.00, Material 3 1.5.0 (Expressive APIs), Material Icons Extended |
| 3D Graphics and Engine | Google Filament 1.77.1 (`filament-android`, `gltfio-android`, `filament-utils-android`) and SceneView 4.52.0 |
| State and Concurrency | Kotlin Coroutines Android 1.11.0, Compose state holders, Mutex-serialized disk stores |
| Persistence | SharedPreferences (`FilionPreferences`), private sketchbook files (`CanvasSketchbookStore`), bounded disk thumbnail cache (`ModelThumbnailCache`) |
| Verification and Testing | JUnit 4, Robolectric 4.18.1 (SDK 34), custom Gradle `build-logic` convention checks |

Versions are centralized in [filion-app/gradle/libs.versions.toml](filion-app/gradle/libs.versions.toml).

---

## Project Structure

```text
filion-app/
├── app/
│   ├── proguard-rules.pro          R8 rules for Filament JNI and SceneView classes
│   ├── build.gradle.kts            App module build configuration, packaging, and ABI splits
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml Manifest with 3D model intent filters and FileProvider
│       │   ├── java/dev/qtremors/filion/
│       │   │   ├── MainActivity.kt         App shell, onNewIntent, SAF pickers, and folder scanner
│       │   │   ├── AppNavigation.kt        Screen destinations and back-stack helpers
│       │   │   ├── ModelTarget.kt          Model metadata model and natural sorting
│       │   │   ├── about/                  About, Privacy, and Open Source Licenses screens
│       │   │   ├── canvas/
│       │   │   │   ├── drawing/            Background, Stroke renderers, PNG/PDF export, .filioncanvas I/O
│       │   │   │   ├── input/              Stylus pressure, tilt, and eraser detection
│       │   │   │   ├── model/              Strokes, text items, tools, backgrounds, underlays
│       │   │   │   ├── persistence/        CanvasSketchbookStore and legacy migration
│       │   │   │   ├── state/              CanvasState and Undo/Redo CanvasHistory
│       │   │   │   └── ui/                 CanvasViewport, toolbars, color picker, crop overlay, sketchbook sheet
│       │   │   ├── home/                   HomeScreen, CollectionsSheet, LibraryOverviewSheet
│       │   │   ├── settings/               SettingsScreen, ThemeModeSelector, FilionPreferences
│       │   │   ├── theme/                  Material 3 Expressive colors, typography, shapes, spacing, motion
│       │   │   ├── ui/                     Shared Expressive controls, FilionSlider, FilionFastScrollbar, badges
│       │   │   └── viewer/                 ModelViewerScreen, Chrome (circular lighting dials), State, Loader,
│       │   │                               MeshGlbBuilder, ModelThumbnailCache, and STL/OBJ/PLY/3MF/OFF loaders
│       │   └── res/                        Strings, adaptive/splash icons, XML themes, FileProvider and backup rules
│       └── test/
│           └── java/dev/qtremors/filion/   Unit and Robolectric regression tests
├── build-logic/                            Composite build for conventions and release checks
│   └── src/main/kotlin/dev/qtremors/filion/buildlogic/
│       └── FilionAndroidApplicationConventionsPlugin.kt
└── gradle/
    └── libs.versions.toml                  Centralized version catalog
```

---

## Runtime Flow

1. **Intent Launch or Library Selection**:
   The user opens a supported 3D model (`.glb`, `.gltf`, `.stl`, `.obj`, `.ply`, `.3mf`, `.off`, `.coff`) from Home, an external file manager (`ACTION_VIEW` handled by `onCreate` and `onNewIntent`), or the system document picker.
2. **URI Resolution and Preload**:
   `MainActivity` resolves canonical keys (`canonicalKeyForUri`), metadata, and folder membership, passing the `ModelTarget` to `ModelViewerScreen`.
3. **Loading and Mesh Packaging**:
   `ModelViewerLoader` streams bytes through `ContentResolver.openInputStream(uri)`. Native `.glb` and `.gltf` files load directly into `gltfio` (with safe sibling resource resolution and path-traversal blocking). `.stl`, `.obj` (+`.mtl`), `.ply`, `.3mf`, and `.off`/`.coff` files are parsed with bounds/size checks and converted on device via `MeshGlbBuilder`.
4. **Scene Initialization**:
   `ModelViewerScreen` mounts a single `SceneView` surface across playlist navigation, attaches Filament `ModelNode` instances, applies physically calibrated Studio Lighting (key light, IBL, opposite wrap fill, camera exposure), and disposes replaced `FilamentAsset` GPU resources deterministically.
5. **Interactive Controls and Canvas Handoff**:
   `ModelViewerChrome` provides floating controls for circular Studio Lighting dials, camera presets, saved camera views, shading modes, ground grid, dimensions HUD, animation playback, snapshot saving, GLB export, and one-tap `Sketch on View` into the Canvas sketchbook.

---

## Core Concepts

### Model Loading and 3D Rendering

Filion reads content URIs through `ContentResolver` rather than raw filesystem paths to stay compatible with Android SAF and sandboxed providers.

- **Buffer Strategy**: Model payloads are validated and loaded into direct `ByteBuffer` instances before being handed to `ModelLoader`.
- **GPU Lifecycle**: Replaced or closed `FilamentAsset` instances are explicitly destroyed so GPU buffers do not leak across playlist navigation or viewer exit.
- **Thumbnail Cache**: `ModelThumbnailCache` captures rendered model snapshots only after `ModelLoader` finishes and non-blank frames are present, composites them over the active backdrop, serializes disk access with a `Mutex`, and prunes cache entries beyond 200 files or 25 MB.

### Folder Scanning and SAF Grants

1. The user selects a directory via `Intent.ACTION_OPEN_DOCUMENT_TREE`.
2. Filion persists read permission via `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)`.
3. Hierarchical deduplication merges subfolders when a parent is added (releasing superseded child grants) and skips folders already covered by a parent.
4. `MainActivity` scans trees recursively via `DocumentsContract` cursors with cancellation checks and null-safe cursor handling.
5. Removing a folder in Settings deletes the preference and releases the persistable grant when Android allows.

### Viewer Controls and Studio Lighting

- **Studio Lighting Dials**: Brightness (`35%` to `300%`) uses a 270-degree rotary dial, paired with a 360-degree top-down Light Orbit compass ring with directional light ray feedback and haptic detents.
- **On-Demand Rendering**: Light, camera, and material mutations notify `RenderInvalidator` so `FrameRatePolicy.OnDemand` redraws immediately while resting at 0 FPS when idle.

### Canvas Engine and Sketchbook Persistence

- **Unified Gesture Engine**: `CanvasViewport` runs a single `awaitEachGesture` pipeline handling stylus-only finger panning, 2-finger pinch/zoom without stray dots, hardware stylus eraser tips, and world-space Eyedropper sampling across text, strokes, shapes, arrows, and alpha-blended underlays.
- **Sketchbook Storage**: `CanvasSketchbookStore` serializes mutations behind a `Mutex`, writes atomically via temp files, debounces auto-saves (600 ms with flush on exit), and decodes gallery previews off the main thread.

---

## Naming Conventions

### File and Class Names

- **Screens and Components:** PascalCase with descriptive suffixes (e.g., `ModelViewerScreen.kt`, `SettingsScreen.kt`).
- **State Holders:** PascalCase with `State` suffix (e.g., `ModelViewerState.kt`, `CanvasState.kt`).
- **Preferences:** `FilionPreferences.kt`.

### Method Signatures

| Prefix | Intent | Example |
|--------|--------|---------|
| `load` | Read state or model bytes | `loadModel(uri)` |
| `navigate` | Transition screens | `navigateTo(destination)` |
| `on` | Event callbacks | `onModelLoaded`, `onDismiss` |
| `toggle` | Flip boolean state or control | `toggleControl(control)` |
| `get` / `resolve` | Fetch or compute values | `resolveDisplayName(uri)` |
| `is` / `has` | Boolean checks | `isLoading`, `hasGrant()` |

---

## Configuration

### Compilation Metrics

| Attribute | Configuration Value |
|-----------|--------------------|
| **Namespace** | `dev.qtremors.filion` |
| **Compile SDK** | 37 |
| **Target SDK** | 37 |
| **Min SDK** | 30 |
| **Version Code** | 30 |
| **Version Name** | `0.3.0` |
| **Java Target** | JVM 11 |
| **Gradle Version** | 9.8.2 |
| **Gradle JVM** | JDK 21 |
| **Kotlin Version** | 2.4.21 |
| **AGP Version** | 9.5.3 |
| **Compose BOM** | 2026.09.00 |

---

## Security and Privacy Practices

1. **No Network Access:** The manifest omits `android.permission.INTERNET`, ensuring model data and sketches remain strictly on device.
2. **Strict Backup Exclusion:** `android:allowBackup="false"` and explicit `backup_rules.xml` / `data_extraction_rules.xml` prevent preferences, folder grants, and local sketches from leaving the device through system backups.
3. **Scoped SAF and FileProvider Sharing:** Model reads use SAF content URIs, and sharing app-storage `file://` targets converts URIs via `FileProvider` with temporary read grants.
4. **Parser Hardening:** Sibling `.gltf` / `.obj` `mtllib` lookups reject path traversal (`..`), and PLY, OFF, 3MF, and `.filioncanvas` ZIP readers enforce header and decompression size caps.
5. **R8 Shrinking:** Release builds run R8 minification and resource shrinking without blanket app-package keep rules, preserving only required Filament JNI and SceneView entry points.

---

## Error Handling

- **Coroutines:** Background tasks use structured concurrency and rethrow `CancellationException` properly.
- **Model Loader:** Stream, parse, or permission failures display user-facing error banners in `ModelViewerChrome` without crashing.
- **External Intents:** All `openUri` and chooser launches are guarded so missing browser or viewer apps show a toast instead of throwing `ActivityNotFoundException`.
- **Grant Validation:** Revoked or missing SAF folder URIs are caught during scanning without blocking other folders.

---

## Testing Suite

Filion uses JVM unit tests, Robolectric tests (`@Config(sdk = [34])`), and Gradle TestKit build-logic verification tests.

### Verification Commands

Run commands serially from `filion-app/` with JDK 21 and Android SDK 37 installed (`.\gradlew.bat` on Windows):

```bash
# Run build-logic tests, app unit tests, string check, and build conventions
./gradlew :build-logic:test :app:testDebugUnitTest checkProductionStrings :app:verifyFilionBuildConventions

# Run Android Lint
./gradlew :app:lintDebug

# Generate debug APKs
./gradlew :app:assembleDebug

# Generate minified and shrunk release APKs
./gradlew :app:assembleRelease
```

---

## Build and Release Engineering

Run commands from `filion-app/` with JDK 21 and Android SDK 37 installed. Use `gradlew.bat` on Windows.

### APK Naming Standards

Running `./gradlew :app:assembleRelease` produces per-ABI split APKs plus a universal fallback:

- **64-bit ARM (recommended):** `app/build/outputs/apk/release/Filion-0.3.0-arm64-v8a.apk`
- **32-bit ARM:** `app/build/outputs/apk/release/Filion-0.3.0-armeabi-v7a.apk`
- **64-bit x86:** `app/build/outputs/apk/release/Filion-0.3.0-x86_64.apk`
- **32-bit x86:** `app/build/outputs/apk/release/Filion-0.3.0-x86.apk`
- **Universal:** `app/build/outputs/apk/release/Filion-0.3.0.apk`

---

## Website

The project site in `docs/` is served by GitHub Pages: plain HTML, CSS, and JavaScript, pure black only, with no build step.

| Part | Notes |
|------|-------|
| **Base kit** | `boot.js`, `kit.js`, `kit.css`, `assets/Tremors.svg`, and the Roboto Flex font provide the shared page shell and GitHub stats loader. |
| **Site files** | `index.html` and `site.css` hold Filion's own Hero, Viewer, Canvas, Privacy, FAQ, Download, Developer, and Credits sections. |
| **Colors** | Pure black surfaces from `kit.css`; accent roles in `site.css` from Material Color Utilities `SchemeTonalSpot` (dark), seed `#285cdd`. |
| **Icons** | Inline SVG sprite using Lucide and Simple Icons paths. |
| **Live data** | `kit.js` fills stars, forks, downloads, the latest version, and the per-ABI APK list from the GitHub API, the only outside host. |
| **Security** | A Content Security Policy blocks inline scripts and style attributes. |

---

## Project Auditing and Quality Standards

When reviewing code changes, ensure:
1. **No Hardcoded UI Strings:** UI text must be defined in `res/values/strings.xml` to pass `checkProductionStrings`.
2. **Version and Changelog Sync:** `versionCode` matches `versionName` without dots (`0.3.0` -> `30`) and has a matching `## [X.Y.Z]` entry in `CHANGELOG.md`, verified by `verifyFilionBuildConventions`.
3. **Content URI Safety:** Never replace content URI streaming with raw filesystem paths.
4. **Memory Safety:** Filament native instances and bitmaps must be disposed cleanly when replaced or closed.
5. **Robolectric Configuration:** Unit tests extending Android context specify `@Config(sdk = [34])`.
