<div align="center">

**English** · [简体中文](README.zh-CN.md) · [日本語](README.ja-JP.md) · [한국어](README.ko-KR.md)

<br/>

# BTelly · B视机

### Next-Generation Cinema-Grade Third-Party Bilibili Client for Android TV & Car Headunits

*Apple TV Obsidian Aesthetic · Floating Glass Top Navigation · Dual Media3 & IjkPlayer Engines · OpenGL ES 2.0 Atlas Danmaku · Ad-Free*

<br/>

[![Latest Release](https://img.shields.io/github/v/release/qaqmin/btelly?style=for-the-badge&logo=github&color=00C2A8&label=Release)](https://github.com/qaqmin/btelly/releases/latest)
[![Codeberg Mirror](https://img.shields.io/badge/Codeberg-Mirror-2185D0?style=for-the-badge&logo=codeberg)](https://codeberg.org/min09577/btelly/releases)
[![Android API](https://img.shields.io/badge/Android-6.0%20~%2015%20(API%2023--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/qaqmin/btelly/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Issues](https://img.shields.io/github/issues/qaqmin/btelly?style=for-the-badge&color=F2555A&label=Issues)](https://github.com/qaqmin/btelly/issues)

<br/>

[**⬇️ Download Latest (GitHub)**](https://github.com/qaqmin/btelly/releases/latest) &nbsp;·&nbsp;
[**🪞 Mirror (Codeberg)**](https://codeberg.org/min09577/btelly/releases) &nbsp;·&nbsp;
[**📜 Changelog**](CHANGELOG.md) &nbsp;·&nbsp;
[**🐛 Issues & Feedback**](https://github.com/qaqmin/btelly/issues)

</div>

---

## 🎬 v4.0 Cinema Edition Highlights

`v4.0` marks the largest visual and architectural leap in BTelly's history—rebuilt end-to-end with an **Apple TV / modern cinema aesthetic** across all 7 themes while preserving razor-sharp D-Pad navigation and Car touch ergonomics:

- **🧭 Floating Glass Top Pill Navigation**: Replaces the legacy left rail to unlock **100% horizontal screen width**, featuring a centered glass pill dock, glowing high-contrast focus pills, and seamless `DPAD_UP / DPAD_DOWN` transitions.
- **🌌 Zero-Blur Cover Ambient Backdrop**: Extracts dominant cover tones on an 8×8 grid for smooth radial ambient lighting across all 7 dark and light themes with **zero GPU blur cost**.
- **⚡ Hardware-Tiered Playback & OpenGL ES 2.0 Atlas Danmaku**: Automatically adapts between single-draw-call OpenGL texture-atlas danmaku on wide-bus devices and optimized 2-layer Canvas + VPU overload protection on entry-level boards.
- **📡 Real-Time Live Following & Clean Categories**: Parallel real-time follow status refresh (`liveStatus == 1`), dual-entry live quality switcher (`MENU` key & bottom bar), and clean live category filtering that strips shopping/interactive clutter.

> **🔑 Signing Key Notice (`v3.3.0+`)**: Official releases from `v3.3.0` onward use the dedicated release signing key (`btelly_qaqmin`). Users upgrading from `v3.2.0` or earlier need a one-time clean uninstall/reinstall; all subsequent updates (including `v4.0.6`) install directly in place.
>
> **⚠️ Disclaimer**: This project is an unofficial open-source client for educational and personal use only and is not affiliated with Bilibili.

---

## 🆕 v4.0 Series Progression (`v4.0.0` → `v4.0.5`)

- **`v4.0.5` (2026-12-04)**: Real-time parallel live follow refresh overriding stale server cache; strict `liveStatus == 1` live vs. offline/replay split; `LiveCategoryFilter` stripping shopping/interactive-game/empty categories; video category moving-cursor highlight fix.
- **`v4.0.4` (2026-12-04)**: Exempted user-followed streamers in Live Recommend "My Following" from minor-protection keyword filtering and preserved a fallback header entry when no followed streamer is currently live.
- **`v4.0.3` (2026-12-04)**: Fixed invisible D-Pad hover cursor on dynamically loaded live category tabs with solid accent + 2dp white-rim pills and inverted text; tightened top bar right-edge spacing.
- **`v4.0.2` (2026-12-04)**: Fixed `MENU` key opening VOD menu in live rooms (now opens live quality menu directly); fixed focused OSD button tooltips; added weak-board VPU overload auto-downgrade from Origin to Blu-ray; removed Home top Hero banner to restore full-height video grid.
- **`v4.0.1` (2026-12-04)**: Added 8×8 zero-blur radial ambient backdrop to Video Detail, hid mobile back arrow in TV mode (kept in Car mode), de-noised secondary detail buttons into calm glass pills, and separated primary action buttons from tag chips.
- **`v4.0.0` (2026-12-04)**: Full-app Cinema Edition redesign—floating glass top pill navigation, obsidian dark palette, 14dp cinema video/live cards with glowing focus rings, cinema player OSD (focus-expanding scrubber, tooltips, translucent clock pill), three-pane Settings with live inspector card, and unified 22dp glass dialogs.

---

## 📷 Screenshots

| Home | Player & Danmaku |
| :---: | :---: |
| <img src="screenshots/home.png" alt="Home" width="460"/> | <img src="screenshots/player.png" alt="Player" width="460"/> |

| Video Detail | About & Dual-Channel Updates |
| :---: | :---: |
| <img src="screenshots/detail.png" alt="Detail" width="460"/> | <img src="screenshots/about.png" alt="About" width="460"/> |

---

## 📋 Version History

| Version | Date | Highlights |
|---|---|---|
| **v4.0.5** | 2026-12-04 | Real-time live follow refresh · strict live vs. replay/offline split · clean live category filter |
| **v4.0.4** | 2026-12-04 | Fixed Live Recommend "My Following" filter & fallback entry |
| **v4.0.3** | 2026-12-04 | High-contrast moving cursor on dynamic live category tabs · top bar edge spacing polish |
| **v4.0.2** | 2026-12-04 | Live quality `MENU` key fix · weak-board VPU overload auto-downgrade · full-height Home grid |
| **v4.0.1** | 2026-12-04 | Zero-blur 8×8 ambient detail backdrop · TV back-arrow cleanup · calm glass secondary pills |
| **v4.0.0** | 2026-12-04 | Full Cinema Edition UI overhaul: floating top glass nav, obsidian cards, cinema OSD, 3-pane Settings |
| **v3.4.0** | 2026-12-03 | OpenGL ES 2.0 texture-atlas danmaku renderer · 3-state Auto/On/Off toggle · crisp Canvas alignment |
| **v3.3.1** | 2026-12-03 | Zero-allocation FLV HEVC demuxer · weak-board keyframe drop tuning · low-RAM danmaku budget |
| **v3.3.0** | 2026-12-03 | 3-state Hardware Compat Mode · tiered live CDN & cross-engine recovery · new release keystore |
| **[▶ Full Log](CHANGELOG.md)** | — | Earlier releases (`v1.2.0 ~ v3.2.0`) in [CHANGELOG.md](CHANGELOG.md) |

---

## ☕ Sponsor

If BTelly improved your living-room TV or car-headunit viewing experience, starring the repo or buying a coffee via **BNB Smart Chain (BEP-20)** helps cover ongoing testing and API costs.

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="300">
</p>

---

## 🛠️ Build & Credits

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease -PreleasePropsFile=/path/to/keystore.properties
```

Maintained by **[QAQMin](https://github.com/qaqmin)**. Grateful to [BBLL](https://github.com/xiaye13579/BBLL), [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect), [PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus), [BiliPai](https://github.com/jay3-yy/BiliPai), and [blbl](https://github.com/cat3399/blbl).
