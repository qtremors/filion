# Filion Changelog

> **Project:** Filion
> **Version:** 0.3.0
> **Last Updated:** 2026-12-06

---

## [0.3.0] - 2026-12-06

- Fixed the OLED theme to use true pure-black page surfaces while keeping modal sheets and cards cleanly elevated.
- Added six Accent Color presets (Cobalt, Slate, Emerald, Amber, Rose, and Violet) in Settings alongside Dynamic Color.
- Started 3D viewer lighting at 100% original brightness, persisted lighting settings, centered the brightness dial at 100% (10% to 300%) with hard end stops, removed Dim/Normal/Bright presets, and locked model thumbnails to original lighting.
- Eliminated home list scroll lag by deferring popup menus, removing per-pixel scrollbar recompositions, and caching missing thumbnail lookups.
- Updated the documentation, release notes, privacy policy, open-source credits, and website for all seven 3D formats and recent viewer and canvas features.
- Removed unused string resources, build flags, catalog entries, and template tests.
- Added release metadata and changelog checks to the build verification suite.
- Added unit tests for theme accents, OLED surfaces, camera bookmarks, file keys, eyedropper sampling, and PDF page sizing.

## [0.2.9] - 2026-12-06

- Replaced the 3D Viewer Studio Lighting sliders with tactile circular controls: a 270-degree rotary Brightness dial (`35%` to `300%`) and a 360-degree top-down Light Orbit compass ring with a live directional light ray and haptic detents.
- Rewrote `CanvasViewport` onto a single unified gesture recognizer fixing Stylus-Only finger panning, 2-finger pinch/zoom without stray pen dots or gesture restarts, hardware stylus eraser tip handling, and pixel-accurate world-space Eyedropper sampling (covering text items, shapes, arrows, and alpha-blended underlays).
- Upgraded `CanvasCropOverlay` with interactive corner and edge resize handles, pixel-accurate aspect ratio presets, off-main-thread cropping, safe preview bitmap recycling, world-aligned underlay rendering in `CanvasExportHelper`, and print-scaled single-page PDF output.
- Improved Canvas Undo/Redo with batched erase gestures that preserve stroke Z-order, undoable `Invert Tones`, single-step slider commit hooks (`onValueChangeFinished`) for text size and underlay opacity, underlay opacity/position persistence in `.filioncanvas` projects, luminance-adaptive dot/grid contrast, and fixed Dark-mode Theme Default checkmark tint.
- Hardened lifecycle and storage handling in `MainActivity` and `FilionPreferences`: added `onNewIntent` for `singleTop` external opens, `rememberSaveable` navigation/viewer/selection survival across rotation, single startup `Deferred` preload without duplicate scanning, unified `canonicalKeyForUri`, persistable URI permission release on subsumed folders and evicted recents, null-safe cancellable SAF scanning, synchronized preference mutations, adaptive Grid scroll sync, and stale filter auto-clearing on Home.
- Polished `FilionFastScrollbar` (hiding when non-scrollable, `rememberUpdatedState` + `try/finally` drag cleanup, RTL-safe clamped tooltip), live `ANIMATOR_DURATION_SCALE` observation in `FilionTheme`, Dark/OLED surface elevation progression, and `ExpressiveSwitch` unchecked contrast.

## [0.2.8] - 2026-12-06

- Overhauled 3D Viewer Studio Lighting to physically accurate Filament intensities (85k lux key light, 55k lux ambient IBL, upward opposite wrap fill light, brighter `f/8` camera exposure with brightness-scaled ISO, and live `RenderInvalidator` redraws across a 35% to 300% range) so dark and metallic PBR models render brightly and clearly.
- Fixed `FilamentAsset` GPU memory leaks on model and grid replacement, reused the Filament `SceneView` surface across Playlist Previous/Next navigation, and moved per-frame light updates into `SideEffect`.
- Fixed 3D model render thumbnails capturing blank frames by waiting for `ModelLoader` completion and rendered frames, rejecting empty captures in `ModelThumbnailCache`, compositing snapshots and thumbnails over the active backdrop, serializing cache writes/clears with a `Mutex`, and bounding disk cache size (200 files / 25 MB).
- Fixed glTF animation Pause and unnamed animation clip playback via explicit index-based `ModelNode.playAnimation` / `stopAnimation`, synced Saved Camera Bookmarks with touch orbit/zoom positions, restored prior Auto-Rotate state on Showcase exit, anchored the Ground Grid dynamically to mesh bounds, streamed GLB export directly without heap copies, and made viewer drawers and Details scrollable.
- Upgraded multi-format 3D parsers: added 3MF Production Extension (`p:path`) multi-file support, `<model unit>` millimeter scaling, and negative-determinant mirrored winding correction; fixed `NOFF` normals being misread as RGB colors; filtered `NaN`/`Infinity` vertices; applied sRGB-to-linear conversion to mesh materials and grid axes; switched Solid+Wireframe to normal-offset edges with exact bounds; added crossed dual-plane PLY point-cloud splats and UTF-8 BOM handling across parsers; and cleaned up failed gallery exports and stale share cache files in `CanvasExportHelper`.

## [0.2.7] - 2026-12-06

- Fixed Canvas New Sketch and 3D Viewer Sketch on View wiping the previously active sketch on disk and leaking its Undo stack into the new project (`CanvasState.resetForNewProject`).
- Hardened `CanvasSketchbookStore` with `Mutex`-serialized disk mutations, atomic temp-file writes, 600 ms debounced auto-save, exit flush, skip-unchanged underlay encoding, lightweight direct `240x320` preview rendering, directory-scan index recovery, and legacy `CanvasPersistence` cleanup after migration.
- Moved `CanvasProjectsSheet` thumbnail decoding off the main thread into `LazyColumn` + `produceState` IO with an `LruCache`.
- Fixed `FileUriExposedException` when sharing or opening App Storage (`file://`) models by adding `<external-files-path>` to `file_paths.xml` and converting `file://` URIs via `FileProvider`.
- Fixed `compareNaturalIgnoreCase` Comparator transitivity bug that could crash `TimSort` on libraries with 32+ similarly numbered models.
- Blocked `../../` path traversal in `.gltf` external URI and `.obj` `mtllib` sibling loading, and added header/decompression size caps in PLY, OFF, and `.filioncanvas` ZIP readers plus EOF checks in binary PLY.
- Enabled real R8 bytecode shrinking and obfuscation by removing the blanket `-keep class dev.qtremors.filion.**` rule, set strict offline backup rules (`allowBackup="false"`), switched Manifest intent filters to case-insensitive `pathAdvancedPattern` with PLY/OFF/STL MIME types and `.coff`, aligned splash/window backgrounds for Android 15+, and guarded all external `openUri` calls in About and Licenses.

## [0.2.6] - 2026-12-06

- Fixed the Home Sort button and right-edge row menus not responding at rest by updating `FilionFastScrollbar` to attach pointer handlers only while visible (with a 1.2 s post-scroll hold and narrower 28 dp edge strip).
- Replaced the Home top bar Refresh and Canvas buttons with an official Material 3 Expressive `FloatingActionButtonMenu` (`ToggleFloatingActionButton` + staggered `Open 3D Model`, `Canvas`, and `Add Folder` menu items with click-to-dismiss scrim), leaving a clean connected Search and Settings button pair on top.
- Rebuilt the Home Search bar with separate circular tonal containers for Back and Clear/Close flanking the pill search field, plus matching circular tonal navigation and header action containers across Selection Mode, Settings, About, Privacy, Licenses, and Canvas Crop & Export.
- Upgraded all filter, toolbar, and option rows across Home (Folders/Collections, Formats, Overview/View/Sort), Canvas Crop & Export (Aspect Ratio, Background, Save PNG/PDF), Canvas Tool Panels (Pen Size, Pen Style, Eraser Size, Shapes, Fonts, Background Patterns), 3D Viewer drawers (including Animation Clips), Settings, and Playlist Sheet into high-contrast Material 3 Expressive Connected Button Groups, eliminating every legacy `FilterChip`.
- Improved Canvas Sketchbook preview thumbnails to render full-scene downscaled snapshots so strokes stay visible in the gallery.
- Zoomed in the adaptive launcher icon foreground (`12dp` inset), scaled the monochrome icon to the adaptive safe zone, and added a dedicated `288dp` `ic_splash_icon` vector (`0.60` scale) so the splash screen logo floats cleanly inside Android's splash mask without clipping.

## [0.2.5] - 2026-12-06

- Added a multi-page Canvas Sketchbook Gallery (`CanvasSketchbookStore` + `CanvasProjectsSheet`) with live preview thumbnails, creating, switching, renaming, duplicating, and deleting sketches, automatic legacy snapshot migration, and automatic named sketch creation when launching from 3D Viewer `Sketch on View`.
- Added a Canvas Eyedropper tool (`Colorize`) in the floating toolbar to sample colors directly from existing strokes, underlay images, or canvas backgrounds.
- Added offline single-page PDF export (`Save PDF`) in the Canvas Crop Overlay alongside PNG gallery save and share.
- Added native `.off` / `.coff` 3D mesh loading (supporting per-vertex and per-face RGB colors and n-gon fan triangulation) and sibling `.mtl` (`mtllib` / `usemtl` diffuse `Kd`) color loading for `.obj` models.
- Made the Home Grid adaptive across screen widths (2, 3, or 4 columns) and fixed singular/plural file count labels in `LibraryOverviewSheet`.

## [0.2.4] - 2026-12-06

- Added custom user-created Model Collections with an expressive `CollectionsSheet` for creating, renaming, deleting, and assigning single or multiple models, plus collection filter chips on Home.
- Added auto-appearing Format Filter chips (`GLB`, `STL`, `OBJ`, `PLY`, `3MF`, `GLTF`) on Home whenever a library contains multiple 3D formats, plus format-aware search matching.
- Added long-press Multi-Select Batch Mode on Home list rows and Grid cards with a contextual top bar for Select All, batch Favorite/Unfavorite, batch Add to Collection, and multi-file Share (`ACTION_SEND_MULTIPLE`).
- Added an interactive `LibraryOverviewSheet` on Home displaying model counts, total storage, Favorites/Collections summary cards, Material 3 Expressive `LinearWavyProgressIndicator` format breakdown bars (tap to filter), and quick-open Largest Models.

## [0.2.3] - 2026-12-06

- Modernized Material components across the app onto Material 3 Expressive APIs: `PullToRefreshDefaults.LoadingIndicator` on Home, `SmallExtendedFloatingActionButton` and `animateFloatingActionButton` motion, expressive `28.dp` icon `AlertDialog`s, connected morphing `ToggleButton` controls in the 3D Viewer toolbar, `IconToggleButton` in the Canvas floating toolbar, non-deprecated `SliderState`-backed `FilionSlider`, non-deprecated static `ListItem` rows, spring-morphed theme mode cards, and removed unused legacy menu helpers.
- Added Solid, Wireframe, and Solid+Wireframe (`glTF LINES`) shading modes for parsed mesh formats plus a toggleable 3D Ground Grid with X/Z reference axes in the 3D Viewer.
- Added real-world bounding-box dimensions (`W × H × D mm`), surface area, signed mesh volume (`cm³`), and estimated PLA filament weight in `ModelDetailsSheet` and a toggleable Dimensions HUD overlay inside the 3D Viewer.
- Upgraded the 3D Viewer Brightness drawer into Studio Lighting with an interactive Light Angle azimuth slider (`0°..360°`) and connected lighting presets (`Neutral`, `Warm`, `Cool`, `Rim`).
- Added persistent per-model Saved Camera Bookmarks (restoring zoom, rotation, lighting, background, and finish) and a full-screen Showcase Mode with tap-to-reveal exit pill.
- Added offline `Export as GLB` in the 3D Viewer overflow menu to convert any loaded `.stl`, `.obj`, `.ply`, or `.3mf` mesh directly into a portable binary glTF 2.0 file.

## [0.2.2] - 2026-12-06

- Added native offline 3D support for Wavefront `.obj`, ASCII and binary `.ply` (with per-vertex RGB colors and point-cloud rendering), `.3mf` archives (with base materials, color groups, and build transforms), and self-contained `.gltf` files across folder scanning, file picker, and system intents.
- Upgraded dense binary `.stl` loading with two-pass 3D vertex-grid clustering so multi-million-triangle meshes render as smooth, solid surfaces within mobile memory limits.
- Added connected Camera Angle presets (`Front`, `Side`, `Top`, `Iso`) and live Mesh Finish material swatches (`Slate`, `Clay`, `Bronze`, `Mint`, `Chalk`) in the 3D Viewer, plus haptic feedback on double-tap reset and a Favorite toggle in `ModelDetailsSheet`.
- Added format pills for non-GLB models on Home cards and rows, confirmation dialogs before clearing Recently Opened or removing a Scan Folder, and a Thumbnail Cache size and clear control in Settings.
- Removed dead click ripples on static informational rows in Details, Settings, Privacy, and Licenses, and refined Home empty-state action icons and thumbnail borders.
- Fixed the Canvas Options switch double-toggle and Crop Overlay pixel-to-dp preview alignment, added live crop resolution readout and a Reset Crop button, and unified Canvas floating panels onto hairline-bordered cards with pill chips.

## [0.2.1] - 2026-12-06

- Unified top app bar colors (`surfaceContainer` at rest, `surfaceContainerHigh` on scroll), primary-tinted section headers, expressive typography scale, circular icon badges, and `20.dp` card/group corner radii across every screen.
- Kept checked toggle rows in Settings on calm uniform `surfaceBright` containers and eliminated the cold-launch Home folder scroll shift.
- Re-skinned 3D Viewer chrome, control drawers, status cards, and error cards onto Material 3 theme tokens and switched to fixed home camera framing (`z = 2.5`) so models sit cleanly between top and bottom chrome.
- Replaced the bulky Home `Open 3D Model` banner card with a shrinking `ExtendedFloatingActionButton` and wired Filion's `ThemeMode` (Light, Dark, pure-black OLED) and global `Haptics` preference into Canvas.
- Added cached real 3D model render thumbnails across Home list rows, 2-column Grid cards, Recently Opened, `ModelPlaylistSheet`, and `ModelDetailsSheet`.
- Added 3D Render Snapshot (`Save Render` to `Pictures/Filion`) and `Sketch on View` to send the current 3D angle directly into Canvas as a reference underlay.
- Added Filament geometry, material, and animation stats in `ModelDetailsSheet`, an in-viewer Animation Clip picker for animated GLB models, and native binary/ASCII `.stl` scanning and 3D rendering.

## [0.2.0] - 2026-12-05

- Added persistent Favorites pinning with a Favorites filter chip and star indicators across Home list rows, grid cards, and Recently Opened cards.
- Added a persistent 2-column Grid / List view toggle on Home that preserves scroll position and fast scrollbar label mapping.
- Added expressive item action menus on Home models and Recently Opened cards for pinning, viewing `ModelDetailsSheet` directly, opening externally, sharing, and removing individual recents.
- Added an in-viewer Favorite toggle, a searchable `ModelPlaylistSheet` switcher when tapping the 3D Viewer header, and connected Zoom and Brightness preset groups.
- Upgraded Canvas with a tabbed palette + custom HSL color builder, a live zoom percentage pill, an Eraser Size panel synced to zoom-scaled hit detection, an Underlay Image opacity slider, and an expressive destructive Clear Canvas confirmation dialog.
- Resolved all 17 Compose `LocalResources` lint errors and removed obsolete pre-Android 11 MediaStore checks.

## [0.1.9] - 2026-12-05

- Refined Material 3 Expressive surface depth across Light, Dark, and pure-black OLED themes with deterministic pastel `IconBadge` circles on Home, Settings, About, Privacy, and Licenses.
- Improved 3D Viewer initial framing (`scaleToUnits = 1.25f`), added a Model Animation playback toggle, persisted the Default Viewer Background setting, and replaced the info dialog with an expressive `ModelDetailsSheet`.
- Formatted scan folder URIs into human-readable storage paths and added a global Haptics toggle in Settings.
- Upgraded About with a branded hero header and copyable device info, added an in-app Privacy Policy screen, and reflowed Open Source Licenses text with one-line library roles.

## [0.1.8] - 2026-12-05

- Preserved Home scroll position, top bar collapse state, active folder filter, search query, and last-viewed model highlight across navigation.
- Added natural numeric sorting and a persistent Sort menu (Name A to Z, Name Z to A, Largest First, Smallest First) with sort-aware fast scrollbar tooltips and exact header index mapping.
- Fixed nested subfolder filtering so adding a parent folder includes and counts models in child directories.
- Added Previous and Next model navigation with position counter inside the 3D Viewer, synced with Home's list position.
- Added a Scroll to Top action for long model lists, 2-line filenames so similar names stay legible, an initial scan loading state, and a clear `.glb`-only file message.
- Fixed a Canvas crash caused by nesting `horizontalScroll` inside `HorizontalFloatingToolbar`.

## [0.1.7] - 2026-12-05

- Upgraded the app theme to `MaterialExpressiveTheme` with `MotionScheme.expressive()` (falling back to standard under Reduce Motion), cached dynamic color schemes, and refined OLED surface contrast.
- Added shared press and spatial spring tokens, directional screen transitions, and API 34+ light-touch haptics across buttons, switches, chips, and the fast scrollbar.
- Upgraded Home, Settings, About, and Licenses to `LargeFlexibleTopAppBar`, pill search and folder chips, morphing buttons, and `MaterialShapes.Cookie9Sided` empty states.
- Improved Home, Licenses, and list performance with `@Immutable` models, precomputed folder counts, real pull-to-refresh progress, async license loading, and fewer row measure passes.
- Improved 3D Viewer efficiency and controls with direct `ByteBuffer` GLB streaming, lifecycle-paused turntable rotation, `LoadingIndicator` status cards, expressive `DropdownMenuPopup` menus, connected toggle groups, and a Canvas shortcut.
- Accelerated Canvas rendering with cached stroke paths, adaptive background pattern level-of-detail, and batched dot drawing.

## [0.1.6] - 2026-12-05

- Added hardware stylus support in Canvas with pressure-sensitive stroke width, tilt opacity, hover cursor preview, eraser tip detection, and stylus button eraser toggling.
- Added centroid-anchored pinch-to-zoom and single-undo text dragging in Canvas.
- Added Android 13+ AGSL progressive edge blur behind floating Canvas toolbars, pausing automatically in Power Save mode.
- Upgraded Canvas floating controls to Material 3 Expressive `HorizontalFloatingToolbar`, morphing icon buttons, rounded text inputs, and `LoadingIndicator`.
- Added Canvas preferences in Settings and the Canvas menu for haptics intensity, top bar pinning, edge blur, and stylus-only drawing.
- Updated Gradle to 9.8.2, AGP to 9.5.3, Kotlin to 2.4.21, Material 3 to 1.5.0, Filament to 1.77.1, SceneView to 4.52.0, Lifecycle to 2.11.1, Core KTX to 1.19.1, and Robolectric to 4.18.1.

## [0.1.5] - 2026-12-03

- Moved the website onto the shared project site kit: pure black surfaces, stats, download links and footer.
- Listed APKs with 64-bit ARM first as Recommended, then Universal.
- Added a Content Security Policy to the website.
- Replaced the website icons with Lucide and the developer photo with an illustration.

## [0.1.4] - 2026-12-03

- Rebuilt the website in the app's colors on pure black, with expressive shapes and spring motion.
- Added per-CPU APK download links with file sizes from the latest release.
- Added Canvas, privacy, developer, and credits sections to the website.
- Self-hosted the website font and icons; only GitHub's API is contacted.
- Corrected the documented minimum Android version to Android 11.

## [0.1.3] - 2026-09-20

- Replaced default purple accents with neutral slate tokens and direct dynamic wallpaper theming.
- Added canvas background pattern and color preset controls for both drawing and image export.
- Fixed single-character vertical text wrapping and added typography styles with live font size preview.
- Added textured pen styles (Smooth and Rough pencil), filled arrowheads, and reference photo underlays.
- Added native `.filioncanvas` project file export/import and automatic session persistence.
- Enhanced drawing navigation with continuous pinch-to-zoom/pan, speed-responsive micro-haptics, and soft edge depth scrims.
- Improved 3D Model Viewer navigation and SAF file permission handling across sessions.

## [0.1.2] - 2026-09-20

- Upgraded Canvas to an edge-to-edge drawing canvas with a floating top overlay toolbar.
- Added animated, dynamically expanding and shrinking undo and redo controls in the floating top pill.
- Added a collapsible floating bottom toolbar with smooth spring animations to maximize drawing space.
- Added geometric triangle shape support with both outline and filled rendering modes.
- Enhanced stroke eraser precision with continuous line-segment projection distance hit testing.
- Added a 3-tier expanded color palette with vibrant, pastel, and deep tones.
- Added tactile haptic feedback during stroke drawing, erasing, and toolbar interactions.

## [0.1.1] - 2026-09-20

- Added a native Canvas workspace accessible directly from the Home Screen and the 3D Model Viewer.
- Implemented vector drawing tools including freehand pen with smooth quadratic curve rendering, translucent highlighter, stroke eraser, directional arrow tool, and geometric shapes (line, rectangle, circle with outline/fill modes).
- Added interactive text annotations with custom positioning, font sizing, and inline editing controls.
- Integrated customizable brush widths with real-time size preview and preset chips.
- Added a dual-tier color palette featuring curated vibrant, pastel, and monochrome swatches.
- Implemented multi-level undo and redo history tracking with full state recovery.
- Added background pattern options supporting Plain, Dots grid, Line grid, and Transparent modes synchronized with viewport navigation.
- Added multi-touch zoom and pan navigation with a one-tap zoom reset action.
- Added an interactive Crop and Export workflow with aspect ratio presets (Free, 1:1, 4:3, 16:9, 9:16) and direct saving to Pictures/Filion or sharing via system share sheet.
- Added dedicated Canvas entry points in the Home Screen top app bar and the 3D Model Viewer overflow menu.

## [0.1.0] - 2026-08-30

- Added a horizontal scrolling folder list with interactive filter chips displaying per-folder model counts and quick folder creation.
- Added one-tap folder filtering to focus on models in a selected directory, with dedicated empty states and a quick reset action.
- Added a "Recently Opened" horizontal shelf beneath folders for immediate access to recently inspected 3D models.
- Fixed the Home Screen empty state by suppressing the "Models Discovered" header when no models are scanned.
- Persisted recently opened GLB files across sessions with automatic deduplication and recency ordering.

## [0.0.9] - 2026-08-30

- Added asynchronous model and folder preloading during the splash screen, populating models on startup without empty state flickering.
- Added smooth, responsive cross-screen animations and retained list scroll position when entering and exiting the 3D model viewer.
- Integrated `FilionFastScrollbar` with spring drag physics, tactile stretch, and dynamic letter/index tooltip for scrubbing large model collections.
- Refactored model lists to individual lazy-recycled items with containing folder badges and formatted metadata.
- Added smart folder hierarchy management, automatically pruning redundant subfolders when parent folders are added and preventing duplicate scans.
- Added canonical document and file path deduplication across storage roots so models never duplicate.
- Added automatic screen wake lock in the 3D viewer, preventing display timeout during model inspection and screensaver auto-rotation.

## [0.0.8] - 2026-08-30

- Added smooth screensaver auto-rotation turntable mode with custom speed presets (Slow, Smooth, Fast), immersive fullscreen hiding of system bars, and active toolbar indicators.
- Added full multi-touch 360-degree free viewer controls with 1-finger unconstrained pitch/yaw orbit, 2-finger pan translation, 2-finger pinch zoom, 2-finger roll rotation, and double-tap orientation reset.
- Redesigned Home Screen with collapsible `LargeTopAppBar`, eliminating static header clipping and providing smooth edge-to-edge list scrolling.
- Added swipe-to-refresh (`PullToRefreshBox`) to instantly rescan configured directories for newly added GLB models.
- Upgraded discovered model cards to Material 3 Expressive `SegmentedListItem` groups with tonal 3D icon badges, formatted file sizes, and touch feedback.
- Integrated live model search filtering with instant query matching, clear action, and clean search results empty states.
- Created reusable layered `EmptyState` component with responsive action buttons for opening models and configuring scan folders.

## [0.0.7] - 2026-08-30

- Added AndroidX splash screen with smooth startup preload and edge-to-edge system bar integration.
- Upgraded Settings with Material 3 Expressive layout, interactive 4-mode theme selector (System, Light, Dark, OLED Pure Black), dynamic color toggle, and segmented scan folder cards.
- Redesigned About page with collapsible top bar, tap-to-copy version and device specifications, and external project links.
- Updated Open Source Licenses screen with complete runtime library notices and expandable Apache License 2.0 viewer.
- Added spring motion curves, bounce click interactions, and system reduced-motion support across in-app screens.

## [0.0.6] - 2026-08-30

- Added CPU architecture APK splits, reducing ARM64 download and install size by 60% down to ~12.6 MB alongside a universal fallback build.
- Enabled release R8 minification and resource shrinking with dedicated ProGuard rules for Filament native C++ bindings and SceneView.
- Upgraded Android build toolchain to AGP 9.3.1, Kotlin 2.4.10, and Jetpack Compose BOM 2026.08.00.
- Added composite build convention verification for production UI string localization, version catalog integrity, and release metadata.
- Redesigned documentation website with bespoke 3D spatial styling, live GitHub repository and download statistics, fullscreen mobile navigation, and open-source acknowledgements.
- Aligned project documentation across README, architecture guides, privacy policy, and third-party notices.

## [0.0.5] - 2026-08-01

- Linked the README title to the website and made APK downloads clear with consistent wording, icons, and direct release links.
- Named debug and release APKs with the Filion name and their version.
- Refocused the website and documentation on opening, organizing, and inspecting GLB models.
- Separated debug and release installs with distinct package names and app labels.
- Recreated the Filion SVG as a smooth layered vector that preserves the PNG's shape, depth, gradients, and highlights.
- Updated the full-color and themed Android icons to match the refined Filion mark.
- Prepared signed release builds, removed obsolete storage access, and blocked inherited network access.

## [0.0.4] - 2026-08-01

- Simplified the documentation and website so the main features, setup, and privacy details are easier to find.

## [0.0.3] - 2026-08-01

- **Documentation Website**: Added a responsive GitHub Pages guide covering setup, controls, folder scanning, privacy, technology, downloads, and FAQs.
- **Accessible Navigation**: Added keyboard-friendly mobile navigation and FAQ controls, reduced-motion support, and graceful GitHub API fallbacks.

## [0.0.2] - 2026-08-01

- **Settings & About**: Added persistent theme controls, scan-folder management, app information, privacy, support, and offline open-source license details.
- **Vector Branding**: Rebuilt the Filion mark as an editable SVG with full-color and dedicated monochrome Android launcher vectors.
- **System Typography**: Removed the bundled font and switched the app to Android system typography.
- **Project Policies**: Added the MIT license, privacy policy, and third-party notices.

## [0.0.1] - 2026-07-12

- **Initial Release**: Initial release of Filion as a standalone 3D model viewer application.
- **Material 3 Expressive**: Integrated dynamic variable typography using the Google Sans Flex font, supporting custom display presets and premium UI colors.
- **Robust Model Loading**: Reconfigured the Sceneview loader to parse content URI stream bytes directly into a `ByteBuffer` to avoid URI-resolution errors.
- **Custom Scanner Folders**: Added the ability to choose custom directories on storage, persist read permissions, and automatically discover GLB model files recursively.
- **Intent Association**: Configured intent filters inside the manifest to let Filion launch directly when viewing `.glb` files from other file managers and browsers.
