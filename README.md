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

## Current status

Version 0.1.0 is the first UI foundation:
- Electron desktop shell with context isolation, sandboxing, and Node integration disabled in the renderer.
- Russian dark-themed dashboard.
- Basic profile/version selection saved locally.
- Navigation for Home, Instances, and Settings.

Not implemented yet:
- Microsoft account sign-in / Xbox and Minecraft entitlement checks.
- Downloading or installing Minecraft and Fabric.
- Java runtime detection and management.
- Launching the game and managing instances.

The launcher does not bundle Minecraft game files. Future game installation and launch support must use legitimate game ownership and supported distribution/authentication flows. Do not put client secrets or access tokens in renderer code or commit them to this repository.

## Project structure

- `src/main.js` — Electron main process
- `src/preload.js` — minimal isolated bridge
- `src/index.html` — application UI
- `src/styles.css` — visual styling
- `src/renderer.js` — UI interactions
