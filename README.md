<p align="center"><img src="icon.png" width="120" alt="Veyraq logo"/></p>
<h1 align="center">Veyraq</h1>
<p align="center"><b>An expressive, zero-interrupt music and video player for Android, powered by YouTube Music.</b></p>
<p align="center">
  <a href="https://abdultafeem.github.io/Veyraq-Releases/"><img src="https://img.shields.io/badge/Website-Veyraq%20Releases-FF6A3D?style=for-the-badge" alt="Website"/></a>
  <a href="https://github.com/AbdulTafeem/Veyraq-Releases/releases/latest"><img src="https://img.shields.io/github/v/release/AbdulTafeem/Veyraq-Releases?style=for-the-badge&label=Latest&color=6750A4" alt="Latest release"/></a>
  <a href="https://github.com/AbdulTafeem/Veyraq-Releases/releases"><img src="https://img.shields.io/github/downloads/AbdulTafeem/Veyraq-Releases/total?style=for-the-badge&color=1B6C3A" alt="Downloads"/></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/AbdulTafeem/Veyraq-Music?style=for-the-badge&color=8B4513" alt="GPL-3.0"/></a>
</p>
<p align="center">
  <img src="https://img.shields.io/badge/Android-11%2B%20(API%2030%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 11+"/>
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Windows-Public%20Beta-0078D4?style=for-the-badge&logo=windows&logoColor=white" alt="Windows Beta"/>
</p>

Veyraq brings a full-featured music player and a complete video player together in one fluid 120Hz Android app. Switch between **Music** and **Video** modes directly from Home without losing your queue.

No official YouTube API key is required, and signing in is completely optional. Search, background playback, offline downloads, local playlists, likes, subscriptions, and recommendations work right out of the box.

<p align="center">
  <img src="https://raw.githubusercontent.com/AbdulTafeem/Veyraq-Music/main/Screenshots/veyraq-music-home.jpg" width="24%" alt="Music home"/>
  <img src="https://raw.githubusercontent.com/AbdulTafeem/Veyraq-Music/main/Screenshots/veyraq-music-player.jpg" width="24%" alt="Music player"/>
  <img src="https://raw.githubusercontent.com/AbdulTafeem/Veyraq-Music/main/Screenshots/veyraq-video-home.jpg" width="24%" alt="Video home"/>
  <img src="https://raw.githubusercontent.com/AbdulTafeem/Veyraq-Music/main/Screenshots/veyraq-watch-page.jpg" width="24%" alt="Watch page"/>
</p>

## What's New in v5.9.2 (Build 47)

- **Zero-Interrupt Background Playback:** Added `WAKE_MODE_NETWORK` alongside a 5-minute continuous chunked read-ahead buffer (`ChunkedStreamDataSource`) so audio streams never stall mid-song.
- **120Hz ColorOS 17 UI Polish:** Unified top-right header capsule (`Downloads | Profile`), high-contrast frosted floating navigation bar, and specular hairline card rims.
- **Predictive Back & Settings Navigation:** Fixed parent back-stack routing across Customization sub-pages, eliminated transition ghosting, and refined predictive-back peel handoffs.
- **R8 Full Mode & Startup Hardening:** Enabled R8 full tree-shaking for faster cold starts, smaller APK size, and hardened service lifecycle initialization.

## Core Features

- **Music & Video in One App:** Switch between dedicated Music and Video modes while keeping your active queue intact.
- **8 Expressive Player Styles:** Choose from **Classic**, **Gesture**, **Editorial**, **Poster**, **Bento**, **Sticker**, **Morph**, and **Dial** player layouts.
- **Live Word-by-Word Synced Lyrics:** Real-time syllable and line-synced lyrics with customizable fonts, spacing, motion, Romanized text, and shareable lyric cards.
- **Offline Downloads & Smart Caching:** Save tracks, albums, and playlists for offline listening with smart cache controls and local library support.
- **Listening Recap & Stats:** Explore listening habits by week, month, year, or all time, and share visual recap cards.
- **Themes, AMOLED & Launcher Icons:** Material You dynamic colors, pure AMOLED black, Liquid Glass surfaces, Ribbon Cat Mode, and 9 themed launcher icons.
- **Background, Auto & PiP Playback:** Continuous background audio, Android Auto support, sleep timer, SponsorBlock integration, Cast controls, and Picture-in-Picture video playback.
- **Multi-Language Parity:** Full localization across English, Hindi, Telugu, Tamil, and Arabic with complete RTL layout support.

## Download

Visit the **[Veyraq Releases Website](https://abdultafeem.github.io/Veyraq-Releases/)** or download signed APKs from **[GitHub Releases](https://github.com/AbdulTafeem/Veyraq-Releases/releases/tag/v5.9.2)** (Android 11+ required):

- **ARM64 APK (Recommended):** [app-arm64-v8a-release.apk](https://github.com/AbdulTafeem/Veyraq-Releases/releases/download/v5.9.2/app-arm64-v8a-release.apk)
- **Universal APK:** [app-universal-release.apk](https://github.com/AbdulTafeem/Veyraq-Releases/releases/download/v5.9.2/app-universal-release.apk)
- **ARMv7 32-bit APK:** [app-armeabi-v7a-release.apk](https://github.com/AbdulTafeem/Veyraq-Releases/releases/download/v5.9.2/app-armeabi-v7a-release.apk)
- **ARM64 SHA-256:** `90de7bba383d64c906e027c8fbe18e243d16a612054e9cd562541af9a5992a1b`
- **Windows Public Beta:** [Veyraq for Windows](https://github.com/AbdulTafeem/Veyraq-Windows/releases/latest)

## Credits & License

Veyraq is based on [Koda](https://github.com/ivorisnoob/Koda) by ivorisnoob (GPL-3.0).

- **Liquid Glass Optics:** Ported from [samasante/liquid-glass](https://github.com/samasante/liquid-glass) (MIT License, Copyright (c) 2026 Sam Asante), crediting Aave's *"Building glass for the web"* (<https://aave.com/blog/building-glass-for-the-web>).
- **License:** Free and open-source software licensed under **GNU GPL-3.0**. See [LICENSE](LICENSE), [NOTICE.md](NOTICE.md), and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
