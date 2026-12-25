# ORCHESTRA

ORCHESTRA is an early-stage desktop launcher interface for organizing Minecraft profiles.

## Requirements

- Node.js (LTS recommended)
- npm
- Windows, macOS, or Linux for development; the current packaging target is Windows NSIS.

## Run locally

```bash
npm install
npm start
```

## Build a Windows installer

```bash
npm run dist
```

The installer output is created in the `dist` directory.

## Publish an update

Create and push a version tag such as `v0.1.1`. The GitHub Actions workflow builds the Windows installer and publishes a GitHub Release. Installed builds can then check for updates and download published releases automatically. Update checks are disabled in development mode.

## Current status

Version 0.1.0 is an early development build:
- Electron desktop shell with context isolation, sandboxing, and Node integration disabled in the renderer.
- Russian dark-themed dashboard with motion and reduced-motion support.
- Live Minecraft release/snapshot catalog loaded from Mojang's official version manifest.
- Search and filtering for versions; selected version is saved locally.

Not implemented yet:
- Downloading and verifying Minecraft libraries, assets, and client files.
- Microsoft/Xbox sign-in and Minecraft ownership checks.
- Java runtime detection and management.
- Launching vanilla Minecraft and managing independent instances.
- Fabric, Forge, and NeoForge installers.

The GitHub Releases auto-updater is wired into packaged builds, but it is not verified until the first tagged release is built and tested. No release has been published by this change.

The version catalog is a read-only first milestone; selecting a version does not download or launch the game yet.

The launcher does not bundle Minecraft game files. Future game installation and launch support must use legitimate game ownership and supported distribution/authentication flows. Do not put client secrets or access tokens in renderer code or commit them to this repository.

## Project structure

- `src/main.js` — Electron main process
- `src/preload.js` — minimal isolated bridge
- `src/index.html` — application UI
- `src/styles.css` and `src/catalog.css` — visual styling
- `src/renderer.js` — UI interactions
