# Nuvio Clone (Android • Kotlin + Jetpack Compose)

A Nuvio-inspired open-source media center and content aggregator built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **AndroidX Media3 (ExoPlayer)**.

> **Disclaimer:** This app does not host, store, or bundle any copyrighted media content. Out of the box, it connects to metadata catalogs (TMDB / Cinemeta) and lets users bring their own Stremio-compatible HTTP addons or direct media URLs.

## Features Implemented

- **Cinematic Dark UI:** Hero spotlight banner, horizontal poster carousels, Continue Watching row, cast cards, and season/episode browser.
- **Stremio Addon Protocol (`StremioAddonClient`):** Install any Stremio HTTP `manifest.json` addon to fetch catalogs, metadata, streams, and external subtitles.
- **TMDB Integration (`TmdbClient`):** Configure your TMDB v3 API key in **Settings** for Trending, Popular, Multi-Search, Cast, Trailers, and Episode metadata.
- **Multi-Profile Household Support:** Create and switch profiles (including Kids profiles) with isolated Watchlists and Continue Watching history stored in DataStore.
- **Built-in Media3 ExoPlayer (`PlayerScreen`):** MP4 & HLS (`.m3u8`) playback, custom proxy headers, SRT/VTT subtitle loading, playback speed (`0.75x–2.0x`), seek `+/-10s`, Skip Intro button, and auto-saved watch progress.
- **Direct URL & Demo Showcase:** Built-in Blender Foundation Creative Commons showcase + "Direct URL" option in the stream picker to test any MP4/HLS/LAN server stream immediately.

## How to Build APK

### Option 1: Android Studio
1. Open the `NuvioCloneAndroid` folder in **Android Studio (Ladybug or newer)**.
2. Wait for Gradle Sync to finish (JDK 17, Android SDK 35).
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)** or run directly on a connected Android device/emulator.

### Option 2: GitHub Actions (No local Android Studio needed)
1. Push this folder to a GitHub repository.
2. Open the **Actions** tab and run **Build Android Debug APK** (or push to `main`).
3. Download the generated `nuvio-clone-debug-apk` artifact and install the `.apk` on your Android phone.
