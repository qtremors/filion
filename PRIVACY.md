# Privacy Policy for Filion

**Last Updated:** December 6, 2026

Filion is a personal project built with a privacy-first mindset. This policy explains how the application handles your information.

## 1. No Data Collection

Filion **does not collect, store, or transmit** any personal data, usage statistics, or telemetry from your device.

## 2. Offline by Design

Filion is designed to operate entirely offline. The application does not declare the `android.permission.INTERNET` permission, so Filion cannot upload 3D models, sketches, telemetry, or activity data over the network.

## 3. No Advertisements or Trackers

The application contains **zero advertisements** and **zero third-party tracking SDKs**.

## 4. Local File and Folder Access

Filion reads only the 3D models (`.glb`, `.gltf`, `.stl`, `.obj`, `.ply`, `.3mf`, and `.off`/`.coff`), canvas projects (`.filioncanvas`), reference images, and folders you explicitly open or choose through Android's system pickers, plus files opened from another app. Model bytes are processed locally on your device to render 3D scenes in Filament/SceneView and read basic metadata such as file name, byte size, mesh statistics, and document reference.

When you add a scan folder, Android grants Filion persistable read access to that folder. Filion stores the folder URI reference in its private preferences to discover supported 3D models locally. Removing a folder in Settings removes the reference and asks Android to release the permission grant.

Files leave Filion only through an action you explicitly initiate, such as Share, Open With, saving a PNG render or canvas image to `Pictures/Filion`, exporting a PDF, exporting a `.glb` model, or exporting a `.filioncanvas` project.

## 5. Local Storage and Android Backup

Filion stores your preferences (theme mode, dynamic color, viewer defaults, scan folder references, favorites, collections, saved camera views, and recent model history) and Canvas sketchbook pages in private app storage, alongside an on-device thumbnail cache you can clear from Settings.

Cloud backup and device-to-device backup transfer are disabled (`android:allowBackup="false"` with explicit backup exclusion rules), so your preferences, folder grants, and sketches stay strictly on this device. 3D model files are never copied into app settings.

You can remove all local preferences, cached thumbnails, and sketchbooks by clearing app data or uninstalling Filion.

## 6. Source Availability

Filion's source code is publicly available for inspection and audit on [GitHub](https://github.com/qtremors/filion).

## 7. Changes to This Policy

This policy may be updated as new features are introduced. However, the core principles (privacy, offline-only operations, and zero data collection) will remain unchanged.

---
[Back to Home](https://qtremors.github.io/filion/)
