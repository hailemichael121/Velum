# Velum

Velum is a calm daily todo app for tasks, checklists, notes, search, calendar planning and an optional assistant.

## Try it on the web

The minimal animated portfolio includes a browser todo demo that stores tasks locally and can be installed as a PWA. Share tasks and routines with the share sheet, a `.velum` file, or a portable share code:

**[velum-today.netlify.app](https://velum-today.netlify.app)**

## Build and release

```sh
pnpm install
pnpm run build
pnpm run release:prepare
```

`release:prepare` builds and syncs the Capacitor web bundle, assembles the Android release APK, and writes the APK, SHA-256 checksum and release metadata into `release/`.

## Portfolio locally

```sh
npx serve portfolio
```

The portfolio todo demo uses temporary browser storage only. It does not require an account or backend.
