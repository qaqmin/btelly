<div align="center">

[English](README.md) · **简体中文** · [日本語](README.ja-JP.md) · [한국어](README.ko-KR.md)

<br/>

# B视机 · BTelly

### 为大屏与车机而生的次世代 Bilibili 影院级客户端

*Apple TV 影院黑曜石视觉 · 顶部悬浮玻璃导航 · Media3 & IjkPlayer 双内核 · OpenGL ES 2.0 图集弹幕 · 零广告零追踪*

<br/>

[![Latest Release](https://img.shields.io/github/v/release/qaqmin/btelly?style=for-the-badge&logo=github&color=00C2A8&label=Release)](https://github.com/qaqmin/btelly/releases/latest)
[![Codeberg Mirror](https://img.shields.io/badge/Codeberg-Mirror-2185D0?style=for-the-badge&logo=codeberg)](https://codeberg.org/min09577/btelly/releases)
[![Android API](https://img.shields.io/badge/Android-6.0%20~%2015%20(API%2023--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/qaqmin/btelly/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Issues](https://img.shields.io/github/issues/qaqmin/btelly?style=for-the-badge&color=F2555A&label=Issues)](https://github.com/qaqmin/btelly/issues)

<br/>

[**⬇️ 下载最新版 (GitHub)**](https://github.com/qaqmin/btelly/releases/latest) &nbsp;·&nbsp;
[**🪞 备用镜像 (Codeberg)**](https://codeberg.org/min09577/btelly/releases) &nbsp;·&nbsp;
[**📜 完整更新日志**](CHANGELOG.md) &nbsp;·&nbsp;
[**🐛 反馈与建议**](https://github.com/qaqmin/btelly/issues)

</div>

---

## 🎬 v4.0 影院沉浸焕新版（Cinema Edition）

`v4.0` 系列是 **B视机（BTelly）** 自诞生以来最大规模的一次视觉与体验换代——从底层色彩令牌、主导航结构、视频/直播卡片、详情页氛围光、播放器 OSD 到三栏式设置页与全站弹窗，全部按 **Apple TV / 现代影院大屏** 设计语言彻底重塑，并针对电视遥控器与车载触控双形态完成了全链路打磨。

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🧭 顶部悬浮玻璃胶囊导航</h3>
      彻底告别传统侧边栏，释放 <b>100% 水平屏幕宽度</b>。顶部采用「左品牌徽标 + 中央悬浮玻璃胶囊主导航 + 右侧圆形工具组（搜索 / 设置 / 头像）」三段式布局；聚焦态自动点亮实心主题胶囊与高对比反色文字，任意页面按「上」直达顶栏、顶栏按「下」无缝落入内容区。
    </td>
    <td width="50%" valign="top">
      <h3>🌌 零模糊动态封面氛围光</h3>
      视频详情页接入 <b>8×8 封面主色提取引擎</b>，实时生成与封面呼应的径向氛围渐变光，深色皮肤柔和沉静、浅色皮肤自动转为粉彩晕染；全程纯矢量渐变渲染，<b>零 GPU 高斯模糊开销</b>，入门级电视盒子同样满帧丝滑。
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>⚡ 硬件分级 + OpenGL 图集弹幕</h3>
      内置芯片平台识别与三态「硬件兼容模式」+ 三态「OpenGL 弹幕加速」：主流宽总线盒子/车机启用 <b>OpenGL ES 2.0 纹理图集单次批处理绘制</b>大幅降低 RenderThread 负载；弱板与窄总线设备自动切换优化版双层 Canvas 与原画过载自动保护，兼顾高帧流畅与硬解带宽。
    </td>
    <td width="50%" valign="top">
      <h3>📡 直播实时关注与纯净分类管线</h3>
      点「推荐」刷新时并行拉取实时关注接口并覆盖服务端滞后缓存，严格区分「正在直播」与「未开播 / 轮播中」；自动清洗「购物 / 互动玩法 / 带货」等非观影商业分区与失效空区，还你一块纯粹、高对比、遥控器盲操零迷路的大屏直播体验。
    </td>
  </tr>
</table>

---

## 📌 重要公告与升级指引

> - 🔑 **v3.3.0+ 正式签名切换提示**：自 `v3.3.0` 起启用全新独立正式签名密钥（`btelly_qaqmin`）。**从 `v3.2.0` 及更早版本升级时，需先卸载旧版再安装一次；`v3.3.0` 及之后的全部版本（含 `v4.0.6`）均可直接覆盖安装，保留登录态与设置。**
> - 🔄 **双通道热检更新**：应用内「设置 → 关于本机 → 检查更新」同时检测 **GitHub** 与 **Codeberg** 双通道，自动拉取最新正式版本。
> - 📌 **仓库迁移说明（2026-10-10）**：原维护账号因不可抗力封停后，项目已整体迁移至 **[qaqmin/btelly](https://github.com/qaqmin/btelly)**，Codeberg 镜像（[min09577/btelly](https://codeberg.org/min09577/btelly)）长期同步。
> - ⚠️ **免责声明**：本软件及源码仅供学习交流使用，严禁用于任何商业用途，与哔哩哔哩（Bilibili）官方无任何关联。

---

## ✨ 核心特性矩阵

| 维度 | 能力与体验亮点 |
|---|---|
| 🎨 **影院视觉体系** | 7 套主题皮肤（5 套黑曜石深色族 + 2 套通透浅色族）全量令牌化；14dp 圆角大封面、外青内白双层发光焦点环、22dp 统一玻璃模态弹窗 |
| 📺 **电视 / 车机双形态** | TV 模式隐藏手机风格返回箭头、专为 3 米客厅遥控器优化焦点路径；设置内一键切换**车机模式**，文字与触控热区统一放大约 25% |
| 🔀 **双播放内核与容灾** | 内置 **Media3 (ExoPlayer)** 与 **IjkPlayer**（全 ABI 随包分发，无需外挂），支持直播断流/假死分级容灾（自动切 CDN 线路 → 跨内核降级 → 重建重连） |
| 💬 **双路径弹幕引擎** | 自研 Protobuf 弹幕解析 + 人物防挡蒙版 + 位图池复用 + 物理内存自适应预算；OpenGL ES 2.0 纹理图集与优化版 Canvas 随硬件自动适配 |
| 🎛️ **影院播放器 OSD** | 底部渐隐暗角控制栏、聚焦图标上方浮现玻璃文案提示、进度条聚焦平滑加粗（`3dp → 6dp`）、柔和半透明时钟胶囊防遮挡水印与弹幕 |
| 📡 **纯粹直播 & 央视台** | 直播实时关注刷新、MENU 键 / 底栏双入口切换清晰度、弱板原画过载自动切蓝光、纯净直播分类过滤；内置央视 1–17 套遥控上下切台 |
| ⚙️ **三栏实时设置页** | 左侧分类、中间卡片设置行、右侧 TV 实时说明与运行引擎状态卡（实时展示硬件分级、弹幕渲染引擎与当前选项详解） |
| ✈️ **观影增强套件** | **空降助手（SponsorBlock）** 自动跳过恰饭/片头/片尾、播放器内悬浮评论不中断画面、互动视频分支选择、抖音模式上下滑流、一键三连 |
| 🔒 **隐私与世代兼容** | 扫码登录凭据仅存本地、无埋点无广告、支持青少年内容过滤；横跨 **Android 6.0 (API 23) → Android 15 (API 35)** 全世代设备 |

---

## 🕹️ 遥控器与快捷操作指南

| 场景 | 遥控器操作 |
|---|---|
| **全局导航** | 任意页面二级分类按 `↑` 直达顶部悬浮胶囊栏；顶栏按 `↓` 进入内容区；`BACK` 逐级返回 |
| **卡片快捷菜单** | 聚焦视频卡片后**长按 `OK`** 唤起玻璃操作菜单（稍后再看 / 进详情 / 进 UP 空间 / 收藏 / 屏蔽） |
| **详情页一键三连** | 聚焦点赞按钮**长按 `OK`** 触发一键三连动效；点击头图直接起播 |
| **点播播放器** | `OK` 呼出控制栏；`MENU` 打开画质/编码/音轨/倍速/弹幕设置；「更多操作 → 评论」边看边逛评论区 |
| **直播播放器** | `MENU` 键或底栏画质图标一键切换清晰度；支持手动切 CDN 线路、画面镜像、开关弹幕与刷新流 |
| **快速刷新** | 再次点击当前已选中的「推荐」或分类标签，立即强制刷新最新内容与实时开播状态 |

---

## 🆕 v4.0 系列版本演进史（v4.0.0 → v4.0.5）

### `v4.0.5`（2026-12-04）— 直播实时关注刷新管线与分类纯净清洗
- **实时关注状态强制覆盖**：进入直播推荐页或点击「推荐」刷新时，旁路本地缓存合并窗口，并行拉取实时关注接口并强制覆盖推荐流中服务端缓存滞后的「我的关注」模块。
- **严格区分开播与关播/轮播**：推荐页与「我的关注」详情页统一仅将 `liveStatus == 1` 视为正在直播，主播下播（`0`）或切入自动轮播（`2`）后点「推荐」即刻移出开播栏并归入未开播队列。
- **直播分类纯净清洗**：新增 `LiveCategoryFilter` 管线，彻底过滤「购物 / 互动玩法 / 带货」等非观影商业分区及空子分区，仅保留纯粹的直播分类；同步补齐视频分区页的移动光标高亮。

### `v4.0.4`（2026-12-04）— 直播推荐页「我的关注」恢复与防误过滤
- **解除误过滤**：修正青少年内容过滤误拦截用户主动关注的「我的关注」主播列表导致整栏消失的问题，与「我的关注」详情页保持完全一致。
- **保底入口**：当关注的主播暂未开播时，推荐页顶部仍保留「我的关注（暂无开播） ▸」，按确认键可直达全部关注主播页。

### `v4.0.3`（2026-12-04）— 直播动态分类高亮光标与顶栏精调
- **高对比移动光标**：修复直播页异步加载动态分区后，遥控器移动光标悬停但未确认切换时几乎不可见的问题；聚焦态升级为实心主题胶囊 + `2dp` 亮白描边 + 自动反色文字，与已选中的空心描边胶囊一目了然。
- **顶栏边缘适配**：收紧顶部导航栏左右安全边距与右侧圆形工具按钮尺寸，避免高 DPI / 过扫描电视上右侧按钮贴边裁切。

### `v4.0.2`（2026-12-04）— 直播清晰度双入口、弱板过载保护与满屏首页
- **直播清晰度修复**：修复直播间按遥控器 `MENU` 键误弹点播空设置面板的问题，支持 `MENU` 键与底栏画质图标双入口调节直播清晰度；修正底部控制图标的聚焦文案浮层，切换画质强制重载新流并给出明确提示。
- **弱板原画过载自动降档**：在弱板兼容模式下监测硬解连续严重丢帧，当极高码率原画超出芯片物理硬解上限时自动降档至蓝光保障流畅观影（随时可手动切回）。
- **首页满屏网格**：移除实验性顶部大横幅，将 100% 垂直视野还给视频卡片网格。

### `v4.0.1`（2026-12-04）— 详情页氛围光重塑与交互分层
- **封面径向氛围光**：新增 8×8 封面主色提取与零模糊径向渐变层，兼容全部 7 套深浅皮肤且零 GPU 模糊开销。
- **TV 极简化与按钮降噪**：电视模式自动隐藏详情页左上角手机风格返回箭头（车机触控模式保留）；将「+ 关注 / 简介详情 / 正序」降噪为低饱和玻璃次级胶囊，互动主按钮区与右侧标签区彻底双列分层。

### `v4.0.0`（2026-12-04）— 影院沉浸焕新版全站架构落地
- **Apple TV 风格顶部悬浮导航**：全面替代旧左侧导航轨，释放 100% 水平屏幕空间。
- **黑曜石影院视觉底座**：深化 5 套深色皮肤至黑曜石层级，全站视频/直播卡片统一升级为 14dp 大圆角与发光双环焦点框，全站弹窗升级为 22dp 统一玻璃面板。
- **影院播放器 OSD 与三栏设置页**：播放器新增底部深邃暗角、聚焦图标提示胶囊、进度条聚焦加粗与半透明时钟胶囊；设置页升级为三栏布局并在右侧新增实时选项说明与运行引擎状态卡。

---

## 📷 界面预览

| 首页推荐与影院卡片 | 播放器与弹幕引擎 |
| :---: | :---: |
| <img src="screenshots/home.png" alt="Home" width="460"/> | <img src="screenshots/player.png" alt="Player" width="460"/> |

| 视频详情页 | 关于本机与双通道更新 |
| :---: | :---: |
| <img src="screenshots/detail.png" alt="Detail" width="460"/> | <img src="screenshots/about.png" alt="About" width="460"/> |

---

## 🏗️ 技术架构一览

```text
Kotlin 2.1.0 · MVVM + Koin DI · Coroutines / Flow · ViewBinding · DataStore Preferences
├── Playback Engine   │ Media3 (ExoPlayer) + IjkPlayer (全 ABI) · 零拷贝 FLV HEVC 解复用 · 硬件分级路由
├── Danmaku Pipeline  │ 自研 Protobuf 解析 · OpenGL ES 2.0 纹理图集批处理 / 优化版双层 Canvas 自动切换
├── Live Pipeline     │ 实时关注覆盖刷新 · 分级 CDN 切线与跨核容灾 · 纯净直播分类过滤 · 弱板过载降档
└── Cinema UI System  │ 7 套深浅主题令牌 · 顶部悬浮玻璃导航 · 8×8 零模糊氛围光 · TV/车机双形态自适应
```

---

## 📋 完整版本演进速览

| 版本 | 日期 | 核心演进 |
|---|---|---|
| **v4.0.5** | 2026-12-04 | 📡 **直播实时关注刷新覆盖 + 严格区分开播/轮播 + 纯净直播分类过滤（剔除购物/互动玩法）** |
| **v4.0.4** | 2026-12-04 | 🔧 **解除直播推荐页「我的关注」误过滤 + 空开播保底入口** |
| **v4.0.3** | 2026-12-04 | ✨ **修复直播动态分类高对比移动光标 + 顶栏右侧安全边距精调** |
| **v4.0.2** | 2026-12-04 | 📺 **直播清晰度 MENU 双入口修复 + 弱板原画过载自动降档 + 首页满屏网格** |
| **v4.0.1** | 2026-12-04 | 🌌 **详情页 8×8 零模糊氛围光 + TV 隐藏返回箭头 + 按钮降噪双列分层** |
| **v4.0.0** | 2026-12-04 | 🎬 **影院沉浸焕新版全站落地：顶部悬浮玻璃导航 + 黑曜石卡片 + 影院 OSD + 三栏设置页** |
| **v3.4.0** | 2026-12-03 | ⚡ **OpenGL ES 2.0 纹理图集弹幕引擎 + 三态「OpenGL 弹幕加速」开关 + Canvas 整像素优化** |
| **v3.3.1** | 2026-12-03 | 🚀 **零拷贝 FLV HEVC 解复用重写 + 弱板硬解关键帧缓冲优化 + 小内存弹幕预算自适应** |
| **v3.3.0** | 2026-12-03 | 🛡️ **硬件兼容模式三态开关 + 直播分级容灾跨核降级 + 双层焦点环 + 启用新正式签名** |
| **v3.2.0** | 2026-10-20 | 📡 直播全部分区全量页 · 移除弹幕发送 · 弹幕快照发布顺序与日志门控优化 |
| **v3.1.1** | 2026-10-20 | ⚡ 弹幕位图池复用修复 · 突发密集弹幕即时降档 |
| **v3.1.0** | 2026-10-11 | 🏆 直播「我的关注」分页全量改版 · 开播/未开播分组 |
| **v3.0.x** | 2026-09~10 | 🎨 56 枚自绘图标体系 · Hero 封面飞转动效 · Min化 动效总开关 · 播放器内悬浮评论 · 全站排行榜 |
| **v2.1.0** | 2026-09-25 | 🏷️ 更名 B视机（BTelly）· ExoPlayer / IjkPlayer 双播放内核纪元 |
| **[▶ 完整历史](CHANGELOG.md)** | — | 更早版本（`v1.2.0 ~ v2.0.4`）详见 [CHANGELOG.md](CHANGELOG.md) |

---

## ☕ 随缘赞助 (Sponsor)

本项目由维护者在业余时间“用爱发电”持续迭代与真机验收。随着功能不断演进，调试与测试消耗的时间和 API 账单确实不小（笑）。

如果 B视机 刚好提升了你的客厅大屏或车机观影体验，欢迎随缘投喂回血，或者点一颗免费的 **Star ⭐**——这都是项目持续更新的最大动力。

> **Tip:** 为避免高额转账手续费，建议优先通过 **BNB Smart Chain (BEP-20)** 网络转账，感谢支持！

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="320">
</p>

<p align="center"><i>币安收款二维码 · Binance Wallet QR（USDT · BNB Smart Chain / BEP-20）</i></p>

---

## 🛠️ 源码构建说明

### 环境要求
- **JDK 17+**（推荐 JDK 21）
- **Android SDK**（`compileSdk = 35`，`minSdk = 23`）

### 构建与测试命令

```bash
# 运行全量单元测试（230+ 项）
./gradlew testDebugUnitTest

# 构建 Debug APK
./gradlew assembleDebug

# 构建正式签名 Release APK（需提供本地签名配置文件）
./gradlew assembleRelease -PreleasePropsFile=/path/to/keystore.properties
```

签名配置文件（不纳入仓库版本控制）格式：

```properties
keystore.file=/path/to/your_release.jks
keystore.password=***
key.alias=***
key.password=***
```

---

## 🙏 致谢与友情链接

本项目由 **[QAQMin](https://github.com/qaqmin)** 独立维护。开发过程中诸多大屏交互思路与 API 资料参考自以下优秀开源社区，特此致谢：

- [SocialSisterYi/bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect) — 详尽的 B 站接口文档整理
- [xiaye13579/BBLL](https://github.com/xiaye13579/BBLL) — 页面结构与大屏交互逻辑的重要参考
- [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus) · [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai) · [cat3399/blbl](https://github.com/cat3399/blbl) — 部分播放与功能特性灵感来源
