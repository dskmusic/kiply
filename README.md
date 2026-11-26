<div align="center">

# 🐱 Kiply by DSK

**A powerful yet very easy video editor for Android. With stickers, animated text and a little cat called Kip.**

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-1.11-FF6F00?style=for-the-badge)
![OpenGL ES](https://img.shields.io/badge/OpenGL%20ES-5586A4?style=for-the-badge&logo=opengl&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.1-02303A?style=for-the-badge&logo=gradle&logoColor=white)
[![License](https://img.shields.io/badge/License-Apache%202.0-D22128?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

[![Release](https://img.shields.io/github/v/release/dskmusic/kiply?style=flat-square)](https://github.com/dskmusic/kiply/releases/latest)
[![Stars](https://img.shields.io/github/stars/dskmusic/kiply?style=flat-square)](https://github.com/dskmusic/kiply/stargazers)
[![Last commit](https://img.shields.io/github/last-commit/dskmusic/kiply?style=flat-square)](https://github.com/dskmusic/kiply/commits)

[Español](README.es.md) · [⬇️ Download](https://github.com/dskmusic/kiply/releases/latest/download/Kiply.apk)

</div>

<p align="center">
<img src="docs/screenshots/kiply01.jpg" width="23%" alt="Welcome tutorial with Kip"> <img src="docs/screenshots/kiply02.jpg" width="23%" alt="Home screen"> <img src="docs/screenshots/kiply03.jpg" width="23%" alt="Project editor"> <img src="docs/screenshots/kiply04.jpg" width="23%" alt="Magic video">
<br><sub>Welcome tutorial · Home screen · Project editor · Magic video</sub>
</p>

## What is Kiply?

A **native** Android video editor made for 10–14 year olds (and anyone who wants to make videos without fuss). No accounts, no ads, no analytics: everything happens on your phone.

- 🙌 **Easy mode by default**: big buttons, few options, everything in 2–3 taps.
- 🛠️ **Pro mode** (Settings): keyframes with easing curves, multiple layers, full color, speed ramps, masks and detailed audio.
- 🎀 **Stickers first**: emojis, Kiply's own pack (faces, hearts, animals…), online GIFs and your images; drag, rotate, animate and follow **a path drawn with your finger**.
- ✨ **Animated text templates** (neon, comic, meme, gaming…) with free fonts.
- 🪄 **Magic video**: pick photos, a style (Kawaii, Meme, Dance, Vlog, Pets, Friends, Before & after, DIY…) and music; Kiply cuts the video to the beat.
- 🎬 **Ideas**: 25 ready-made video templates (birthday, Christmas, Halloween, best friends, pet, dance, kawaii, meme, trip…) with transitions, text, stickers and music. Swap in your own photos with **Replace**.
- 🧬 **Morph**: pick 2 or more photos and they turn into each other for real (eyes, nose and mouth move to match, not a simple fade). Faces are found automatically on your phone, or you place the points yourself. Optional slow zoom and back-and-forth.
- 📖 **Built-in guide** with search and index (the **?** button), written for beginners.
- 🎞️ Multitrack timeline, transitions, filters, effects, music, voice-over and background export (MP4 and GIF).
- 🔎 **Online import** with an **always-on safe filter**: Pexels, Pixabay, Unsplash, Coverr, GIPHY, KLIPY, Jamendo, Freesound, Openverse and NASA.
- 🐱 **Kip**, the cat mascot, drawn in code (she reacts when you tap her!).

## API keys (online resources)

The GitHub release **ships without keys**: add yours in **Settings → API keys** (all free and optional). Openverse and NASA work without a key.

| Service | Provides | Get a key |
|---|---|---|
| Pixabay | Photos, illustrations, video | https://pixabay.com/api/docs/ |
| Pexels | Photos and video | https://www.pexels.com/api/ |
| Unsplash | Photos | https://unsplash.com/developers |
| Coverr | Videos | https://api.coverr.co/docs/ |
| Wallhaven | Wallpapers | https://wallhaven.cc/settings/account |
| GIPHY | GIFs and stickers | https://developers.giphy.com/ |
| KLIPY | GIFs and stickers | https://klipy.com/developers |
| Jamendo | Music | https://developer.jamendo.com/v3.0 |
| Freesound | Sound effects | https://freesound.org/apiv2/apply/ |

If you build it yourself, copy `local.properties.example` to `local.properties` and fill the `api.*` lines: they get built **into your APK** (don't share it).

## Build

**Android Studio**: open the folder, *Sync*, ▶. **Console**: `gradlew assembleDebug` (or `compilar.bat`). Needs JDK 17+.

**Cut a release**: bump `version.properties`, push, then run *Actions → Build release APK → Run workflow*. It publishes `Kiply.apk` in Releases.

## Layout

Single `app` module, no Hilt/Room: `model/`, `engine/`, `media/`, `data/` (`.kiply` projects, settings, online), `mascot/`, `ui/`.
## License and credits

[Apache 2.0](LICENSE). Keep the [NOTICE](NOTICE) and credit **Kiply by DSK**. Fonts are OFL/Apache licensed (see `app/src/main/assets/fonts/licenses`). Online resources have their own licenses: check them before publishing a video.
