package com.btelly.ui.activity

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.VideoSize
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.recyclerview.widget.LinearLayoutManager
import com.btelly.core.common.ext.toast
import com.btelly.core.common.log.AppLog
import com.btelly.core.ui.base.BaseActivity
import com.btelly.databinding.ActivityMarmotLiveBinding
import com.btelly.feature.marmot.MarmotCloudUpdate
import com.btelly.feature.marmot.CctvSniffFilter
import com.btelly.feature.marmot.MarmotLiveData
import com.btelly.feature.marmot.domain.HzItem
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import com.btelly.feature.marmot.iptv.ChannelHealthFilter
import com.btelly.feature.marmot.iptv.FavoriteChannelStore
import com.btelly.feature.marmot.iptv.IptvSourceRepository
import com.btelly.feature.marmot.platform.LivePlatformRegistry
import com.btelly.core.ui.system.ViewUtils
import com.btelly.feature.marmot.quality.CctvQualityProvider
import com.btelly.feature.marmot.quality.LiveQualityProvider
import com.btelly.feature.marmot.web.WebEngine
import com.btelly.ui.adapter.QualityAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * v4.0.7 TV 直播主界面 — 全原生 Media3 ExoPlayer 硬件解码 + 公开免费 IPTV 直播源引擎。
 *
 * 核心升级（彻底根治 X5 WebView 假死与 MSE 缓冲空洞无限转圈）：
 * 1. **官方央视直抓原生播放**：使用 1×1 轻量无头系统 WebView（彻底绕开 X5 TBS）瞬时拦截 CCTV 官方
 *    `liveplayer.js` 生成的实时 `.m3u8` 地址，立即停掉 WebView 并交由原生 Media3 ExoPlayer 硬件解码。
 * 2. **内置公开免费 IPTV 直播源**：异步拉取开源公益 M3U 播放列表（卫视 / 港澳 / 地方 / 公开频道 / 央视备用源），
 *    同一频道多条备用线路自动故障转移，支持 `MENU` 键手动切画质或切线路。
 */
@OptIn(UnstableApi::class)
class MarmotLiveActivity : BaseActivity<ActivityMarmotLiveBinding>() {

    companion object {
        private const val TAG = "MarmotLiveActivity"
        /** 共享直播流 OkHttpClient，避免反复进出频道页创建独立连接池与线程池。 */
        private val sharedStreamHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .dns(object : Dns {
                    override fun lookup(hostname: String): List<InetAddress> {
                        return Dns.SYSTEM.lookup(hostname).sortedBy { if (it is Inet4Address) 0 else 1 }
                    }
                })
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
        private const val KEY_LAST_CHANNEL_URL = "marmot_last_channel_url"
        private const val KEY_NATIVE_SUBTITLE_ENABLED = "marmot_native_subtitle_enabled"
        private const val TAG_FAVORITES = "btelly_favorites"
        private const val SNIFF_TIMEOUT_MS = 10_000L
        private const val BUFFER_TIMEOUT_MS = 9_000L

        fun start(context: Context) {
            com.btelly.core.common.content.TeenModeTimer.consumeBlockReason()?.let {
                context.toast(it)
                return
            }
            context.startActivity(Intent(context, MarmotLiveActivity::class.java))
        }

        private val CCTV_PLAYER_SCRIPTS = listOf(
            "https://r.img.cctvpic.com/photoAlbum/templet/js/jquery-1.7.2.min.js",
            "https://js.player.cntv.cn/creator/swfobject.js",
            "https://js.player.cntv.cn/creator/liveplayer.js"
        )

        fun extractCctvChannelId(url: String): String? =
            Regex("""tv\.cctv\.com/live/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(url)?.groupValues?.getOrNull(1)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val teenModeTicker = object : Runnable {
        override fun run() {
            com.btelly.core.common.content.TeenModeTimer.tick()
            if (com.btelly.core.common.content.TeenModeTimer.isResting()) {
                val restMin = com.btelly.core.common.content.TeenModeTimer.getRestLimitMin().coerceAtLeast(1)
                Toast.makeText(this@MarmotLiveActivity, "请关闭电视注意休息，还需休息 $restMin 分钟", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            if (com.btelly.core.common.content.TeenModeTimer.checkAndConsumePsasTrigger()) {
                com.btelly.core.common.content.PsasRepository.launchRandomPsas(this@MarmotLiveActivity)
            }
            mainHandler.postDelayed(this, 15_000L)
        }
    }

    private var currentVod: Vod? = null
    private val provinces = ArrayList<Live>()
    private var currentProvinceIndex = 0
    private var isChannelMenuShowing = false
    private var isQualityMenuShowing = false
    private var currentDirectLineIndex = 0
    private var currentDirectReferer: String? = null
    private var currentDirectOrigin: String? = null
    private var currentDirectUserAgent: String? = null
    private var nativeSubtitleEnabled = true
    private var isRefreshingPublicSources = false
    private var isProbingDeadLinks = false
    private var usingSystemWebFallback = false
    private var hasVideoFrame = false
    private var activePlayGeneration = 0
    private var sniffResolvedForGen = -1
    @Volatile
    private var sniffTargetGeneration = -1
    private var lastObservedPositionMs = -1L
    private var consecutiveStallTicks = 0
    private var autoRecoverAttempts = 0
    private val maxAutoRecoverAttempts = 5
    private var triedDirectCctvForGen = -1
    private val favoriteUrls = LinkedHashSet<String>()
    private var shownBadgeForGen = -1
    private var consecutiveAutoSkipCount = 0
    private val maxConsecutiveAutoSkips = 3

    private val cctvQualityProvider = CctvQualityProvider { playCurrent() }
    private var exitTime: Long = 0
    private val exitInterval = 2000L

    private val switchChannelRunnable = Runnable { playCurrent() }

    private val sniffTimeoutRunnable = Runnable {
        val vod = currentVod ?: return@Runnable
        val cid = extractCctvChannelId(vod.url)
        if (cid != null) {
            AppLog.w(TAG, "CCTV 原生流嗅探超时 (${vod.name})，自动切换纯净系统 WebView 播放官方页")
            fallbackCctvToSystemWebView(cid)
        } else {
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "当前频道加载超时，按方向键切台或重试", Toast.LENGTH_SHORT).show()
        }
    }

    private val noVideoWatchdogRunnable = Runnable {
        val vod = currentVod ?: return@Runnable
        if (hasVideoFrame) return@Runnable
        if (vod.isDirectStream && tryNextDirectLine(vod, reason = "仅有声音无画面")) {
            return@Runnable
        }
        val cctvId = extractCctvChannelId(vod.url)
        if (cctvId != null && !vod.isDirectStream) {
            AppLog.w(TAG, "CCTV 原生硬解 5 秒未出首帧 (${vod.name})，自动回退官方 WebView 播放")
            fallbackCctvToSystemWebView(cctvId)
        }
    }

    private val bufferTimeoutRunnable = Runnable {
        val vod = currentVod ?: return@Runnable
        if (vod.isDirectStream && recoverDirectStream(vod, reason = "缓冲超时")) {
            return@Runnable
        }
        AppLog.w(TAG, "原生播放缓冲超时: ${vod.name}")
    }

    /**
     * 画面停滞看门狗：每 3 秒检查一次播放进度，若连续 9 秒画面定格（STATE_READY 但进度不前进），
     * 自动切备用线路或重新向官方平台签发全新流地址续播，解决直播几分钟后“像按了暂停键一样卡住”的问题。
     */
    private val stallWatchdogRunnable = object : Runnable {
        override fun run() {
            val player = exoPlayer ?: return
            val vod = currentVod ?: return
            if (!usingSystemWebFallback && vod.isDirectStream &&
                player.playbackState == Player.STATE_READY && player.playWhenReady
            ) {
                val pos = player.currentPosition
                if (pos == lastObservedPositionMs && pos >= 0L) {
                    consecutiveStallTicks++
                    if (consecutiveStallTicks >= 3) {
                        consecutiveStallTicks = 0
                        AppLog.w(TAG, "检测到直播画面停滞超过 9 秒 (${vod.name})，自动重连恢复")
                        recoverDirectStream(vod, reason = "画面停滞")
                        return
                    }
                } else {
                    lastObservedPositionMs = pos
                    consecutiveStallTicks = 0
                    if (pos > 3_000L) {
                        autoRecoverAttempts = 0
                    }
                }
            }
            mainHandler.postDelayed(this, 3_000L)
        }
    }

    private var exoPlayer: ExoPlayer? = null
    private var snifferWebView: WebView? = null

    private val streamHttpClient: OkHttpClient get() = sharedStreamHttpClient

    override fun getViewBinding(): ActivityMarmotLiveBinding =
        ActivityMarmotLiveBinding.inflate(layoutInflater)

    @SuppressLint("SetJavaScriptEnabled")
    override fun initView() {
        mainHandler.postDelayed(teenModeTicker, 15_000L)
        initNativePlayer()
        initSnifferWebView()
        setupChannelMenu()
        setupQualityMenu()
        setupMenuDismiss()
    }

    private fun initNativePlayer() {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 5_000,
                /* maxBufferMs = */ 25_000,
                /* bufferForPlaybackMs = */ 1_200,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000
            )
            .build()

        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        binding.progressBar.visibility = View.VISIBLE
                        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                        mainHandler.postDelayed(bufferTimeoutRunnable, BUFFER_TIMEOUT_MS)
                    }
                    Player.STATE_READY -> {
                        mainHandler.removeCallbacks(bufferTimeoutRunnable)
                        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                        binding.progressBar.visibility = View.GONE
                        hideVideoCover()
                        if (!hasVideoFrame) {
                            mainHandler.postDelayed(noVideoWatchdogRunnable, 5_000L)
                        }
                        lastObservedPositionMs = player.currentPosition
                        consecutiveStallTicks = 0
                        mainHandler.removeCallbacks(stallWatchdogRunnable)
                        mainHandler.postDelayed(stallWatchdogRunnable, 3_000L)
                        AppLog.i(TAG, "ExoPlayer STATE_READY: ${currentVod?.name} hasVideo=$hasVideoFrame")
                    }
                    Player.STATE_ENDED -> {
                        mainHandler.removeCallbacks(bufferTimeoutRunnable)
                        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                        mainHandler.removeCallbacks(stallWatchdogRunnable)
                        val vod = currentVod ?: return
                        if (vod.isDirectStream) {
                            recoverDirectStream(vod, reason = "流已结束")
                        }
                    }
                    Player.STATE_IDLE -> {
                        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                hasVideoFrame = true
                consecutiveAutoSkipCount = 0
                mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                binding.progressBar.visibility = View.GONE
                hideVideoCover()
                AppLog.i(TAG, "原生视频首帧渲染完成 (${currentVod?.name})")
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    AppLog.i(TAG, "原生视频分辨率: ${videoSize.width}x${videoSize.height} (${currentVod?.name})")
                    val vod = currentVod
                    if (vod != null && shownBadgeForGen != activePlayGeneration) {
                        shownBadgeForGen = activePlayGeneration
                        val badge = formatResolutionBadge(videoSize.height)
                        val totalLines = vod.backupUrls.size
                        val label = if (totalLines > 1) {
                            "${vod.name} · $badge · 线路 ${currentDirectLineIndex + 1}/$totalLines"
                        } else {
                            "${vod.name} · $badge"
                        }
                        showLiveName(label)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                mainHandler.removeCallbacks(bufferTimeoutRunnable)
                mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                AppLog.e(TAG, "ExoPlayer 播放异常: ${error.errorCodeName} / ${error.message}")
                val vod = currentVod ?: return
                mainHandler.removeCallbacks(stallWatchdogRunnable)
                if (vod.isDirectStream && isNonTransientStreamError(error) && !LivePlatformRegistry.isPlatformUrl(vod.url)) {
                    val failedUrl = vod.backupUrls.getOrNull(currentDirectLineIndex) ?: vod.url
                    ChannelHealthFilter.markDeadUrl(this@MarmotLiveActivity, failedUrl)
                    if (tryNextDirectLine(vod, reason = error.errorCodeName)) {
                        return
                    }
                    if (autoSkipBrokenChannel(vod)) {
                        return
                    }
                }
                if (vod.isDirectStream && recoverDirectStream(vod, reason = error.errorCodeName)) {
                    return
                }
                val cctvId = extractCctvChannelId(vod.url)
                if (cctvId != null && !vod.isDirectStream) {
                    AppLog.w(TAG, "CCTV 原生硬解受限 (${error.errorCodeName})，切换纯净系统 WebView 播放官方流")
                    fallbackCctvToSystemWebView(cctvId)
                    return
                }
                binding.progressBar.visibility = View.GONE
                Toast.makeText(
                    this@MarmotLiveActivity,
                    "线路不可用（${error.errorCodeName}），按上下键切台或按菜单键换线",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })

        exoPlayer = player
        binding.nativePlayerView.player = player
        binding.nativePlayerView.keepScreenOn = true
        nativeSubtitleEnabled = appSettings.getCachedInt(KEY_NATIVE_SUBTITLE_ENABLED, 1) != 0
        configureCinemaSubtitles()
        applySubtitlePreference()
    }

    private fun configureCinemaSubtitles() {
        binding.nativePlayerView.subtitleView?.apply {
            setApplyEmbeddedStyles(false)
            setApplyEmbeddedFontSizes(false)
            setStyle(
                CaptionStyleCompat(
                    Color.WHITE,
                    Color.argb(145, 10, 12, 18),
                    Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                    Color.argb(220, 0, 0, 0),
                    Typeface.DEFAULT_BOLD
                )
            )
            setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setBottomPaddingFraction(0.08f)
        }
    }

    private fun applySubtitlePreference() {
        val player = exoPlayer ?: return
        val params = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !nativeSubtitleEnabled)
            .build()
        player.trackSelectionParameters = params
        binding.nativePlayerView.subtitleView?.visibility =
            if (nativeSubtitleEnabled) View.VISIBLE else View.GONE
    }

    private fun toggleNativeSubtitles() {
        nativeSubtitleEnabled = !nativeSubtitleEnabled
        appSettings.putIntAsync(KEY_NATIVE_SUBTITLE_ENABLED, if (nativeSubtitleEnabled) 1 else 0)
        applySubtitlePreference()
        val stateLabel = if (nativeSubtitleEnabled) "已开启内嵌字幕（仅对含字幕轨频道生效）" else "已关闭内嵌字幕"
        Toast.makeText(this, stateLabel, Toast.LENGTH_SHORT).show()
    }

    private fun refreshPublicSourcesAsync() {
        if (isRefreshingPublicSources) {
            Toast.makeText(this, "正在刷新公开直播源，请稍候…", Toast.LENGTH_SHORT).show()
            return
        }
        isRefreshingPublicSources = true
        Toast.makeText(this, "正在同步最新频道源…", Toast.LENGTH_SHORT).show()
        activityScope.launch {
            val (directGroups, freshGroups) = withContext(Dispatchers.IO) {
                val direct = runCatching { LivePlatformRegistry.loadAllDirectGroups(this@MarmotLiveActivity, forceRefresh = true) }
                    .onFailure { AppLog.w(TAG, "手动刷新直连聚合源失败: ${it.message}") }
                    .getOrDefault(emptyList())
                val iptv = runCatching { IptvSourceRepository.loadPublicGroups(this@MarmotLiveActivity, forceRefresh = true) }
                    .onFailure { AppLog.w(TAG, "手动刷新公开 IPTV 源失败: ${it.message}") }
                    .getOrDefault(emptyList())
                direct to iptv
            }
            isRefreshingPublicSources = false
            if (isFinishing || isDestroyed) return@launch
            if (directGroups.isNotEmpty() || freshGroups.isNotEmpty()) {
                val officialGroups = provinces.filter {
                    it.tag != TAG_FAVORITES && !it.tag.startsWith("iptv_") && !it.tag.startsWith("platform_")
                }
                provinces.clear()
                provinces.addAll(directGroups)
                provinces.addAll(officialGroups)
                provinces.addAll(freshGroups)
                syncFavoritesGroup()
                val total = directGroups.sumOf { it.vods.size } + freshGroups.sumOf { it.vods.size }
                Toast.makeText(this@MarmotLiveActivity, "已刷新 ${directGroups.size + freshGroups.size} 个分组（共 $total 个频道）", Toast.LENGTH_SHORT).show()
                if (isChannelMenuShowing) {
                    groupAdapter.submitList(provinces.toList())
                }
            } else {
                Toast.makeText(this@MarmotLiveActivity, "频道源暂不可达，已保留当前列表", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 1×1 无头系统 WebView（绝对不加载 X5 TBS），仅用于运行 CCTV 官方 `liveplayer.js`
     * 并在 `shouldInterceptRequest` 中瞬间捕获 `.m3u8` 直播流地址。
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun initSnifferWebView() {
        val wv = WebView(this)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = WebEngine.DESKTOP_UA
            blockNetworkImage = true
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        wv.webChromeClient = WebChromeClient()
        wv.webViewClient = object : WebViewClient() {
            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                handler?.proceed()
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val targetGen = sniffTargetGeneration
                if (usingSystemWebFallback || targetGen <= 0 || targetGen != activePlayGeneration) {
                    return super.shouldInterceptRequest(view, request)
                }
                val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)
                val lower = url.lowercase()
                // 仅捕获真实路径以 .m3u8 结尾的官方 HLS 流，彻底忽略埋点/音频/广告请求
                if (CctvSniffFilter.isRealHlsStreamUrl(url)) {
                    val gen = targetGen
                    if (sniffResolvedForGen != gen) {
                        sniffResolvedForGen = gen
                        sniffTargetGeneration = -1
                        val headers = request.requestHeaders?.toMap().orEmpty()
                        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                        AppLog.i(TAG, "嗅探到 CCTV 官方 HLS 流: ${url.take(120)}")
                        mainHandler.post {
                            if (gen == activePlayGeneration && !isFinishing && !isDestroyed) {
                                mainHandler.removeCallbacks(sniffTimeoutRunnable)
                                stopSnifferWebView()
                                playNativeStream(
                                    streamUrl = url,
                                    referer = headers["Referer"] ?: "https://tv.cctv.com/",
                                    origin = headers["Origin"] ?: "https://tv.cctv.com",
                                    cookie = cookie
                                )
                            }
                        }
                    }
                    return WebResourceResponse("text/plain", "utf-8", "".byteInputStream())
                }
                if (lower.contains(".ts") && !lower.contains(".js")) {
                    return WebResourceResponse("text/plain", "utf-8", "".byteInputStream())
                }
                return super.shouldInterceptRequest(view, request)
            }
        }
        snifferWebView = wv
        binding.webviewWrapper.removeAllViews()
        binding.webviewWrapper.addView(
            wv,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
    }

    private fun stopSnifferWebView() {
        sniffTargetGeneration = -1
        snifferWebView?.let { wv ->
            runCatching {
                wv.stopLoading()
                wv.loadUrl("about:blank")
            }
        }
    }

    override fun initData() {
        activityScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { MarmotCloudUpdate.checkAndUpdateRes(this@MarmotLiveActivity) }
            }
            favoriteUrls.clear()
            favoriteUrls.addAll(FavoriteChannelStore.load(this@MarmotLiveActivity))
            val loaded = withContext(Dispatchers.IO) { MarmotLiveData.load(this@MarmotLiveActivity) }
            provinces.clear()

            // 1. 优先加载官方央视 CCTV 频道组（永远排第 1，秒开不等待外网 M3U）
            if (loaded) {
                val allLives = MarmotLiveData.getLives()
                var idx = 0
                for (live in allLives) {
                    val cctvVods = live.vods.filter { extractCctvChannelId(it.url) != null }
                    if (cctvVods.isEmpty()) continue
                    val filteredLive = Live(
                        tag = live.tag,
                        name = if (live.name == "央视") "综合直播" else live.name,
                        index = idx,
                        vods = cctvVods.toMutableList()
                    )
                    provinces.add(filteredLive)
                    idx++
                }
            }

            if (provinces.isEmpty()) {
                // 内置保底 CCTV 1-17 列表，防止本地配置异常
                val fallbackVods = (1..17).map { n ->
                    Vod(name = "CCTV-$n", url = "https://tv.cctv.com/live/cctv$n/")
                }.toMutableList()
                provinces.add(Live(tag = "cctv", name = "综合直播", index = 0, vods = fallbackVods))
            }

            syncFavoritesGroup()

            val lastUrl = appSettings.getCachedString(KEY_LAST_CHANNEL_URL, null)
            val nonFavGroups = provinces.filter { it.tag != TAG_FAVORITES }
            currentVod = if (!lastUrl.isNullOrEmpty()) {
                nonFavGroups.flatMap { it.vods }.firstOrNull { it.url == lastUrl }
                    ?: nonFavGroups.first().vods.first()
            } else {
                nonFavGroups.first().vods.first()
            }

            playCurrent()
            Toast.makeText(this@MarmotLiveActivity, "原生硬解已启用 · OK 选台 / MENU 换线或收藏", Toast.LENGTH_SHORT).show()

            // 2. 后台异步拉取官方直连平台（虎牙一起看/二次元/热门）+ 开源公开/自定义 M3U 源
            val (directGroups, publicGroups) = withContext(Dispatchers.IO) {
                val direct = runCatching { LivePlatformRegistry.loadAllDirectGroups(this@MarmotLiveActivity) }
                    .onFailure { AppLog.w(TAG, "加载官方直连平台失败: ${it.message}") }
                    .getOrDefault(emptyList())
                val iptv = runCatching { IptvSourceRepository.loadPublicGroups(this@MarmotLiveActivity) }
                    .onFailure { AppLog.w(TAG, "加载公开 IPTV 源失败: ${it.message}") }
                    .getOrDefault(emptyList())
                direct to iptv
            }
            if ((directGroups.isNotEmpty() || publicGroups.isNotEmpty()) && !isFinishing && !isDestroyed) {
                val officialExisting = provinces.filter { it.tag != TAG_FAVORITES }
                provinces.clear()
                if (directGroups.isNotEmpty()) {
                    provinces.addAll(directGroups)
                }
                provinces.addAll(officialExisting)
                if (publicGroups.isNotEmpty()) {
                    provinces.addAll(publicGroups)
                }
                syncFavoritesGroup()
                val totalDirect = directGroups.sumOf { it.vods.size }
                val totalExtra = publicGroups.sumOf { it.vods.size }
                AppLog.i(TAG, "已合并频道源：官方直连 ${directGroups.size} 组/$totalDirect 频道，M3U ${publicGroups.size} 组/$totalExtra 频道")
                if (!lastUrl.isNullOrBlank() && currentVod?.url != lastUrl && activePlayGeneration <= 1) {
                    val savedVod = provinces
                        .filter { it.tag != TAG_FAVORITES }
                        .flatMap { it.vods }
                        .firstOrNull { it.url == lastUrl }
                    if (savedVod != null) {
                        currentVod = savedVod
                        playCurrent()
                    }
                }
                if (isChannelMenuShowing) {
                    groupAdapter.submitList(provinces.toList())
                }
                if (publicGroups.isNotEmpty() && !ChannelHealthFilter.hasFreshCache(this@MarmotLiveActivity)) {
                    runDeadLinkCleanupAsync(forceReprobe = false, silent = true)
                }
            }
        }
    }

    private fun runDeadLinkCleanupAsync(forceReprobe: Boolean, silent: Boolean) {
        if (isProbingDeadLinks) {
            if (!silent) Toast.makeText(this, "正在按当前网络检测死链，请稍候…", Toast.LENGTH_SHORT).show()
            return
        }
        val iptvSnapshot = provinces.filter { it.tag.startsWith("iptv_") }
        if (iptvSnapshot.isEmpty()) {
            if (!silent) Toast.makeText(this, "频道列表尚未加载完成", Toast.LENGTH_SHORT).show()
            return
        }
        isProbingDeadLinks = true
        if (!silent) Toast.makeText(this, "正在按当前网络限速检测失效频道（约 10 秒）…", Toast.LENGTH_SHORT).show()
        activityScope.launch {
            val (filteredIptv, summary) = runCatching {
                ChannelHealthFilter.probeAndFilter(this@MarmotLiveActivity, iptvSnapshot, forceReprobe = forceReprobe)
            }.getOrElse {
                isProbingDeadLinks = false
                if (!silent) Toast.makeText(this@MarmotLiveActivity, "死链检测失败，请稍后重试", Toast.LENGTH_SHORT).show()
                return@launch
            }
            isProbingDeadLinks = false
            if (isFinishing || isDestroyed) return@launch
            val nonIptv = provinces.filter { it.tag != TAG_FAVORITES && !it.tag.startsWith("iptv_") }
            provinces.clear()
            provinces.addAll(nonIptv)
            provinces.addAll(filteredIptv)
            syncFavoritesGroup()
            if (isChannelMenuShowing) {
                currentProvinceIndex = currentProvinceIndex.coerceIn(0, provinces.lastIndex.coerceAtLeast(0))
                groupAdapter.currentSelected = currentProvinceIndex
                groupAdapter.submitList(provinces.toList())
                provinces.getOrNull(currentProvinceIndex)?.let { active ->
                    channelAdapter.submitList(active.vods.toList())
                }
            }
            if (!silent || summary.removedChannels > 0) {
                val msg = if (summary.removedChannels > 0) {
                    "已按当前网络剔除 ${summary.removedChannels} 个死链频道（保留 ${summary.remainingChannels} 个可用）"
                } else {
                    "当前列表已无失效节点（共 ${summary.remainingChannels} 个可用）"
                }
                Toast.makeText(this@MarmotLiveActivity, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun reindexProvinces() {
        provinces.forEachIndexed { gIdx, live ->
            live.index = gIdx
            live.vods.forEachIndexed { vIdx, vod ->
                vod.tagIndex = gIdx
                vod.detailIndex = vIdx
                vod.key = "${gIdx}_$vIdx"
            }
        }
    }

    private fun formatResolutionBadge(height: Int): String = when {
        height >= 2100 -> "4K"
        height >= 1000 -> "1080p"
        height >= 680 -> "720p"
        height >= 500 -> "540p"
        else -> "${height}p"
    }

    private fun syncFavoritesGroup() {
        provinces.removeAll { it.tag == TAG_FAVORITES }
        val byUrl = LinkedHashMap<String, Vod>()
        for (live in provinces) {
            for (v in live.vods) {
                val isFav = favoriteUrls.contains(v.url)
                v.favorite = isFav
                if (isFav && !byUrl.containsKey(v.url)) {
                    byUrl[v.url] = v
                }
            }
        }
        val favVods = favoriteUrls.mapNotNull { url ->
            byUrl[url]?.let { src ->
                Vod(name = src.name, url = src.url).apply {
                    favorite = true
                    backupUrls = src.backupUrls.toMutableList()
                    isDirectStream = src.isDirectStream
                    urlUserAgents.putAll(src.urlUserAgents)
                    urlReferers.putAll(src.urlReferers)
                }
            }
        }.toMutableList()
        if (favVods.isNotEmpty()) {
            provinces.add(0, Live(tag = TAG_FAVORITES, name = "★ 我的收藏", index = 0, vods = favVods))
        }
        reindexProvinces()
        currentVod?.let { cur ->
            cur.favorite = favoriteUrls.contains(cur.url)
            val matched = provinces.filter { it.tag != TAG_FAVORITES }
                .flatMap { it.vods }
                .firstOrNull { it.url == cur.url }
            if (matched != null) {
                cur.tagIndex = matched.tagIndex
                cur.detailIndex = matched.detailIndex
            }
        }
    }

    private fun toggleFavoriteForVod(vod: Vod, fromDrawer: Boolean) {
        val url = vod.url.trim()
        if (url.isEmpty()) return
        val hadFavGroup = provinces.firstOrNull()?.tag == TAG_FAVORITES
        val nowFav = if (fromDrawer) vod.favorite else !favoriteUrls.contains(url)
        if (nowFav) {
            favoriteUrls.add(url)
        } else {
            favoriteUrls.remove(url)
        }
        FavoriteChannelStore.save(this, favoriteUrls)
        syncFavoritesGroup()
        val hasFavGroup = provinces.firstOrNull()?.tag == TAG_FAVORITES
        if (isChannelMenuShowing) {
            if (!hadFavGroup && hasFavGroup) {
                currentProvinceIndex = (currentProvinceIndex + 1).coerceAtMost(provinces.lastIndex)
            } else if (hadFavGroup && !hasFavGroup) {
                currentProvinceIndex = (currentProvinceIndex - 1).coerceAtLeast(0)
            } else {
                currentProvinceIndex = currentProvinceIndex.coerceIn(0, provinces.lastIndex.coerceAtLeast(0))
            }
            groupAdapter.currentSelected = currentProvinceIndex
            groupAdapter.submitList(provinces.toList())
            provinces.getOrNull(currentProvinceIndex)?.let { activeGroup ->
                channelAdapter.submitList(activeGroup.vods.toList())
            }
        }
        Toast.makeText(
            this,
            if (nowFav) "★ 已收藏「${vod.name}」" else "已取消收藏「${vod.name}」",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun playCurrent() {
        val vod = currentVod ?: return
        mainHandler.removeCallbacks(switchChannelRunnable)
        mainHandler.removeCallbacks(sniffTimeoutRunnable)
        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        mainHandler.removeCallbacks(stallWatchdogRunnable)
        lastObservedPositionMs = -1L
        consecutiveStallTicks = 0
        autoRecoverAttempts = 0
        stopSnifferWebView()

        val gen = ++activePlayGeneration
        sniffResolvedForGen = -1
        shownBadgeForGen = -1
        currentDirectLineIndex = 0
        currentDirectReferer = null
        currentDirectOrigin = null
        currentDirectUserAgent = null
        exitSystemWebFallback()

        binding.progressBar.visibility = View.VISIBLE
        showLiveName(vod.name)
        appSettings.putStringAsync(KEY_LAST_CHANNEL_URL, vod.url)

        if (LivePlatformRegistry.isPlatformUrl(vod.url)) {
            AppLog.i(TAG, "playCurrent[官方直连解析]: ${vod.name} (${vod.url})")
            val httpFallbacks = (listOf(vod.url) + vod.backupUrls)
                .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                .distinct()
            activityScope.launch {
                val resolved = withContext(Dispatchers.IO) {
                    LivePlatformRegistry.resolveIfPlatformUrl(vod.url)
                }
                if (gen != activePlayGeneration || isFinishing || isDestroyed) return@launch
                if (resolved != null && resolved.urls.isNotEmpty()) {
                    val merged = (resolved.urls + httpFallbacks).distinct().toMutableList()
                    vod.backupUrls = merged
                    currentDirectLineIndex = 0
                    currentDirectReferer = resolved.referer
                    currentDirectOrigin = resolved.origin
                    currentDirectUserAgent = resolved.userAgent
                    AppLog.i(TAG, "官方直连解析成功: ${vod.name} 共 ${resolved.urls.size} 条官方线路 (+${httpFallbacks.size} 兜底)")
                    playNativeStream(merged.first(), referer = resolved.referer, origin = resolved.origin, userAgent = resolved.userAgent)
                } else if (httpFallbacks.isNotEmpty()) {
                    vod.backupUrls = httpFallbacks.toMutableList()
                    currentDirectLineIndex = 0
                    val targetUrl = httpFallbacks.first()
                    AppLog.w(TAG, "官方直连解析未命中，回退原 M3U 线路: ${vod.name} url=${targetUrl.take(90)}")
                    playNativeStream(targetUrl, referer = vod.urlReferers[targetUrl], origin = null, userAgent = vod.urlUserAgents[targetUrl])
                } else {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@MarmotLiveActivity, "该直播间已下播或暂不可用，请切换其他频道", Toast.LENGTH_SHORT).show()
                }
            }
            return
        }

        val channelId = extractCctvChannelId(vod.url)
        if (channelId != null && !vod.isDirectStream) {
            val cleanDirect = findDirectCctvVod(channelId)
            if (cleanDirect != null) {
                triedDirectCctvForGen = gen
                val directUrls = if (cleanDirect.backupUrls.isNotEmpty()) cleanDirect.backupUrls else listOf(cleanDirect.url)
                val targetUrl = directUrls.first()
                vod.backupUrls = directUrls.toMutableList()
                vod.urlUserAgents.putAll(cleanDirect.urlUserAgents)
                vod.urlReferers.putAll(cleanDirect.urlReferers)
                currentDirectLineIndex = 0
                val ua = cleanDirect.urlUserAgents[targetUrl]
                val ref = cleanDirect.urlReferers[targetUrl]
                AppLog.i(TAG, "playCurrent[CCTV优先直连硬解]: $channelId -> ${cleanDirect.name} url=${targetUrl.take(90)} ua=${ua ?: "default"}")
                playNativeStream(targetUrl, referer = ref, origin = null, userAgent = ua)
                return
            }
            AppLog.i(TAG, "playCurrent[CCTV官网嗅探硬解]: channelId=$channelId quality=${cctvQualityProvider.current.label}")
            val baseUrl = "https://tv.cctv.com/live/$channelId/m/#btelly-cctv-native"
            val html = buildCctvPlayerHtml(channelId, cctvQualityProvider.current.br)
            sniffTargetGeneration = gen
            mainHandler.postDelayed(sniffTimeoutRunnable, SNIFF_TIMEOUT_MS)
            snifferWebView?.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
        } else {
            val urls = if (vod.backupUrls.isNotEmpty()) vod.backupUrls else listOf(vod.url)
            val targetUrl = urls.getOrNull(currentDirectLineIndex) ?: vod.url
            val ua = vod.urlUserAgents[targetUrl] ?: currentDirectUserAgent
            val ref = vod.urlReferers[targetUrl] ?: currentDirectReferer
            AppLog.i(TAG, "playCurrent[公开直连]: ${vod.name} 线路 1/${urls.size} url=${targetUrl.take(90)}")
            playNativeStream(targetUrl, referer = ref, origin = currentDirectOrigin, userAgent = ua)
        }
    }

    private fun playNativeStream(streamUrl: String, referer: String?, origin: String?, cookie: String? = null, userAgent: String? = null) {
        val player = exoPlayer ?: return
        val headers = LinkedHashMap<String, String>()
        headers["User-Agent"] = userAgent?.takeIf { it.isNotBlank() } ?: WebEngine.DESKTOP_UA
        if (!referer.isNullOrBlank()) headers["Referer"] = referer
        if (!origin.isNullOrBlank()) headers["Origin"] = origin
        if (!cookie.isNullOrBlank()) headers["Cookie"] = cookie

        val dataSourceFactory = OkHttpDataSource.Factory(streamHttpClient)
            .setDefaultRequestProperties(headers)

        val lower = streamUrl.lowercase()
        val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(streamUrl))
        hasVideoFrame = false
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        val retryCount = if ((currentVod?.backupUrls?.size ?: 0) > 1) 1 else 2
        val loadErrorPolicy = DefaultLoadErrorHandlingPolicy(retryCount)
        val mediaSource = if (lower.contains(".m3u8") || lower.contains("hls") || lower.contains("/live.php")) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            HlsMediaSource.Factory(dataSourceFactory)
                .setExtractorFactory(DefaultHlsExtractorFactory())
                .setAllowChunklessPreparation(false)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItemBuilder.build())
        } else {
            DefaultMediaSourceFactory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItemBuilder.build())
        }

        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        mainHandler.postDelayed(bufferTimeoutRunnable, BUFFER_TIMEOUT_MS)
        binding.progressBar.visibility = View.VISIBLE

        player.stop()
        player.setMediaSource(mediaSource)
        player.prepare()
        player.playWhenReady = true
    }

    private fun isNonTransientStreamError(error: PlaybackException): Boolean {
        val code = error.errorCode
        if (code == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            code == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
            code == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
        ) {
            return true
        }
        val cause = error.cause
        if (cause is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException) {
            return cause.responseCode in setOf(403, 404, 410, 451)
        }
        return false
    }

    private fun autoSkipBrokenChannel(brokenVod: Vod): Boolean {
        if (consecutiveAutoSkipCount >= maxConsecutiveAutoSkips) {
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "「${brokenVod.name}」线路已失效，请按方向键切换其他频道", Toast.LENGTH_SHORT).show()
            return false
        }
        val group = provinces.firstOrNull { g -> g.vods.any { it.url == brokenVod.url } } ?: return false
        val idx = group.vods.indexOfFirst { it.url == brokenVod.url }
        if (idx < 0 || group.vods.size <= 1) return false
        val nextVod = group.vods[(idx + 1) % group.vods.size]
        if (nextVod.url == brokenVod.url) return false
        consecutiveAutoSkipCount++
        AppLog.w(TAG, "单频道失效，自动跳过: ${brokenVod.name} -> ${nextVod.name} ($consecutiveAutoSkipCount/$maxConsecutiveAutoSkips)")
        Toast.makeText(this, "「${brokenVod.name}」线路失效，已自动切换至「${nextVod.name}」", Toast.LENGTH_SHORT).show()
        currentVod = nextVod
        playCurrent()
        return true
    }

    private fun tryNextDirectLine(vod: Vod, reason: String): Boolean {
        val urls = vod.backupUrls
        if (urls.size <= 1) return false
        val nextIdx = currentDirectLineIndex + 1
        if (nextIdx >= urls.size) return false
        currentDirectLineIndex = nextIdx
        val nextUrl = urls[nextIdx]
        val ua = vod.urlUserAgents[nextUrl] ?: currentDirectUserAgent
        val ref = vod.urlReferers[nextUrl] ?: currentDirectReferer
        shownBadgeForGen = -1
        AppLog.i(TAG, "自动切备用线路 (${reason}): ${vod.name} -> 线路 ${nextIdx + 1}/${urls.size}")
        showLiveName("${vod.name} · 线路 ${nextIdx + 1}/${urls.size}")
        playNativeStream(nextUrl, referer = ref, origin = currentDirectOrigin, userAgent = ua)
        return true
    }

    /**
     * 直播断流/卡死自愈：优先切换备用线路；若所有预签线路已轮完，对官方直连平台（如虎牙）自动重新签发全新流地址续播，
     * 对普通 M3U 直播流自动重连当前地址，避免播几分钟后定格在最后一帧。
     */
    private fun recoverDirectStream(vod: Vod, reason: String): Boolean {
        if (tryNextDirectLine(vod, reason)) return true
        if (autoRecoverAttempts >= maxAutoRecoverAttempts) {
            AppLog.w(TAG, "直播自愈已达上限 ($maxAutoRecoverAttempts 次): ${vod.name} ($reason)")
            return false
        }
        autoRecoverAttempts++
        val gen = activePlayGeneration
        if (LivePlatformRegistry.isPlatformUrl(vod.url)) {
            AppLog.i(TAG, "官方直连流异常 ($reason)，第 $autoRecoverAttempts 次自动重新签发并续播: ${vod.name}")
            binding.progressBar.visibility = View.VISIBLE
            showLiveName("${vod.name} · 自动重连中")
            val httpFallbacks = (listOf(vod.url) + vod.backupUrls)
                .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                .distinct()
            activityScope.launch {
                kotlinx.coroutines.delay(1_200L)
                val resolved = withContext(Dispatchers.IO) {
                    LivePlatformRegistry.resolveIfPlatformUrl(vod.url)
                }
                if (gen != activePlayGeneration || isFinishing || isDestroyed) return@launch
                if (resolved != null && resolved.urls.isNotEmpty()) {
                    val merged = (resolved.urls + httpFallbacks).distinct().toMutableList()
                    vod.backupUrls = merged
                    currentDirectLineIndex = 0
                    currentDirectReferer = resolved.referer
                    currentDirectOrigin = resolved.origin
                    currentDirectUserAgent = resolved.userAgent
                    playNativeStream(merged.first(), referer = resolved.referer, origin = resolved.origin, userAgent = resolved.userAgent)
                } else if (httpFallbacks.isNotEmpty()) {
                    vod.backupUrls = httpFallbacks.toMutableList()
                    currentDirectLineIndex = 0
                    val firstHttp = httpFallbacks.first()
                    playNativeStream(firstHttp, referer = null, origin = null, userAgent = vod.urlUserAgents[firstHttp])
                } else {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@MarmotLiveActivity, "该直播间已下播或暂不可用，请切换其他频道", Toast.LENGTH_SHORT).show()
                }
            }
            return true
        }
        val urls = if (vod.backupUrls.isNotEmpty()) vod.backupUrls else listOf(vod.url)
        val firstUrl = urls.firstOrNull() ?: return false
        currentDirectLineIndex = 0
        val ua = vod.urlUserAgents[firstUrl] ?: currentDirectUserAgent
        val ref = vod.urlReferers[firstUrl] ?: currentDirectReferer
        AppLog.i(TAG, "M3U 直播流异常 ($reason)，第 $autoRecoverAttempts 次自动重连: ${vod.name}")
        showLiveName("${vod.name} · 自动重连中")
        playNativeStream(firstUrl, referer = ref, origin = currentDirectOrigin, userAgent = ua)
        return true
    }

    private fun exitSystemWebFallback() {
        if (!usingSystemWebFallback) return
        usingSystemWebFallback = false
        binding.nativePlayerView.visibility = View.VISIBLE
        binding.webviewWrapper.apply {
            alpha = 0f
            layoutParams = (layoutParams as ViewGroup.LayoutParams).apply {
                width = 1
                height = 1
            }
        }
    }

    /**
     * 当个别央视 CDN 节点对 ExoPlayer 返回 403/防盗链校验时，直接切到**系统原生 WebView**
     * （绝不启用 X5 TBS，绝不回退任何第三方野源）播放官方 `tv.cctv.com` 直播页。
     */
    private fun findDirectCctvVod(channelId: String): Vod? {
        val lowerId = channelId.lowercase()
        val isPlus = lowerId.contains("5plus") || lowerId.contains("5+")
        val num = when {
            lowerId == "cctvchild" -> "14"
            isPlus -> "5+"
            else -> Regex("""cctv(\d+)""", RegexOption.IGNORE_CASE).find(lowerId)?.groupValues?.getOrNull(1)
        }
        val preferredGroupOrder = listOf("综合台", "央视直连", "移动IPTV", "4K 频道")
        val directGroups = provinces.filter { g -> g.vods.any { it.isDirectStream } }
            .sortedBy { g ->
                val idx = preferredGroupOrder.indexOf(g.name)
                if (idx >= 0) idx else preferredGroupOrder.size
            }
        // 查找同一订阅源中已带专用 UA 的高速央视直连模板（如 .../live.php?id=CCTV1），用于补齐缺失该线路的 CCTV 频道
        var uaTemplatePrefix: String? = null
        var uaTemplateValue: String? = null
        outer@ for (group in directGroups) {
            for (cand in group.vods) {
                for ((u, ua) in cand.urlUserAgents) {
                    val idx = u.indexOf("?id=CCTV", ignoreCase = true)
                    if (idx > 0 && ua.isNotBlank()) {
                        uaTemplatePrefix = u.substring(0, idx + 4)
                        uaTemplateValue = ua
                        break@outer
                    }
                }
            }
        }
        val targetTag = when {
            isPlus -> "CCTV5p"
            num != null -> "CCTV$num"
            else -> null
        }

        for (group in directGroups) {
            val match = group.vods.firstOrNull { cand ->
                if (!cand.isDirectStream) return@firstOrNull false
                val n = cand.name.lowercase().replace("-", "").replace(" ", "")
                when {
                    isPlus -> n.contains("cctv5+") || n.contains("cctv5plus")
                    num != null -> {
                        if (n.contains("cctv5+") || n.contains("cctv5plus")) return@firstOrNull false
                        n.startsWith("cctv$num") && (n.length == 4 + num.length || !n[4 + num.length].isDigit())
                    }
                    else -> n == lowerId
                }
            }
            if (match != null) {
                if (uaTemplatePrefix != null && uaTemplateValue != null && targetTag != null && match.urlUserAgents.isEmpty()) {
                    val synthUrl = "$uaTemplatePrefix$targetTag"
                    return Vod(name = match.name, url = synthUrl).apply {
                        isDirectStream = true
                        backupUrls = (listOf(synthUrl) + match.backupUrls).distinct().toMutableList()
                        urlUserAgents.putAll(match.urlUserAgents)
                        urlUserAgents[synthUrl] = uaTemplateValue
                    }
                }
                return match
            }
        }
        if (uaTemplatePrefix != null && uaTemplateValue != null && targetTag != null) {
            val synthUrl = "$uaTemplatePrefix$targetTag"
            return Vod(name = targetTag, url = synthUrl).apply {
                isDirectStream = true
                backupUrls = mutableListOf(synthUrl)
                urlUserAgents[synthUrl] = uaTemplateValue
            }
        }
        return null
    }

    private fun fallbackCctvToSystemWebView(channelId: String) {
        // 若尚未尝试同台 IPTV 央视直连源（综合台 / 移动IPTV），先尝试原生硬解秒开（含专用 UA）
        val vod = currentVod
        if (vod != null && triedDirectCctvForGen == activePlayGeneration && tryNextDirectLine(vod, reason = "CCTV直连切备用线")) {
            return
        }
        if (triedDirectCctvForGen != activePlayGeneration) {
            val cleanDirect = findDirectCctvVod(channelId)
            if (cleanDirect != null) {
                triedDirectCctvForGen = activePlayGeneration
                val directUrls = if (cleanDirect.backupUrls.isNotEmpty()) cleanDirect.backupUrls else listOf(cleanDirect.url)
                val targetUrl = directUrls.first()
                if (vod != null) {
                    vod.backupUrls = directUrls.toMutableList()
                    vod.urlUserAgents.putAll(cleanDirect.urlUserAgents)
                }
                currentDirectLineIndex = 0
                showLiveName(cleanDirect.name)
                AppLog.i(TAG, "CCTV 官方流受限，自动切换纯净「综合台」原生硬解: ${cleanDirect.name}")
                playNativeStream(targetUrl, referer = null, origin = null, userAgent = cleanDirect.urlUserAgents[targetUrl])
                return
            }
        }

        // 兜底：切至系统原生 WebView（非 X5）播放官方页
        exoPlayer?.stop()
        usingSystemWebFallback = true
        snifferWebView?.settings?.blockNetworkImage = false
        binding.progressBar.visibility = View.GONE
        binding.nativePlayerView.visibility = View.GONE
        binding.webviewWrapper.apply {
            alpha = 1f
            layoutParams = (layoutParams as ViewGroup.LayoutParams).apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = ViewGroup.LayoutParams.MATCH_PARENT
            }
        }
        val baseUrl = "https://tv.cctv.com/live/$channelId/m/#btelly-cctv-native"
        val html = buildCctvPlayerHtml(channelId, cctvQualityProvider.current.br)
        snifferWebView?.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
    }

    private fun buildCctvPlayerHtml(channelId: String, br: String): String {
        val scriptTags = CCTV_PLAYER_SCRIPTS.joinToString("\n") { url ->
            """              <script src="$url"></script>"""
        }
        return """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8">
              <title>B视机 $channelId</title>
              <style>
                html,body,#player{width:100%;height:100%;margin:0;padding:0;background:#000;overflow:hidden;}
                video,canvas,object,embed,iframe{position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;object-fit:contain!important;background:#000!important;}
              </style>
$scriptTags
            </head>
            <body>
              <div id="player"></div>
              <script>
                (function() {
                  var channel = '$channelId';
                  function start() {
                    if (typeof createLivePlayer !== 'function') {
                      setTimeout(start, 200);
                      return;
                    }
                    createLivePlayer({
                      divId: 'player', w: 1280, h: 720, t: channel,
                      isAutoPlay: 'true', ruleVisible: 'false', br: '$br',
                      posterImg: '', isLive4k: 'false', isHttps: 'true', wmode: 'opaque',
                      hasBarrage: 'false', playerType: 'hw', webFullScreenOn: 'false',
                      isLeftBottom: 'false', jumpToApp: 'false', others: ''
                    });
                  }
                  start();
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun showLiveName(name: String) {
        mainHandler.removeCallbacks(hideLiveNameRunnable)
        binding.liveName.text = name
        binding.liveName.visibility = View.VISIBLE
        mainHandler.postDelayed(hideLiveNameRunnable, 2200)
    }

    private val hideLiveNameRunnable = Runnable { binding.liveName.visibility = View.GONE }

    private fun hideVideoCover() {
        if (binding.videoCover.visibility != View.GONE) {
            binding.videoCover.visibility = View.GONE
        }
        binding.videoCoverText.visibility = View.GONE
    }

    // ==================== 频道列表浮层（确认键弹出） ====================

    private val channelAdapter = com.btelly.ui.adapter.ChannelAdapter(
        onChannelClick = { vod ->
            if (vod.url.isNotEmpty()) {
                currentVod = vod
                playCurrent()
                hideChannelMenu()
            }
        },
        onFavoriteToggle = { vod ->
            toggleFavoriteForVod(vod, fromDrawer = true)
        }
    )

    private val groupAdapter = com.btelly.ui.adapter.GroupAdapter { index, live ->
        currentProvinceIndex = index
        channelAdapter.currentPlayingUrl = currentVod?.url
        channelAdapter.submitList(live.vods)
    }

    private fun setupChannelMenu() {
        binding.groupList.layoutManager = LinearLayoutManager(this)
        binding.groupList.adapter = groupAdapter
        binding.channelList.layoutManager = LinearLayoutManager(this)
        binding.channelList.adapter = channelAdapter
        groupAdapter.channelRecyclerView = binding.channelList
        channelAdapter.groupRecyclerView = binding.groupList
        channelAdapter.groupAdapter = groupAdapter
        binding.menuBlankArea.setOnClickListener { hideChannelMenu() }
    }

    private fun showChannelMenu() {
        if (provinces.isEmpty()) {
            Toast.makeText(this, "频道数据加载中...", Toast.LENGTH_SHORT).show()
            return
        }
        isChannelMenuShowing = true
        binding.menuContainer.visibility = View.VISIBLE
        currentVod?.let { currentProvinceIndex = it.tagIndex.coerceIn(0, provinces.lastIndex) }
        groupAdapter.currentSelected = currentProvinceIndex
        groupAdapter.submitList(provinces.toList()) {
            binding.groupList.scrollToPosition(currentProvinceIndex)
        }
        if (currentProvinceIndex < provinces.size) {
            val live = provinces[currentProvinceIndex]
            channelAdapter.currentPlayingUrl = currentVod?.url
            channelAdapter.submitList(live.vods) {
                binding.channelList.post {
                    val idx = if (currentVod != null && currentVod!!.tagIndex == currentProvinceIndex) {
                        currentVod!!.detailIndex.coerceIn(0, live.vods.lastIndex.coerceAtLeast(0))
                    } else 0
                    binding.channelList.scrollToPosition(idx)
                    binding.channelList.layoutManager?.findViewByPosition(idx)?.requestFocus()
                }
            }
        }
    }

    private fun hideChannelMenu() {
        isChannelMenuShowing = false
        binding.menuContainer.visibility = View.GONE
    }

    // ==================== 画质 / 线路选择浮层（菜单键弹出） ====================

    private fun setupQualityMenu() {
        binding.qualityList.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.qualityContainer.setOnClickListener { hideQualityMenu() }
    }

    private fun showQualityMenu() {
        val provider = resolveQualityProvider()
        val baseItems = provider.availableQualities()
        val curVod = currentVod
        val isFav = curVod != null && favoriteUrls.contains(curVod.url)
        val favItem = HzItem(
            name = if (isFav) "★ 已收藏（取消）" else "☆ 收藏当前频道",
            action = "__TOGGLE_FAVORITE__",
            isCurrent = isFav,
            level = -99
        )
        val subItem = HzItem(
            name = if (nativeSubtitleEnabled) "字幕：开" else "字幕：关",
            action = "__TOGGLE_SUBTITLE__",
            isCurrent = false,
            level = -100
        )
        val cleanupItem = HzItem(
            name = "过滤失效频道",
            action = "__CLEANUP_DEAD_LINKS__",
            isCurrent = false,
            level = -101
        )
        val refreshItem = HzItem(
            name = "刷新频道源",
            action = "__REFRESH_PUBLIC_SOURCES__",
            isCurrent = false,
            level = -102
        )
        val extraItems = if (curVod != null) {
            listOf(favItem, cleanupItem, subItem, refreshItem)
        } else {
            listOf(cleanupItem, subItem, refreshItem)
        }
        val items = baseItems + extraItems
        val currentIdx = if (baseItems.isNotEmpty()) provider.currentQualityIndex(baseItems) else 0
        isQualityMenuShowing = true
        binding.qualityContainer.visibility = View.VISIBLE
        binding.qualityList.adapter = QualityAdapter(items) { item ->
            when (item.action) {
                "__TOGGLE_FAVORITE__" -> currentVod?.let { toggleFavoriteForVod(it, fromDrawer = false) }
                "__CLEANUP_DEAD_LINKS__" -> runDeadLinkCleanupAsync(forceReprobe = true, silent = false)
                "__TOGGLE_SUBTITLE__" -> toggleNativeSubtitles()
                "__REFRESH_PUBLIC_SOURCES__" -> refreshPublicSourcesAsync()
                else -> provider.switchTo(item) { AppLog.i(TAG, "切换画质/线路：${item.name}") }
            }
            hideQualityMenu()
        }
        binding.qualityList.requestFocus()
        binding.qualityList.viewTreeObserver.addOnGlobalLayoutListener(
            object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    binding.qualityList.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    if (!isQualityMenuShowing) return
                    binding.qualityList.scrollToPosition(currentIdx)
                    binding.qualityList.post {
                        binding.qualityList.layoutManager?.findViewByPosition(currentIdx)?.requestFocus()
                            ?: binding.qualityList.requestFocus()
                    }
                }
            }
        )
    }

    private fun resolveQualityProvider(): LiveQualityProvider {
        val vod = currentVod
        val hasDirectCctvLines = vod != null && triedDirectCctvForGen == activePlayGeneration && vod.backupUrls.size > 1
        if (vod != null && !vod.isDirectStream && extractCctvChannelId(vod.url) != null && !hasDirectCctvLines) {
            return cctvQualityProvider
        }
        // 直连 M3U / 虎牙 / CCTV 多线直连：按线路 1..N 切换并完整保留单线路 UA / Referer / Origin
        val urls = vod?.backupUrls ?: emptyList()
        return object : LiveQualityProvider {
            override fun availableQualities(): List<HzItem> {
                if (urls.size <= 1) return emptyList()
                return urls.mapIndexed { idx, _ ->
                    HzItem(
                        name = "线路 ${idx + 1}",
                        action = idx.toString(),
                        isCurrent = (idx == currentDirectLineIndex),
                        level = idx
                    )
                }
            }

            override fun currentQualityIndex(items: List<HzItem>): Int =
                currentDirectLineIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0))

            override fun switchTo(item: HzItem, onSwitched: () -> Unit): Boolean {
                val targetIdx = item.level ?: return false
                if (targetIdx == currentDirectLineIndex || targetIdx !in urls.indices) return false
                currentDirectLineIndex = targetIdx
                val targetUrl = urls[targetIdx]
                val targetUa = vod?.urlUserAgents?.get(targetUrl) ?: currentDirectUserAgent
                val targetRef = vod?.urlReferers?.get(targetUrl) ?: currentDirectReferer
                shownBadgeForGen = -1
                showLiveName("${vod?.name.orEmpty()} · 线路 ${targetIdx + 1}/${urls.size}")
                playNativeStream(
                    streamUrl = targetUrl,
                    referer = targetRef,
                    origin = currentDirectOrigin,
                    userAgent = targetUa
                )
                onSwitched()
                return true
            }
        }
    }

    private fun hideQualityMenu() {
        isQualityMenuShowing = false
        binding.qualityContainer.visibility = View.GONE
    }

    private fun setupMenuDismiss() {
        binding.marmotRoot.setOnClickListener {
            if (isChannelMenuShowing) hideChannelMenu()
            if (isQualityMenuShowing) hideQualityMenu()
        }
    }

    // ==================== 按键交互 ====================

    private fun goNext(direction: String): Boolean {
        if (provinces.isEmpty()) return false
        val vod = currentVod ?: provinces.first().vods.firstOrNull()?.also { currentVod = it } ?: return false
        val tagIdx = vod.tagIndex.coerceIn(0, provinces.lastIndex)
        val detailIdx = vod.detailIndex.coerceIn(0, provinces[tagIdx].vods.lastIndex)
        val next: Vod = when (direction) {
            "up" -> {
                val group = provinces[tagIdx].vods
                group[if (detailIdx == 0) group.lastIndex else detailIdx - 1]
            }
            "down" -> {
                val group = provinces[tagIdx].vods
                group[if (detailIdx == group.lastIndex) 0 else detailIdx + 1]
            }
            "left" -> {
                val ng = if (tagIdx == 0) provinces.lastIndex else tagIdx - 1
                provinces[ng].vods.first()
            }
            "right" -> {
                val ng = if (tagIdx == provinces.lastIndex) 0 else tagIdx + 1
                provinces[ng].vods.first()
            }
            else -> return false
        }
        currentVod = next
        showLiveName(next.name)
        mainHandler.removeCallbacks(switchChannelRunnable)
        mainHandler.postDelayed(switchChannelRunnable, 600)
        return true
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!isChannelMenuShowing && !isQualityMenuShowing && ev.action == MotionEvent.ACTION_DOWN) {
            showChannelMenu()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP) return super.dispatchKeyEvent(event)
        val keyCode = event.keyCode

        if (isChannelMenuShowing) {
            when (keyCode) {
                KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_MENU -> { hideChannelMenu(); return true }
            }
            return super.dispatchKeyEvent(event)
        }
        if (isQualityMenuShowing) {
            when (keyCode) {
                KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_MENU -> { hideQualityMenu(); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    val focused = currentFocus
                    val inList = focused != null &&
                        generateSequence(focused.parent) { it.parent }.contains(binding.qualityList)
                    if (inList) {
                        focused?.performClick()
                    }
                    hideQualityMenu()
                    return true
                }
            }
            return super.dispatchKeyEvent(event)
        }

        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { showChannelMenu(); return true }
            KeyEvent.KEYCODE_MENU -> { showQualityMenu(); return true }
            KeyEvent.KEYCODE_DPAD_UP -> return goNext("up")
            KeyEvent.KEYCODE_DPAD_DOWN -> return goNext("down")
            KeyEvent.KEYCODE_DPAD_LEFT -> return goNext("left")
            KeyEvent.KEYCODE_DPAD_RIGHT -> return goNext("right")
            KeyEvent.KEYCODE_BACK -> {
                if (System.currentTimeMillis() - exitTime <= exitInterval) {
                    finish()
                } else {
                    exitTime = System.currentTimeMillis()
                    Toast.makeText(this, "再按一次退出直播", Toast.LENGTH_SHORT).show()
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        super.onPause()
        mainHandler.removeCallbacks(stallWatchdogRunnable)
        ViewUtils.keepScreenOn(this, false)
        exoPlayer?.pause()
    }

    override fun onResume() {
        super.onResume()
        ViewUtils.keepScreenOn(this, true)
        exoPlayer?.play()
    }

    override fun onDestroy() {
        activityScope.cancel()
        mainHandler.removeCallbacks(switchChannelRunnable)
        mainHandler.removeCallbacks(sniffTimeoutRunnable)
        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        mainHandler.removeCallbacks(stallWatchdogRunnable)
        mainHandler.removeCallbacks(teenModeTicker)
        mainHandler.removeCallbacksAndMessages(null)
        stopSnifferWebView()
        snifferWebView?.destroy()
        snifferWebView = null
        binding.nativePlayerView.player = null
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }
}
