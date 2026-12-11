**English** | [简体中文](README.zh-CN.md) | [日本語](README.ja-JP.md) | [한국어](README.ko-KR.md)

---

# <p align="center">B视机 · BTelly</p>
<p align="center"><strong>Third-party Bilibili client for Android TV / car head units | Unofficial | Kotlin + Koin | Dual playback cores · danmaku & comments · sponsor-skip | No ads</strong></p>
<p align="center">
    <a href="https://github.com/qaqmin/btelly/releases/latest">
        <img alt="Latest Release" src="https://img.shields.io/github/v/release/qaqmin/btelly?style=flat&color=blue">
    </a>
    <a href="https://github.com/qaqmin/btelly/actions/workflows/build-apk.yml">
        <img alt="Build Status" src="https://github.com/qaqmin/btelly/actions/workflows/build-apk.yml/badge.svg">
    </a>
    <a href="https://github.com/qaqmin/btelly/issues">
        <img alt="GitHub Issues" src="https://img.shields.io/github/issues/qaqmin/btelly?style=flat&color=red&label=%F0%9F%90%9B%20Bug%20%2F%20Feature">
    </a>
    <img alt="API" src="https://img.shields.io/badge/API-23%2B-brightgreen">
    <img alt="Android" src="https://img.shields.io/badge/Android-15%20ready-blue">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.1.0-purple">
</p>

---

> ### 👤 Maintainer's Corner
> This project is maintained in spare time, with real-device acceptance on a TV box and a stable
> output line from a remote Mac build machine. Every reported bug gets investigated and fixed, one by one.
>
> - 📺 **Test devices**: an Android TV box (remote-control acceptance focus), plus car display-mode adaptation
> - 🚗 **Car mode**: one toggle in settings — text and touch spacing scale up by ~25% uniformly, zero change in TV mode
>
> 📌 **Account migration notice (2026-10-10)**: this project's GitHub accounts have been banned twice — **min09577** and **qaqmin09577** were both taken down for reasons beyond our control (all repositories 404). Two fallen accounts, remembered here.
> The project has fully migrated to the new account **[qaqmin](https://github.com/qaqmin/btelly)**;
> the Codeberg mirror (min09577/btelly) keeps syncing as a backup channel.
> The in-app update check supports **dual-channel detection across GitHub / Codeberg**, automatically picking the newest version;
> 🔑 **v3.3.0 Signing Key Notice (2026-12-03)**: starting from `v3.3.0`, BTelly uses a new dedicated release signing key (`btelly_qaqmin`). **When upgrading from `v3.2.0` or earlier, please uninstall the previous version first before installing `v3.3.0`; all future releases after `v3.3.0` can be installed directly over the top.**

---

## ☕ Sponsor (Totally Optional)

This project is written with love in spare time, and I'm happy whenever it helps someone.
The ever-growing test API usage has exceeded my expectations though, and countless debugging hours have eaten into my rest time (lol).

If this project happens to solve a problem for you, or saves you some tinkering time, a tip is welcome — but entirely optional.
All tips go toward "refilling" the API bills, and are the biggest motivation to keep updating it without hesitation.

Of course, it's completely voluntary — please don't feel any pressure. If you find it useful, a **Star** is encouragement enough!

> **Tip:** to spare everyone hefty transfer fees, **BNB Smart Chain (BEP-20)** is the suggested network. Thanks for the support!

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="360">
</p>

<p align="center"><i>Binance Wallet QR (USDT · BNB Smart Chain / BEP-20)</i></p>

---

## ✨ Why BTelly

| Feature | Description |
|------|------|
| 📺 **TV / car dual form factors** | Built for remote control; car mode scales text and spacing up ~25% uniformly, seven themes adapt globally |
| 🎬 **Full video library** | Anime, movies, TV series, UGC; five home tabs: Recommended / Trending / Ranking / Anime / Cinema |
| 🔀 **Dual playback cores** | Switch freely between ExoPlayer / IjkPlayer, effective on next playback; IjkPlayer ships in-package (all ABIs), no runtime download |
| 📡 **Live & CCTV** | Live-stream danmaku in real time; CCTV channels 1-17 switch up/down with the remote |
| 💬 **Danmaku engine** | Protobuf protocol parsing with smart occlusion avoidance |
| 🗨️ **In-player comments** | Playback → More actions → Comments; the comment page overlays the player, BACK returns to playback without losing the picture |
| ✈️ **Sponsor-skip** | Automatically skips sponsor/intro/outro segments with markers on the progress bar |
| 🎮 **Interactive video / Douyin mode** | Branch choices for interactive videos; swipe up/down for the recommendation feed in Douyin mode |
| 👶 **Teen mode** | Parental-control content filtering toggled directly in settings, no cheat codes |
| 🔍 **Search / Favorites / History** | Search straight into playback, stacked favorites cards, automatic resume |
| ✨ **Min-ified motion** | Focus springs / list stagger / Hero transitions, one master switch back to zero animation |
| 📲 **QR-code login** | Quick TV-side QR login; credentials stay on-device |
| 🔒 **Privacy first** | No tracking, talks only to Bilibili APIs, collects and uploads nothing |
| 📱 **Long-generation compatibility** | Spans Android 6.0 (API 23) to Android 15 (API 35) |

---

## 📖 Introduction

BTelly (B视机) is an **unofficial** Bilibili client for Android TV and car head units, written in Kotlin with an MVVM + Koin architecture and a signature deep-teal design language. It is purpose-built for TV remotes and car controls: large focus targets, generous spacing, fully remote-reachable — covering the whole journey from browsing and playback to danmaku interaction and binge-watching.

> **⚠️ Notice:** this software and its source code are for learning and communication only. Commercial use is strictly prohibited. Not affiliated with Bilibili.

### 🛠️ Tech Stack

- **Kotlin 2.1.0** · MVVM + Koin dependency injection
- **Coroutines + Flow + LiveData** for async
- **Retrofit + OkHttp + Gson** networking
- **Media3 (ExoPlayer) / IjkPlayer** dual playback cores (CCTV via WebView)
- **Danmaku engine** (Protobuf protocol parsing)
- **DataStore Preferences** storage
- **AndroidX** UI components
- **minSdk 23 (Android 6.0)** / **targetSdk 35 (Android 15)**

## 📷 Screenshots

Home (Recommended / Trending / Ranking / Anime / Cinema)
<img width="960" height="540" alt="home" src="screenshots/home.png" />

Playback & danmaku
<img width="960" height="540" alt="player" src="screenshots/player.png" />

Video detail
<img width="960" height="540" alt="detail" src="screenshots/detail.png" />

About & update check
<img width="960" height="540" alt="about" src="screenshots/about.png" />

### v4.0.26 (2026-12-11) — Strict CCTV HLS Sniff Filter & Stale Callback Guard
- Added `CctvSniffFilter` to require `.m3u8` strictly on URL path and block CCTV telemetry/analytics hosts (`p.data.cctv.com`, etc.).
- Added `sniffTargetGeneration` guard so stale WebView teardown callbacks can never hijack active hardware-decoded streams.

## 🆕 v4.0.22 — Dead-Link Purge & On-Device Rate-Limited Network Health Filter

- **Bulk Dead-Host Purge (~75% Dead Links Removed)**: Filtered 32 verified dead/SSL-broken/403/404/500 IPTV relays in `IptvM3uParser` while preserving `/huya/` room IDs for the official WUP engine.
- **On-Device Rate-Limited Health Filter (`ChannelHealthFilter`)**: Deduplicates by unique host (`1` tiny 512-byte probe per host, max concurrency `6`, 24h local cache) to avoid upstream rate limits, auto-skips IPv6-only streams on IPv4-only networks, and adds **过滤失效频道** in the **MENU** overlay for one-click re-probing.

## 🆕 v4.0.21 — Channel Favorites, Cross-Group Resume, Fast Failover & Resolution OSD

- **Persistent Channel Favorites (`★ 我的收藏`)**: Press **DPAD Right** in the channel drawer or toggle **☆ 收藏当前频道** in the **MENU** overlay to pin favorite channels into a persistent top group across restarts.
- **MENU Line Switcher Header Fix & Multi-Line CCTV**: Switching lines via MENU now preserves per-URL `User-Agent`, `Referer`, and `Origin`, and exposes direct line switching for multi-line CCTV streams.
- **Full-Group Last-Channel Resume**: Re-entering Live TV now restores your last watched channel across all M3U groups (satellite TV, movie/anime carousels, Huya, CCTV), not only platform streams.
- **Fast Multi-Line Failover & `http-referer` Support**: IPv4-first DNS, 5s/8s timeouts, 1-retry failover policy for multi-line streams, official CDN prioritization (`cztv.com`, `bestv.cn`), per-URL `http-referer` parsing, and live resolution/line OSD badges (`1080p` / `720p` / `4K`).

## 🆕 v4.0.20 — Full CCTV-1~17 Direct HD Coverage & Dead IPTV Host Filtering

- **Filtered Unreachable Dead/Campus IPTV Hosts**: Excluded dead hosts from `IptvM3uParser` so channels like CCTV-13 never stall waiting on 40s socket timeouts.
- **Full CCTV-1~17 Direct HD Native Decode**: Automatically propagates the active UA-authenticated direct CCTV template across all CCTV channels (`CCTV-1` through `CCTV-17` and `CCTV-5+`), enabling instant <1s HD hardware playback without WebView buffering.

## 🆕 v4.0.19 — Upgraded All Huya Carousel/Esports Streams to Official WUP Long-Lived Tokens + Fixed CCTV Direct Playback & Per-URL User-Agent

- **All Huya M3U Carousel & Esports Channels Upgraded to Zero-Cutoff Engine**: `HuyaDirectProvider` now intercepts `/huya/<roomId>` and `huya.com/<roomId>` URLs from M3U playlists and resolves them via official WUP `huya_pc_exe` + `HYSDK` UA + H.264 (with automatic fallback to the original M3U URL), eliminating the ~120s CDN disconnect cycle across all movies, TV dramas, and anime in Huya carousel groups.
- **Fixed CCTV Channels Unreachable / WebView Buffering Stall**: Added per-URL `http-user-agent` parsing and forwarding in `IptvM3uParser` / `MarmotLiveActivity`, prioritized `ghfast.top` mirror for built-in M3U sources, enabled instant native H.264 direct playback for CCTV channels with unified fallback lookup across direct IPTV groups, and applied IDR keyframe alignment to `/live.php` redirected HLS streams.

## 🆕 v4.0.18 — Fixed HLS/CCTV Hardware-Decode Green Screen & No-Frame Fallback

- **Eliminated HLS Green Screen**: Removed `FLAG_ALLOW_NON_IDR_KEYFRAMES` and disabled `allowChunklessPreparation` on `HlsMediaSource` so hardware decoders wait for a clean IDR keyframe before rendering.
- **True `onRenderedFirstFrame` Watchdog & `cctvchild` Mapping**: Switched no-video detection to `onRenderedFirstFrame()` with 5-second automatic fallback for both direct streams and CCTV channels, and mapped `cctvchild` to `CCTV14`.

## 🆕 v4.0.17 — Eliminated 2-Minute Periodic Huya Rebuffer (WUP PC Long-Lived Token + HYSDK UA)

- **Zero 2-Minute CDN Cutoffs**: Upgraded Huya direct stream signing from the mini-program `tars_mp` token (which Huya CDN terminates with EOF every ~120s) to the official WUP `getCdnTokenInfoEx` PC client token (`ctype=huya_pc_exe`, `rotl64(uid)`, `&codec=264`, and official `HYSDK` User-Agent), with automatic fallback preserved.
- **Smoother Live Buffering**: Tuned Media3 `DefaultLoadControl` live buffer window to `5s–25s` for uninterrupted long-session playback.

## 🆕 v4.0.16 — Fixed Huya Live Freeze After Minutes (FLV-First + Auto Stall Recovery)

- **FLV-First Continuous Streams**: Prioritizes Huya AL/TX/HS FLV streams over the short 6-second HLS sliding window (keeping HLS as fallback) with tuned 2.5s live buffering and window-level keep-screen-on.
- **9s Stall Watchdog & Auto Re-Sign**: Detects silent frame freezes or stream ends and automatically re-signs fresh official stream URLs to resume playback seamlessly.

## 🆕 v4.0.15 — Direct Huya Live Aggregation (Watch Together / ACG / Hot)

- **Pluggable Direct Platform Architecture (`LivePlatformProvider`)**: Fetches live rooms directly from official public endpoints instead of flaky third-party M3U relays, placing **Huya Watch Together (24/7 movies & anime)**, **Huya ACG**, and **Huya Hot** right at the top of the Channels menu.
- **On-Demand Multi-CDN Official Streams**: Signs fresh AL/TX/HS HLS & FLV streams on demand with native Media3 hardware decoding while keeping custom M3U subscriptions intact.

## 🆕 v4.0.14 — Fixed Channel List Long-Press Focus Escape & Prioritized Huya Carousels

> ### 🎯 Rock-Solid D-Pad Scrolling · High-Reliability Huya Carousel & Esports Groups First
> - Rewrites `FocusLockRecyclerView` vertical focus locking and switches `GroupAdapter` / `ChannelAdapter` to payload-only updates with `itemAnimator = null`, completely fixing cursor escape and focus scrambling when holding D-Pad Down rapidly.
> - Automatically groups and prioritizes high-reliability Huya carousel and esports streams at the top of the channel menu while stripping unreliable proxy groups.

## 🆕 v4.0.13 — Renamed to "Channels", Custom M3U Subscriptions & IPv4-First Routing

> ### 📺 Clean "Channels" Tab · Custom M3U Subscriptions · IPv4-First Curated Streams
> - Renames the TV live tab and settings labels from `CCTV` to clean **Channels (频道)**.
> - Adds **Channel Source Subscription (M3U)** in **Settings → Playback**, allowing users to paste any custom M3U/M3U8 playlist (including home multicast `rtp2httpd`/`udpxy` feeds) or revert to built-in curated animation/movie/IPv4 sources.
> - Prioritizes IPv4 URLs ahead of IPv6 per channel to prevent stalls on IPv4-only networks.

## 🆕 v4.0.12 — Restored Full Animation/Movie/Theater Groups & Fixed Audio-Only Black Screen

> ### 🎬 Full v4.0.8 Channel Ecosystem + MPEG-TS Video Fix & No-Video Auto-Failover
> - Restores **Animation**, **Movies**, **Classic Theater**, **Sports**, **Satellite**, and **HK/Macau/TW** groups from `v4.0.8` while keeping targeted blocking on ad-hijack CCTV IPs.
> - Enables `FLAG_ALLOW_NON_IDR_KEYFRAMES`, `DefaultRenderersFactory.setEnableDecoderFallback(true)`, and a 6-second no-video watchdog that automatically switches to the next backup line if a stream plays audio without video.

## 🆕 v4.0.11 — Restored Clean Domestic Operator Streams (CCTV / Satellite / Kids Animation)

> ### 📺 Fast Domestic Playback + Dedicated Kids Animation Group + Targeted Ad-Hijack Blocking
> - Restores `IPTV-CN` clean domestic operator streams (CCTV, Satellite, Regional, HK/Macau) and adds a dedicated **Kids Animation** group, while keeping ad-polluted `Guovin` hijackers permanently blocked and preserving curated `iptv-org` global channels.
> - Official CCTV 403 now falls back cleanly to verified domestic operator direct HLS on native ExoPlayer (with fixed `WebChromeClient` System WebView fallback).

## 🆕 v4.0.10 — Live Source Purge: Removed Ad-Polluted Scraped Feeds & Fixed Official CCTV 403

> ### 🧹 Zero Scraped Ad-Loop Pollution · 100% Official CCTV & Clean HTTPS Global FTA
> - **Removed Polluted Third-Party Feeds**: Drops raw-IP scraped playlists (`Guovin/iptv-api`, `IPTV-CN`), purges legacy caches automatically, and restricts `IptvM3uParser` strictly to official broadcaster HTTPS domains from `iptv-org/iptv`.
> - **Fixed Official CCTV 403 Handling**: Removes third-party fallback for CCTV completely, forwards WebView cookies/headers to Media3 ExoPlayer, and falls back to clean **System WebView** (never X5) if a CCTV CDN node rejects direct HLS playback.

## 🆕 v4.0.9 — Curated iptv-org Global Channels, Free Native Subtitles & One-Tap Refresh

> ### 🌍 Global 1080p FTA Channels · Zero-Cost Native CC / WebVTT Subtitles
> - **Curated Global Public Channels**: Dynamically fetches non-geo-blocked 24/7 flagship streams from `iptv-org/iptv`, adding **International News** (NHK World, Al Jazeera, DW, France 24, Euronews, Sky News, ABC News, CNA, Arirang, CGTN), **Documentary & Sports** (CGTN Documentary, FIFA+, NASA, Red Bull TV), and **Music** (Clubbing TV, Classica, Deluxe Music).
> - **Free Native Embedded Subtitles**: Enables Media3 CEA-608/708 & WebVTT subtitle tracks with cinema TV styling (zero API cost, zero CPU overhead), plus instant `Subtitles On/Off` and `Refresh Public Sources` controls in the `MENU` bar.

## 🆕 v4.0.8 — Native ExoPlayer CCTV & Free Public IPTV Release

> ### 🔄 Version Bump for In-App OTA Detection
> - Bumps release version to `v4.0.8` (`versionCode = 109`) so users on `v4.0.7` and earlier can detect and install the update directly via the in-app updater.
> - Includes the full native **Media3 ExoPlayer** hardware-decoded CCTV playback engine (bypassing X5 WebView hangs) and built-in public free IPTV M3U sources (`Guovin/iptv-api`, `IPTV-CN`, `iptv-org`) with multi-line auto-failover.

## 🆕 v4.0.7 — Native ExoPlayer CCTV Playback & Public Free IPTV Sources

> ### 📺 Hardware-Decoded Live TV · Zero X5 WebView Hangs + Public M3U Channels
> - **Fixed CCTV Infinite Loading Permanently**: Replaces X5 WebView MSE playback with a 1×1 headless System WebView `.m3u8` sniffer that immediately stops once the official CCTV HLS URL is captured, handing the stream to native hardware-accelerated **Media3 ExoPlayer**.
> - **Built-In Free Public IPTV Playlists**: Asynchronously loads open-source public M3U playlists (`Guovin/iptv-api`, `IPTV-CN`, `iptv-org` with 6-hour local cache & mirror fallback), adding Satellite, Regional, HK/Macau, and public FTA channels alongside official CCTV.
> - **Multi-Line Auto-Failover**: Aggregates backup URLs per channel with automatic failover on error/buffer timeout and manual line switching via the `MENU` key.

## 🆕 v4.0.6 — Refreshed Adaptive Icon, 16:9 TV Banner & Built-In 6-Icon Switcher

> ### 🖼️ Built for Both Square and Circular TV Launchers
> - **New Default Icon (Neon Ribbon B)**: Obsidian backdrop with a cyan-to-sakura folded ribbon geometric `B` and play-triangle negative space, framed inside Android's `66%` adaptive safe zone so square, rounded-square, and circular TV launchers never clip.
> - **Dedicated 16:9 Android TV Banner**: Crisp `640×360` widescreen banner (`B视机 / BTELLY`), replacing the stretched square launcher icon.
> - **6 Built-In Switchable Icons**: Pick from 6 cinema icons in **Settings → UI → App Icon** (Neon Ribbon B, Aurora Glass B, Dark Titanium B, Prism Glass, Titanium TV, Crystal TV); each includes its own adaptive icon and 16:9 TV banner, with instant splash & top-bar logo sync.

## 🆕 v4.0.5 — Real-Time Live Follow Refresh & Clean Category Pipeline

> ### 📡 Instant Live/Offline Status & Clutter-Free Live Categories
> - **Parallel Real-Time Follow Refresh**: Refreshing Live Recommend fetches real-time follow status in parallel to override stale server cache and bypasses request coalescing on manual refresh.
> - **Strict Live vs. Offline Split**: Unified `LiveCategoryFilter` splits `liveStatus == 1` (live) from offline (`0`) and replay (`2`) streamers cleanly.
> - **Clean Live Categories**: Strips shopping, interactive-game, and empty commercial live categories automatically, and fixes moving D-Pad cursor visibility on video category tabs.

## 🆕 v4.0.4 — Restored "My Follows" on Live Recommend

> ### ❤️ Followed Streamers Exempt from Content Filtering
> - Exempts the Live Recommend "My Follows" row from generic feed filtering and keeps the header accessible even when 0 followed streamers are currently live.

## 🆕 v4.0.3 — High-Contrast D-Pad Focus Cursor on Live Category Tabs

> ### 🎯 Clear Moving Focus Across Dynamically Loaded Tabs
> - Fixes near-invisible moving focus cursor on live category chips with a high-contrast solid pill, `2dp` white focus rim, and automatic text color inversion.

## 🆕 v4.0.2 — Live Quality Menu Fix, Weak-Board Overload Protection & Banner Cleanup

> ### ⚡ Smoother Live Playback & Cleaner Home Grid
> - Fixes `MENU` key opening the VOD menu inside live rooms, restores dual-entry live quality switching (`MENU` + bottom bar) and OSD focus tooltips, adds automatic Origin-to-Blu-ray downgrade on VPU overload, and removes the oversized Home hero banner.

## 🆕 v4.0.1 — Zero-Blur 8×8 Cover Ambient Backdrop & TV Detail Polish

> ### 🌌 Lightweight Dynamic Ambience for Living-Room Screens
> - Adds `AmbientColorExtractor` 8×8 cover dominant-color sampling for zero-blur radial ambient backgrounds on Video Detail, hides mobile back arrows in TV mode (kept in Car mode), and refines the action dock and tag chips.

## 🆕 v4.0.0 — Full-App Cinema Edition Overhaul

> ### 🎬 Floating Glass Top Navigation, Obsidian Palette & Three-Pane Settings
> - Replaces the legacy sidebar with a floating glass top pill navigation bar freeing 100% horizontal width, unifies 7 dark/light themes with 14dp cinema cards and glowing double-ring focus, upgrades the Cinema Player OSD (`3dp → 6dp` focus scrubber, translucent clock pill), and introduces three-pane Settings with a live inspector & hardware/engine status card.

## 🆕 v3.1.0 — Live "My Following" rework

> ### 🏆 Every followed streamer, live status at a glance
> Press OK on the live page's "My Following" section title to open the follow-list page: **all followed streamers, paginated in full**,
> no longer limited to the small preview module on the home page;
> grouped display — "Live" items enter the room directly on OK, "Offline" items open the streamer's user space;
> a summary bar at the top shows "Live N · Offline M" in real time;
> room clicks inside the live-home follow module were fixed along the way, as well as the card heat display showing 0 (cards now show the server-preformatted viewer text, and the badge is hidden for offline streamers).

## 🆕 v3.0.9 — Ranking tab + in-player comments

> ### 🏆 Ranking tab + in-player comments
> New "Ranking" tab on the home page (Recommended / Trending / Ranking / Anime / Cinema, five in total);
> the player's "More actions" panel gained a comments entry — the comment page overlays the player and BACK returns to playback without interruption
> (a crash from a missing comment-page container was fixed along the way); the update check was upgraded to dual-channel.

## 🆕 v3.0.8 — Hero transition: covers fly into the detail page

> ### 🖼️ Tap a card, the cover flies over
> Tapping a video card flies the cover from its original position to the header image spot (300ms decelerated interpolation, corner radius morphing through the flight), and BACK flies it back to the card; related videos inside the detail page chain the same motion. Covers every card entry (home/dynamics/search/favorites/history); if detail data is slow or the API fails, the overlay retracts after 2.5s without blocking the page; the whole chain is gated by the "Min-ified" master switch.

## 🆕 v3.0.7 / v3.0.6 — Min-ified motion rolled out across the app

> ### 🎞️ List stagger + spring dialogs
> Home/live lists stagger in on first entry (12% progressive delay per item, 14% rise + fade); all 16 dialogs spring in (0.92x scale bounce + fade), home/live page switches cross-fade — all gated by the "Min-ified" master switch: off means zero animation.

## 🆕 v3.0.5 — Min-ified motion master switch

> ### 🎛️ One switch, two personalities
> New "Min-ified" master toggle in Settings → UI (on by default): off disables all motion app-wide, equivalent to the system "remove animations" option, friendly to low-end devices and motion-sensitive users.

## 🆕 v3.0.4 — Focus springs: even the remote gets an "Apple" feel

> ### 🍏 The motion foundation lands
> Video cards, tab chips, the nav rail and settings rows subtly scale-bounce and lift on focus, decelerating back on blur — all driven by central UiMotion / UiFocusMotion tokens.

## 🆕 v2.1.0 — Renamed BTelly · dual playback core era

> ### 🔀 Freely switch ExoPlayer / IjkPlayer
> New "Playback core" setting: IjkPlayer supports video and live playback (DASH dual tracks merged via local MPD, live via direct FLV/HLS), native libs ship for all ABIs; it is a Media3 Player façade implementation, so danmaku/progress/control paths need zero adaptation. Teen mode became a direct settings toggle, effective immediately.
>
> ### 🏷️ Unified branding
> UI, icons, package name and repository naming all switched to BTelly; the install identifier changed to com.btelly.

## 💡 Tips / Pro Tips

| Scenario | Suggestion |
|------|------|
| 🕹️ **Pure remote control** | OK to play/confirm, BACK steps back; long-press a video card for the quick menu |
| 💬 **Reading comments** | During playback → More actions → Comments; BACK returns to the player, playback never stops |
| ✈️ **Sponsor-skip** | Skippable segments are marked automatically on the player progress bar, following the setting |
| 👶 **Teen mode** | Settings → Teen mode, one tap to use, blocks unsuitable content |
| 🔄 **Check for updates** | Settings → About → Check update (dual channel across GitHub / Codeberg, newest wins) |
| 🐛 **Troubleshooting** | About page → View log → Copy, and attach it when filing an issue |

## 💬 Feedback & Contribution

Found a bug? Have an idea? File it via GitHub Issues:

<p align="center">
    <a href="https://github.com/qaqmin/btelly/issues">
        <img alt="GitHub Issues" src="https://img.shields.io/github/issues/qaqmin/btelly?style=flat&color=red&label=%F0%9F%90%9B%20Bug%20%2F%20Feature">
    </a>
</p>

> Please attach the **app log** (About page → View log → Copy) when filing — the more detail, the faster the fix.

## 👨‍💻 Original Author

This project is developed and maintained by **[QAQMin (min09577)](https://github.com/qaqmin)**, and was renamed to BTelly in 2026-09.

> 🙏 **Most pages and interaction logic follow [BBLL](https://github.com/xiaye13579/BBLL)**, with some key features referencing PiliPlus / BiliPai / Blbl, and Bilibili API behavior referencing
> [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect).
> Heartfelt thanks to the above open-source projects.

## 🔗 Friendly Links

+ [SocialSisterYi/bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect) - Bilibili API reference collection
+ [xiaye13579/BBLL](https://github.com/xiaye13579/BBLL) - the main reference for pages and interaction logic
+ [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus) / [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai) / [cat3399/blbl](https://github.com/cat3399/blbl) - references for some key features

---

## 📋 Version History

| Version | Date | Description |
|---|---|---|
| v4.0.22 | 2026-12-10 | 🧹 **Dead-Link Purge & Network Health Filter** — Purged 32 dead IPTV hosts · on-device rate-limited host probe (`1 req/host`, 24h cache) · auto IPv6 skip on IPv4 networks |
| v4.0.21 | 2026-12-09 | ⭐ **Live TV UX & Fast Failover** — Persistent `★ 我的收藏` favorites · cross-group resume · MENU header preservation · IPv4-first fast failover & resolution OSD |
| v4.0.20 | 2026-12-09 | 🔧 **Full CCTV-1~17 Direct HD** — Filtered dead IPTV hosts · full CCTV-1~17 instant native H.264 playback |
| v4.0.19 | 2026-12-09 | 🔧 **Huya M3U Zero-Cutoff + CCTV Direct Fix** — Auto-upgrade `/huya/<id>` M3U streams to WUP `huya_pc_exe` · per-URL `http-user-agent` forwarding · instant native CCTV direct HLS |
| v4.0.18 | 2026-12-09 | 🔧 **Fixed HLS/CCTV Green Screen** — IDR keyframe alignment · true `onRenderedFirstFrame` 5s fallback · `cctvchild` → CCTV14 mapping |
| v4.0.17 | 2026-12-09 | 🔧 **Fixed 2-Min Huya Cutoff** — Upgraded to WUP `huya_pc_exe` long-lived token + `HYSDK` UA · tuned 5s–25s live buffer |
| v4.0.16 | 2026-12-09 | 🔧 **Fixed Huya Playback Freeze** — FLV-first continuous streams · 9s stall watchdog with auto URL re-signing · window keep-screen-on |
| v4.0.15 | 2026-12-05 | 🚀 **Direct Huya Live Aggregation** — pluggable LivePlatformProvider · live Huya Watch Together / ACG / Hot with on-demand multi-CDN HLS/FLV · custom M3U preserved |
| v4.0.14 | 2026-12-05 | 🎯 **Fixed Channel Focus Escape & Huya Top Groups** — rock-solid FocusLockRecyclerView D-Pad repeat · Huya carousels prioritized |
| v4.0.13 | 2026-12-05 | 📺 **"Channels" Rename & Custom M3U Subscriptions** — clean UI naming · custom M3U URL input in Settings · IPv4-first curated streams |
| v4.0.12 | 2026-12-05 | 🎬 **Restored Animation/Movie Groups & Audio-Only Fix** — v4.0.8 groups restored · targeted ad-IP block · non-IDR TS fix & no-video auto-switch |
| v4.0.11 | 2026-12-05 | 📺 **Restored Clean Domestic Streams & Kids Animation** — IPTV-CN domestic OTT restored · targeted ad-hijack blocklist · global iptv-org preserved |
| v4.0.10 | 2026-12-05 | 🧹 **Live Source Purge** — removed ad-polluted scraped IP feeds · fixed CCTV 403 with cookie forwarding & clean System WebView fallback |
| v4.0.9 | 2026-12-05 | 🌍 **Curated Global IPTV & Free Native Subtitles** — iptv-org flagship global groups · Media3 CC/WebVTT toggle · one-tap source refresh |
| v4.0.8 | 2026-12-04 | 🔄 **Native CCTV & Public IPTV Release** — version bump for in-app update detection · Media3 hardware CCTV & public M3U auto-failover |
| v4.0.7 | 2026-12-04 | 📺 **Native ExoPlayer CCTV & Free Public IPTV** — eliminates X5 infinite loading · hardware HLS playback · public M3U channels with auto-failover |
| v4.0.6 | 2026-12-04 | 🖼️ **Refreshed Icon & 6-Icon Switcher** — Neon Ribbon B adaptive icon + 16:9 TV banner · 6 switchable icons in Settings · instant in-app logo sync |
| v4.0.5 | 2026-12-04 | 📡 **Real-Time Live Follow & Clean Categories** — parallel follow refresh · strict live/offline split · strips shopping/interactive live tabs |
| v4.0.4 | 2026-12-04 | ❤️ **Restored Live "My Follows"** — exempts followed streamers from feed filter · preserves header when 0 live |
| v4.0.3 | 2026-12-04 | 🎯 **Live Category Focus Cursor** — high-contrast solid pill + 2dp white rim · tightened top-bar padding |
| v4.0.2 | 2026-12-04 | ⚡ **Live Quality & Smoothness** — fixed MENU key in live rooms · OSD tooltips · VPU overload auto-downgrade · removed Home hero banner |
| v4.0.1 | 2026-12-04 | 🌌 **8×8 Cover Ambient Backdrop** — zero-blur radial ambience · hidden TV back arrow · refined detail dock |
| v4.0.0 | 2026-12-04 | 🎬 **Full Cinema UI Overhaul** — floating glass top bar · 7 tokenized themes · Cinema Player OSD · three-pane Settings |
| v3.4.0 | 2026-12-03 | ⚡ **OpenGL ES 2.0 Atlas Danmaku & Hardware Tiers** — tri-state hardware compat & danmaku acceleration |
| v3.3.1 | 2026-12-03 | 🩺 **Live Failover & Stability** — tiered live recovery improvements |
| v3.3.0 | 2026-12-03 | 🔑 **Independent 50-Year Release Key (`btelly_qaqmin`)** — clean overwrite upgrades going forward |
| v3.1.0 | 2026-10-11 | 🏆 **Live "My Following" rework** — paginated full list of followed streamers · Live/Offline groups · offline jumps to user space · follow-module clicks and card heat display fixed |
| v3.0.9 | 2026-10-05 | 🗨️ **In-player comments + Ranking tab** · dual-channel update check · comment-page container crash fixed |
| v3.0.8 | 2026-09-26 | 🖼️ **Hero transition** — covers fly into the detail page · all card entries covered · fly back on return |
| v3.0.7 | 2026-09-26 | 🎞️ **List stagger entry** — home/live first-entry progressive rise + fade |
| v3.0.6 | 2026-09-26 | 🪀 **Spring dialogs** — 16 dialogs · home/live page-switch fade |
| v3.0.5 | 2026-09-25 | 🎛️ **Min-ified motion master switch** — one tap back to zero animation |
| v3.0.4 | 2026-09-25 | 🍏 **Focus springs** — card/tab/nav-rail focus bounce · UiMotion token foundation |
| v3.0.3 | 2026-09-25 | 🚗 **Car spacing rollout finale** — dialogs + detail-page header · zero change in TV mode |
| v3.0.2 | 2026-09-25 | 📺 **Live-room tokenization finale** — room cards / list background / empty-state copy unified |
| v3.0.1 | 2026-09-25 | 🩺 **Live A/V sync investigation** — 14-minute HEVC real-device telemetry, no drift |
| v3.0.0 | 2026-09-25 | 🎨 **Icon system redrawn (56 icons)** · car mode full-screen rollout · favorites/user-space rework · legacy colors tokenized away |
| v2.1.0 | 2026-09-25 | 🏷️ **Renamed to BTelly** — package switched to com.btelly · **dual playback cores** · teen-mode toggle · welcome/settings rework |
| v2.0.4 | 2026-09-18 | 🐛 **Danmaku scroll-speed fix** · user-space page rework · official-style user info dialog |
| v2.0.3 | 2026-09-10 | 🔤 **UI text size (5 steps)** · **video card size (4 steps)** · home spinner fix |
| v2.0.2 | 2026-09-10 | 🐛 Search bleed / focus-loss fixes · danmaku font cap 100 · 8 cards per row on ultra-wide |
| v2.0.1 | 2026-09-10 | 🎫 **Explicit preview hints** · stop autoplay after preview ends · misc loading fixes |
| v2.0.0 | 2026-09-09 | 📦 **Package rename release** (uninstall before install) · BACK key focus fix |
| [▶ Full log](CHANGELOG.md) | | Earlier versions (v1.2.0 ~ v1.6.x, 2025-04 ~ 2026-09) in CHANGELOG.md |

---

## 🛠️ Build Instructions

### Prerequisites

- **JDK 17+**
- **Android SDK** (compileSdk 35)
- Android Studio (recommended)

### Build Commands

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease
```

Build outputs live in `app/build/outputs/apk/`, named `BTelly-v<version>-<buildType>.apk`.

### Signing

Release signing is managed by the **remote Mac build machine** (one key per project, generated once, never regenerated), and the keystore trio is **not in this repository**. For local release builds, bring your own signing config:

```properties
# keystore.properties (do NOT commit)
storeFile=your_keystore_file.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

> ⚠️ **Note:** never commit `keystore.properties` or any `.jks` file to version control.

---

## ⚠️ Disclaimer

<details>
<summary>🇨🇳 中文</summary>

1. 本软件为**非官方** Bilibili 客户端，与哔哩哔哩（上海宽娱数码科技有限公司）无任何关联。
2. 本软件及源码**仅供学习交流使用，严禁用于商业用途**。
3. 本项目不存储任何视频、弹幕、图片、文字内容，仅作播放呈现；相关内容版权归 Bilibili 及原创作者所有。
4. 本项目不收集、不上传任何用户数据；登录凭据仅保存在本地，不上传至任何第三方服务器。
5. 本项目「按现状」提供，不保证功能可用、稳定或持续更新；因使用本项目产生的任何直接或间接损失，作者不承担责任。
6. 不得在 B 站、官方账号区域（含微博评论区）及微信公众号宣传本项目；不得利用本项目牟利。
7. 若本项目侵犯了您的合法权益，请联系作者，确认后将在第一时间处理或下架。

</details>

<details>
<summary>🇯🇵 日本語</summary>

1. 本ソフトウェアは**非公式**の Bilibili クライアントであり、哔哩哔哩社とは一切の関係がありません。
2. 本ソフトウェアおよびソースコードは**学習・交流のみを目的としており、商業利用は厳禁**です。
3. 本ソフトウェアは動画・弾幕・画像・テキストを一切保存せず、再生呈现のみを行います。
4. 本ソフトウェアはユーザーデータを収集・アップロードしません。ログイン情報はローカルのみに保存されます。
5. 本ソフトウェアは「現状有姿」で提供され、機能の完全性・安定性・継続的な更新を保証するものではありません。

</details>

<details>
<summary>🇰🇷 한국어</summary>

1. 본 소프트웨어는 **비공식** Bilibili 클라이언트이며, 哔哩哔哩와는 아무런 관련이 없습니다.
2. 본 소프트웨어 및 소스코드는 **학습 및 교류 목적으로만 사용되며, 상업적 사용은 엄격히 금지**됩니다.
3. 본 소프트웨어는 영상·탄막·이미지·텍스트를 저장하지 않으며 재생만 제공합니다.
4. 본 소프트웨어는 사용자 데이터를 수집하거나 업로드하지 않습니다. 로그인 정보는 로컬에만 저장됩니다.
5. 본 소프트웨어는 기능의 완전성과 안정성을 보장하지 않습니다.

</details>

<details>
<summary>🇺🇸 English</summary>

1. This software is an **unofficial** Bilibili client and is not affiliated with Bilibili Inc.
2. This software and source code are **for learning and communication purposes only. Commercial use is strictly prohibited**.
3. This project stores no video, danmaku, image, or text content; it only presents playback. All related content copyrights belong to Bilibili and the original authors.
4. This project collects and uploads no user data; login credentials are stored locally only.
5. This software is provided "as is", without warranty of completeness, stability, or continued updates.

</details>

---

<p align="center">
    <sub>Maintainer: <a href="https://github.com/qaqmin">qaqmin</a> (formerly min09577) · Codeberg mirror: <a href="https://codeberg.org/min09577/btelly">min09577/btelly</a> · Source for learning and communication only</sub>
</p>
