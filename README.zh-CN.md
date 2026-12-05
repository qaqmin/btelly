[English](README.md) | **简体中文** | [日本語](README.ja-JP.md) | [한국어](README.ko-KR.md)

---

# <p align="center">B视机 · BTelly</p>
<p align="center"><strong>第三方 Bilibili Android TV / 车机 客户端 | Apple TV 影院大屏 UI · 悬浮玻璃导航 · 双播放内核 · OpenGL 弹幕 · 6 款自适应图标 | Android 6.0 → 15 全世代覆盖 | Kotlin · 无广告</strong></p>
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

> ### 👤 维护者近况 / Maintainer's Corner
> 本项目利用业余时间维护，遥控器真机验收 + Mac 远程构建机持续产出。
> 每一枚被提交的 Bug，都会被逐一排查、逐一修复。
>
> - 📺 **测试设备**：Android 电视盒（遥控器操作验收为主），兼顾车机显示模式适配
> - 🚗 **车机模式**：设置内一键切换，文字与触控间距统一放大约 25%，电视模式零变化
>
> 📌 **账号迁移公告（2026-10-10）**：本项目的 GitHub 账号两度被封——**min09577** 与 **qaqmin09577** 先后因不可抗拒原因封停（仓库均已 404），这里是两位牺牲的账号。
> 项目现已整体迁移至新账号 **[qaqmin](https://github.com/qaqmin/btelly)**；
> Codeberg 镜像（min09577/btelly）继续同步更新，作为备用渠道。
> 应用内「检查更新」支持 **GitHub / Codeberg 双通道检测**，自动取两者中版本最新的一版；
> 🔑 **v3.3.0 正式签名切换提示（2026-12-03）**：自 `v3.3.0` 起启用全新独立正式签名密钥（`btelly_qaqmin`）。**从 `v3.2.0` 及更早版本升级时，需先卸载旧版再安装一次；此后的所有后续版本均可直接覆盖安装，无缝衔接。**

---

## ☕ 随缘赞助 (Sponsor)

这个项目是利用业余时间“用爱发电”写出来的，能帮到大家我非常开心。不过随着项目的不断完善，跑测试消耗的 API Tokens 确实超出了我的预期，加上长时间的调试，也搭进去了不少休息时间（笑）。

如果这个项目恰好为你解决了问题，或者帮你省下了一些折腾的时间，欢迎随缘投喂。你的打赏将全部用于“回血”高昂的 API 账单，这也是让我能毫无顾忌持续更新它的最大动力。

当然，完全自愿，千万别有任何压力。只要你觉得好用，点个 **Star** 同样是对我极大的鼓励！

> **Tip:** 为了避免大家承担高昂的转账手续费，建议通过 **BNB Smart Chain (BEP-20)** 网络进行转账。感谢支持！

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="360">
</p>

<p align="center"><i>币安收款二维码 · Binance Wallet QR（USDT · BNB Smart Chain / BEP-20）</i></p>

---

## ✨ 为什么选择 B视机 / Why BTelly

| 特性 | 说明 |
|------|------|
| 🎨 **影院沉浸 UI (v4.0)** | 顶部悬浮玻璃胶囊导航释放 100% 屏宽；7 套黑曜石/浅色皮肤、14dp 影院大卡、外青内白双层发光焦点环、详情页 8×8 零模糊封面氛围光 |
| 🖼️ **内置 6 款自适应图标** | 默认「霓虹折带 B」自适应图标 + 专属 16:9 电视横幅，设置页内置 6 款影院图标自由切换，适配方形与圆形桌面 |
| 📺 **电视/车机双形态** | TV 模式隐藏手机返回箭头、专为遥控器优化焦点；车机模式一键开启，文字与触控间距统一放大约 25% |
| 🎬 **全站视频** | 番剧、电影、电视剧、UGC；首页推荐/热门/排行榜/番剧/影视五大 tab |
| 🔀 **双播放内核** | ExoPlayer / IjkPlayer 自由切换，下次播放生效；IjkPlayer 随包分发（全 ABI），无需额外下载 |
| 📡 **纯净直播 & CCTV** | 实时关注开播刷新、MENU/底栏双入口切清晰度、弱板原画过载自动降蓝光、自动清洗购物/互动玩法分区；央视 1-17 套遥控器上下切台 |
| 💬 **OpenGL / Canvas 双路径弹幕** | 自研 Protobuf 协议解析 + 人物防挡蒙版 + 硬件分级加速（宽总线启 OpenGL ES 2.0 图集批绘，弱板自动降级优化版 Canvas） |
| 🗨️ **播放器内评论** | 播放中 → 更多操作 → 评论，评论区直接覆在播放器上，BACK 即回播放器，不错过正在播的画面 |
| ✈️ **空降助手** | 自动跳过恰饭/开场/片尾片段，进度条显示片段标记 |
| 🎮 **互动视频 / 抖音模式** | 互动分支选择；抖音模式上下滑动切换推荐流 |
| 👶 **青少年模式** | 设置内即点即用的家长控制内容过滤，无需秘籍 |
| 🔍 **搜索/收藏/历史** | 搜索直达播放、收藏夹卡片堆叠、观看进度自动续播 |
| ✨ **Min化 动效** | 焦点弹簧 / 列表浮入 / Hero 转场，一个总开关回到零动画直出 |
| 📲 **扫码登录** | TV 端扫码快速登录，凭据仅存本地 |
| 🔒 **隐私优先** | 无埋点跟踪，仅与 B 站 API 通信，不收集不上传任何用户数据 |
| 📱 **超长世代兼容** | 横跨 Android 6.0 (API 23) 至 Android 15 (API 35) |

---

## 📖 简介

B视机（BTelly）是一个**非官方**的 Bilibili Android TV / 车机客户端，使用 Kotlin 编写，
MVVM + Koin 架构，青碧深色自有设计语言。专为电视遥控器与车机操作场景设计：
大焦点、大间距、纯遥控器可达，覆盖首页浏览、视频播放、弹幕互动到追剧追番的完整链路。

> **⚠️ 声明：** 本软件及源码仅供学习交流使用，严禁用于商业用途。与哔哩哔哩（Bilibili）无关。

### 🛠️ 技术栈 / Tech Stack

- **Kotlin 2.1.0** · MVVM + Koin 依赖注入
- **Coroutines + Flow + LiveData** 异步
- **Retrofit + OkHttp + Gson** 网络层
- **Media3 (ExoPlayer) / IjkPlayer** 双播放内核（CCTV 走 WebView）
- **弹幕引擎**（Protobuf 协议解析）
- **DataStore Preferences** 数据存储
- **AndroidX** UI 组件
- **minSdk 23 (Android 6.0)** / **targetSdk 35 (Android 15)**

## 📷 APP 截图

首页（推荐 / 热门 / 排行榜 / 番剧 / 影视）
<img width="960" height="540" alt="home" src="screenshots/home.png" />

播放 & 弹幕
<img width="960" height="540" alt="player" src="screenshots/player.png" />

视频详情
<img width="960" height="540" alt="detail" src="screenshots/detail.png" />

关于本机 & 检查更新
<img width="960" height="540" alt="about" src="screenshots/about.png" />

## 🆕 v4.0.10 — 紧急净化直播源：彻底移除广告污染野源与修复央视 403

> ### 🧹 零野源广告污染 · 100% 官方央视 + 纯净 HTTPS 国际公开台
> - **彻底下线污染聚合源**：移除易被植入广告循环的第三方裸 IP 抓取源并自动清除旧缓存；解析器严格拒绝裸 IP 与第三方 PHP 代理源，仅保留 `iptv-org/iptv` 官方广播机构 HTTPS 公开台（国际新闻 / 国际纪实体育 / 国际音乐）。
> - **修复央视官方 403 误回退**：彻底取消央视流回退到第三方野源的逻辑，为原生 ExoPlayer 补齐 `Cookie` 与完整请求头；若个别节点仍触发 403，则自动切至**系统原生 WebView**（不走 X5 内核）播放纯净官方央视流。

## 🆕 v4.0.9 — iptv-org 全球高人气精选台、免费原生内嵌字幕与一键刷新

> ### 🌍 精选全球 1080p 公开台 · 零开销原生内嵌字幕（CC / WebVTT）
> - **精选全球免费公开台**：基于 `iptv-org/iptv` 动态拉取并自动剔除 `[Geo-blocked]` / `[Not 24/7]`，新增 **国际新闻**（NHK World / Al Jazeera / DW / France 24 / Euronews / Sky News / ABC News / CNA / Arirang / CGTN）、**国际纪实体育**（CGTN Documentary / FIFA+ / NASA / Red Bull TV）与 **国际音乐**（Clubbing TV / Classica / Deluxe Music 等），并补充港澳台公开源。
> - **免费原生内嵌字幕**：启用 Media3 原生 CEA-608/708 与 WebVTT 字幕轨并配置影院大屏样式，零 API 费用、零硬件负担；按 `MENU` 键即可一键开关「字幕：开/关」或点击「刷新公开源」立即同步最新频道表。

## 🆕 v4.0.8 — CCTV 原生硬解与免费公开 IPTV 源正式发布版（更新对齐）

> ### 🔄 在线更新版本号递增 · 原生硬解秒开 + 公开免费直播源
> - **版本号递增至 `v4.0.8`（`versionCode = 109`）**：确保 `v4.0.7` 及更早版本可通过应用内「设置 → 关于本机 → 检查更新」直接探测并在线升级。
> - **CCTV 直播原生硬解重构**：1×1 轻量无头系统 WebView 绕开 X5 TBS 瞬时捕获央视官方 `.m3u8` 流地址，交由原生 **Media3 ExoPlayer 硬件解码**，彻底根治无限转圈；同步整合 `Guovin/iptv-api`、`IPTV-CN`、`iptv-org` 公开免费 IPTV 源，支持多线路自动容灾与 `MENU` 手动切线。

## 🆕 v4.0.7 — CCTV 直播原生硬解重构与免费公开 IPTV 源整合

> ### 📺 告别网页 X5 假死转圈 · 原生硬解秒开 + 卫视/地方/港澳公开源
> - **CCTV 直播彻底根治无限加载**：改用 1×1 轻量无头系统 WebView（完全绕开 X5 TBS）瞬时捕获央视官方 `.m3u8` 地址后立即停掉 WebView，交由原生 **Media3 ExoPlayer 硬件解码** 播放，彻底解决 X5 渲染线程假死与 MSE 缓冲空洞导致的无限转圈。
> - **新增免费公开 IPTV 直播源**：后台异步聚合开源公益 M3U 公开源（`Guovin/iptv-api`、`IPTV-CN`、`iptv-org`，带 6 小时本地缓存与镜像回退），在「央视官方」之外新增 **卫视频道 / 港澳频道 / 地方频道 / 公开频道 / 央视备用源** 分组。
> - **多线路自动容灾与切线**：同名频道自动聚合多条备用线路，遇失效或缓冲超时自动切换下一条；按 `MENU` 键支持央视画质切换与公开源手动切线。

## 🆕 v4.0.6 — 焕新自适应品牌图标、16:9 电视横幅与内置 6 款图标自由切换

> ### 🖼️ 告别通用播放器图标，适配方形与圆形电视桌面
> - **默认主标升级为「霓虹折带 B」**：采用黑曜石底色 + 青蓝×樱粉折叠丝带几何 `B` 徽标与播放三角负空间，严格按 Android 自适应图标安全区（`108dp` / `66%`）排版，方形、圆角方形与圆形桌面均不裁边。
> - **独立 16:9 Android TV 横幅（Banner）**：新增专属 `640×360` 影院横幅（`B视机 / BTELLY`），解决此前复用方形图标导致的电视桌面拉伸问题。
> - **内置 6 款应用图标自由切换**：在「设置 → 界面 → 应用图标」提供 2×3 遥控器可视化网格（**霓虹折带 B**、**极光液态 B**、**暗夜钛金 B**、**极光玻璃块**、**钛金小电视**、**液态水晶电视**），每款均配齐自适应图标与 16:9 横幅，开屏页与顶栏左上角品牌徽标即时同步。

## 🆕 v4.0.5 — 直播实时关注刷新、严判开播状态与纯净分类管线

> ### 📡 解决「已关播仍显示直播中」，清洗非观影商业分区
> - **实时关注并行刷新**：点击「推荐」刷新时并行直连实时关注接口覆盖服务端滞后缓存，并在主动刷新时绕过 1.5s 请求合并防抖窗口。
> - **严格区分开播 / 未开播**：新增 `LiveCategoryFilter` 统一按 `liveStatus == 1` 判定正在直播，已关播（`0`）与轮播中（`2`）自动归入「暂未开播」，不再错误滞留直播队列。
> - **纯净直播分区管线**：自动剔除「购物 / 互动玩法 / 带货 / 抽奖」等非观影商业分区与失效空区，并同步修复视频分区栏横向移动光标可见性。

## 🆕 v4.0.4 — 找回直播推荐页「我的关注」入口

> ### ❤️ 关注主播不再被误过滤
> - 豁免直播推荐页「我的关注」模块不受通用推荐内容过滤器误拦截，并在当前无关注主播开播时保留模块标题与入口，随时可直达全量关注主播列表。

## 🆕 v4.0.3 — 修复直播分类栏遥控器移动光标不可见

> ### 🎯 高对比实心高亮与白色外描边
> - 修复动态加载的直播分类标签在移动焦点但未确认切换时光标几乎不可见的问题：聚焦态切换为高对比实心胶囊 + `2dp` 纯白外描边 + 自动反色文字，并收紧顶栏右侧留白。

## 🆕 v4.0.2 — 直播间清晰度菜单修复、弱板过载降级与首页去横幅

> ### ⚡ 直播流畅度与大屏操控专项修复
> - **修复直播间无法调清晰度**：修复 `MENU` 键误弹出点播设置面板的问题，补齐底栏与 `MENU` 键双入口直播清晰度切换，并修复播放器 OSD 图标聚焦文案提示。
> - **弱板 VPU 过载自动降蓝光**：当硬件解码器在原画（`qn >= 10000`）码率下出现持续过载卡顿时，自动降级至蓝光档位保流畅。
> - **移除首页巨型聚焦横幅**：回收大屏首屏空间，打开即见完整视频推荐网格。

## 🆕 v4.0.1 — 视频详情页 8×8 封面氛围光与大屏操作区精修

> ### 🌌 零模糊动态环境光 · 去手机化布局
> - **零 GPU 模糊封面氛围光**：新增 `AmbientColorExtractor` 8×8 采样提取封面主色，实时生成径向氛围渐变背景，低算力电视盒同样满帧。
> - **TV 模式隐藏手机返回箭头**（车机模式保留），分离圆形操作坞与右对齐标签胶囊，弱化次要按钮视觉噪音。

## 🆕 v4.0.0 — 全站影院级 UI 换代（Cinema Edition）

> ### 🎬 从导航、卡片、播放器到三栏设置页的全面重构
> - **顶部悬浮玻璃胶囊导航**：告别传统侧边栏，释放 100% 水平屏幕宽度；采用「左品牌徽标 + 中央悬浮胶囊导航 + 右侧圆形工具组（搜索/设置/头像）」三段式布局。
> - **黑曜石深色视觉体系**：7 套主题全面令牌化，14dp 影院大封面卡片、外青内白双层发光焦点环、22dp 统一毛玻璃弹窗。
> - **影院播放器 OSD 与三栏设置页**：进度条聚焦平滑加粗（`3dp → 6dp`）、柔和半透明时钟胶囊、聚焦文案浮现；设置页升级三栏布局，右侧常驻实时说明与硬件/弹幕引擎状态卡。

## 🆕 v3.4.0 / v3.3.x — 硬件分级兼容、OpenGL 图集弹幕与独立正式签名

> ### 🛡️ 跨芯片平台稳定运行 · 50 年独立签名
> - 内置芯片平台分级识别、三态「硬件兼容模式」与三态「OpenGL ES 2.0 图集弹幕加速」，兼顾宽总线流畅度与窄总线硬解稳定。
> - 自 `v3.3.0` 起启用全新 50 年独立正式签名密钥（`btelly_qaqmin`）；同步优化直播断流分级容灾（切线路 → 切内核 → 重建重连）。

## 🆕 v3.1.0 — 直播「我的关注」全新改版

> ### 🏆 全量关注主播 · 开播状态一目了然
> 直播页「我的关注」分区标题按 OK 进入关注列表页：**分页展示全部已关注主播**，
> 不再受首页模块少量预览的限制；分组展示——「正在直播」回车直接进直播间，
> 「未开播」回车进 TA 的个人空间；顶部汇总条实时显示「正在直播 N · 未开播 M」；
> 顺带修复首页关注模块的房间点击；修复关注卡片热度显示为 0（改用接口预格式化的热度文本，未开播卡片隐藏徽章）。

## 🆕 v3.0.9 — 全站排行榜 + 播放器评论入口

> ### 🏆 排行榜 tab + 播放器内评论
> 首页新增「排行榜」tab（推荐/热门/排行榜/番剧/影视五档）；
> 播放器「更多操作」面板新增评论入口，评论区直接覆在播放器上、BACK 返回播放不中断
> （顺手修复了评论区容器缺失导致的一处崩溃）；更新检测升级为双通道。

## 🆕 v3.0.8 — Hero 转场：封面飛进详情页

> ### 🖼️ 点卡片，封面自己飞过去
> 点视频卡片进详情页，封面从卡片原位飞到头图位置（300ms 减速插值、圆角随飞行过渡），
> 按返回再飞回卡片；详情内点相关视频同样接力。覆盖首页/动态/搜索/收藏/历史全部卡片入口；
> 详情数据慢或接口失败时等待 2.5s 自动撤下，不卡页面；随「Min化」总开关门控。

## 🆕 v3.0.7 / v3.0.6 — Min化 动效全面铺开

> ### 🎞️ 列表浮入 + 对话框弹簧
> 首页/直播等列表首次进场 stagger 浮入（子项 12% 递延迟、上移 14% + 渐显）；
> 全部 16 处对话框弹簧呈现（0.92 倍放大回弹 + 渐显）、首页/直播切页淡入——
> 均随「Min化」总开关门控：关闭时零动画直出。

## 🆕 v3.0.5 — Min化 动画总开关

> ### 🎛️ 一个开关，两种性格
> 设置 → 界面新增「Min化」总开关（默认开）：关闭后全站动效零动画直出，
> 等价于系统「减少动态效果」，对低性能设备与敏感用户友好。

## 🆕 v3.0.4 — 焦点弹簧：遥控器也有"Apple 味"

> ### 🍏 动效基座落地
> 视频卡片、tab chip、导航轨、设置行聚焦时轻微放大回弹并抬升层级，
> 失焦减速回落——UiMotion / UiFocusMotion 中央令牌统一驱动。

## 🆕 v2.1.0 — 更名 B视机 · 双播放内核纪元

> ### 🔀 ExoPlayer / IjkPlayer 自由切换
> 新增「播放器内核」设置：IjkPlayer 支持视频与直播播放（DASH 双轨本地 MPD 合流、
> 直播直连 FLV/HLS），内核 .so 随包分发全 ABI；为 Media3 Player 门面实现，
> 弹幕/进度/控制既有链路零适配。青少年模式改为设置内直接开关，即点即用。
>
> ### 🏷️ 品牌统一
> 界面、图标、代码包名与仓库命名统一为 B视机（BTelly），安装标识切换为 com.btelly。

## 💡 使用贴士 / Pro Tips

| 场景 | 建议 |
|------|------|
| 🕹️ **纯遥控器操作** | OK 播放/确认，BACK 逐级返回；视频卡片长按可唤起快捷菜单 |
| 💬 **看评论** | 播放中 → 更多操作 → 评论；按 BACK 返回播放器，播放不中断 |
| ✈️ **空降助手** | 播放器进度条自动标记可跳过片段，跟随设置开关 |
| 👶 **青少年模式** | 设置 → 青少年模式，即点即用，拦截不适内容 |
| 🔄 **检查更新** | 设置 → 关于本机 → 检查更新（GitHub / Codeberg 双通道，取最新版） |
| 🐛 **排障辅助** | 关于页查看日志 → 复制，提交 issue 时附上日志，事半功倍 |

## 💬 反馈与贡献 / Feedback and Contribution

🐛 发现 Bug？💡 有好想法？欢迎通过 GitHub Issues 提交：

<p align="center">
    <a href="https://github.com/qaqmin/btelly/issues">
        <img alt="GitHub Issues" src="https://img.shields.io/github/issues/qaqmin/btelly?style=flat&color=red&label=%F0%9F%90%9B%20Bug%20%2F%20Feature">
    </a>
</p>

> 提交时请携带**应用日志**（关于页 → 查看日志 → 复制），越详细修复越快。

## 👨‍💻 原作者 / Original Author

本项目由 **[QAQMin (min09577)](https://github.com/qaqmin)** 开发并维护，
2026-09 更名为 B视机（BTelly）。

> 🙏 **绝大部分页面和操作逻辑参考自 [BBLL](https://github.com/xiaye13579/BBLL)**，
> 部分关键功能参考 PiliPlus / BiliPai / Blbl，B 站 API 行为参考
> [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect)。
> 对上述开源项目表示由衷感谢。

## 🔗 友情链接

+ [SocialSisterYi/bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect) - B 站 API 收集整理
+ [xiaye13579/BBLL](https://github.com/xiaye13579/BBLL) - 页面与操作逻辑的主要参考实现
+ [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus) / [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai) / [cat3399/blbl](https://github.com/cat3399/blbl) - 部分关键功能参考

---

## 📋 版本迭代记录 / Version History

| 版本 / Version | 日期 / Date | 说明 / Description |
|---|---|---|
| v4.0.10 | 2026-12-05 | 🧹 **紧急净化直播源** — 彻底移除广告污染野源与旧缓存 · 修复央视 403 补齐 Cookie/系统 WebView 纯净回退 · 仅保留官方 HTTPS 公开台 |
| v4.0.9 | 2026-12-05 | 🌍 **iptv-org 全球精选台 + 免费原生字幕** — 国际新闻/纪实体育/音乐高清公开台 · Media3 原生内嵌字幕开关 · MENU 一键刷新公开源 |
| v4.0.8 | 2026-12-04 | 🔄 **CCTV 原生硬解与公开 IPTV 源正式版** — 版本号递增对齐在线更新 · 含 Media3 原生硬解央视与公开免费 M3U 多线路容灾 |
| v4.0.7 | 2026-12-04 | 📺 **CCTV 原生硬解 + 公开免费 IPTV 源** — 绕开 X5 彻底根治无限加载 · Media3 原生硬解 · 内置卫视/港澳/地方公开 M3U 源与多线路自动容灾 |
| v4.0.6 | 2026-12-04 | 🖼️ **焕新品牌图标与多图标切换** — 默认「霓虹折带 B」自适应图标 + 专属 16:9 电视横幅 · 设置内置 6 款图标自由切换 · 开屏与顶栏徽标即时同步 |
| v4.0.5 | 2026-12-04 | 📡 **直播实时关注与纯净分类管线** — 并行直连刷新覆盖滞后缓存 · 严判开播/未开播 · 过滤购物/互动玩法分区 · 修视频分区光标 |
| v4.0.4 | 2026-12-04 | ❤️ **找回直播「我的关注」** — 豁免推荐内容过滤器误拦截 · 保留 0 开播时模块入口 |
| v4.0.3 | 2026-12-04 | 🎯 **修复直播分类栏移动光标** — 高对比实心胶囊 + 2dp 白边反色 · 收紧顶栏右留白 |
| v4.0.2 | 2026-12-04 | ⚡ **直播清晰度与流畅度专项** — 修 MENU 键错弹点播菜单 · 修 OSD 文案提示 · 弱板原画过载自动降蓝光 · 移除首页横幅 |
| v4.0.1 | 2026-12-04 | 🌌 **详情页 8×8 封面氛围光** — 零模糊动态环境光 · TV 模式隐藏返回箭头 · 操作坞与标签分层精修 |
| v4.0.0 | 2026-12-04 | 🎬 **全站影院级 UI 换代** — 顶部悬浮玻璃胶囊导航 · 7 套黑曜石/浅色皮肤 · 影院播放器 OSD · 三栏实时设置页 |
| v3.4.0 | 2026-12-03 | ⚡ **OpenGL ES 2.0 图集弹幕 + 硬件分级兼容** — 三态硬件兼容与弹幕加速 · 窄总线自动保护 |
| v3.3.1 | 2026-12-03 | 🩺 **直播容灾与播放器稳定性修复** — 断流分级恢复优化 |
| v3.3.0 | 2026-12-03 | 🔑 **启用 50 年独立正式签名 (`btelly_qaqmin`)** — 与历史版本隔离，此后永久覆盖安装 |
| v3.1.0 | 2026-10-11 | 🏆 **直播「我的关注」改版** — 全量关注主播分页列表 · 开播/未开播分组 · 未开播跳个人空间 · 修关注模块点击与卡片热度显示 |
| v3.0.9 | 2026-10-05 | 🗨️ **播放器内评论 + 全站排行榜 tab** · 更新检测双通道 · 修评论区容器崩溃 |
| v3.0.8 | 2026-09-26 | 🖼️ **Hero 转场** — 封面飛进详情页 · 全部卡片入口覆盖 · 返回飞回原位 |
| v3.0.7 | 2026-09-26 | 🎞️ **列表 stagger 浮入** — 首页/直播首次进场递延上移渐显 |
| v3.0.6 | 2026-09-26 | 🪀 **对话框弹簧呈现** — 16 处接入 · 首页/直播切页淡入 |
| v3.0.5 | 2026-09-25 | 🎛️ **Min化 动效总开关** — 一键回到零动画直出 |
| v3.0.4 | 2026-09-25 | 🍏 **焦点弹簧** — 卡片/tab/导航轨聚焦回弹 · UiMotion 令牌基座 |
| v3.0.3 | 2026-09-25 | 🚗 **车机间距铺开收官** — 对话框 + 详情页头部接入 · 电视模式零变化 |
| v3.0.2 | 2026-09-25 | 📺 **直播间令牌化收尾** — 房间卡片/列表背景/空态文案统一主题 |
| v3.0.1 | 2026-09-25 | 🩺 **直播音画同步专项** — HEVC 路 14 分钟真机遥测无漂移 |
| v3.0.0 | 2026-09-25 | 🎨 **图标体系整体重画 56 个** · 车机模式全屏铺开 · 收藏夹/用户空间改版 · 旧色令牌清零 |
| v2.1.0 | 2026-09-25 | 🏷️ **更名 B视机 (BTelly)** — 包名切换 com.btelly · **双播放内核** · 青少年模式开关 · 欢迎页/设置改版 |
| v2.0.4 | 2026-09-18 | 🐛 **弹幕滚动速度修复** · 个人空间页重做 · 用户信息弹窗官网风 |
| v2.0.3 | 2026-09-10 | 🔤 **UI 文字大小五档** · **视频卡片大小四档** · 首页转圈修复 |
| v2.0.2 | 2026-09-10 | 🐛 搜索串台/焦点丢失修复 · 弹幕字号上限 100 · 超宽屏每排 8 卡 |
| v2.0.1 | 2026-09-10 | 🎫 **试看提示明确化** · 试看结束停止连播 · 若干加载修复 |
| v2.0.0 | 2026-09-09 | 📦 **包名变更版本**（需卸载旧版重装）· 返回键焦点异常修复 |
| [▶ 完整日志](CHANGELOG.md) | | 更早版本（v1.2.0 ~ v1.6.x，2025-04 ~ 2026-09）见 CHANGELOG.md |

---

## 🛠️ 构建说明 / Build Instructions

### 环境要求 / Prerequisites

- **JDK 17+**
- **Android SDK**（compileSdk 35）
- Android Studio（推荐）

### 构建命令 / Build Commands

```bash
# Debug 构建 / Debug Build
./gradlew assembleDebug

# Release 构建 / Release Build
./gradlew assembleRelease
```

构建产物位于 `app/build/outputs/apk/` 目录，产物名格式为 `BTelly-v<版本号>-<buildType>.apk`。

### 签名说明 / Signing

Release 签名由 **Mac 远程构建机**统一管理（一项目一把密钥，仅生成一次，永不重建），
keystore 三件套**不在本仓库内**。本地自行构建 Release 请自备签名配置：

```properties
# keystore.properties（勿提交到版本控制系统 / Do NOT commit）
storeFile=your_keystore_file.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

> ⚠️ **注意 / Note:** 请勿将 `keystore.properties` 与任何 `.jks` 文件提交到版本控制系统。

---

## ⚠️ 免责声明 / Disclaimer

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
    <sub>维护者 / Maintainer: <a href="https://github.com/qaqmin">qaqmin</a>（原 min09577） · Codeberg 镜像：<a href="https://codeberg.org/min09577/btelly">min09577/btelly</a> · 源码仅供学习交流</sub>
</p>
