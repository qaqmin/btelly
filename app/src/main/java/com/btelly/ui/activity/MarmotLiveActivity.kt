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
import com.btelly.core.common.ext.toast
import com.btelly.core.ui.base.BaseActivity
import com.btelly.databinding.ActivityMarmotLiveBinding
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
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.recyclerview.widget.LinearLayoutManager
import com.btelly.core.common.log.AppLog
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.appcompat.app.AppCompatDialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.AspectRatioFrameLayout
import com.btelly.R
import com.btelly.feature.marmot.MarmotCloudUpdate
import com.btelly.feature.marmot.CctvSniffFilter
import com.btelly.feature.marmot.MarmotLiveData
import com.btelly.feature.marmot.domain.HzItem
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import com.btelly.feature.marmot.iptv.ChannelHealthFilter
import com.btelly.feature.marmot.iptv.FavoriteChannelStore
import com.btelly.feature.marmot.epg.CatchupProtocol
import com.btelly.feature.marmot.cinema.PublicDomainMovieRepository
import com.btelly.feature.marmot.cinema.VodProgressStore
import com.btelly.feature.marmot.epg.EpgRepository
import com.btelly.feature.marmot.iptv.AppConfigBackup
import com.btelly.feature.marmot.iptv.GroupPreferenceStore
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.btelly.feature.marmot.iptv.ChannelNumberIndex
import com.btelly.feature.marmot.iptv.LanM3uServer
import com.btelly.feature.marmot.iptv.QrCodeGenerator
import com.btelly.feature.marmot.iptv.StreamSpeedTester
import com.btelly.feature.marmot.iptv.IptvCacheStore
import com.btelly.feature.marmot.iptv.IptvSourceRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    private val prefs by lazy { getSharedPreferences("livetelly_prefs", Context.MODE_PRIVATE) }
    private var resizeModeIndex = 0
    private var invertUpDown = false
    private var autoSwitchEnabled = true
    private var decoderSoftPreferred = false
    private var previousVod: Vod? = null
    private var lastTrackedVod: Vod? = null
    private var drawerEpgJob: kotlinx.coroutines.Job? = null
    private var lanM3uServer: LanM3uServer? = null
    private var epgFetchJob: kotlinx.coroutines.Job? = null
    private var lastVideoResBadge: String = ""
    private var lastVideoCodecBadge: String = ""
    private val numberZapBuffer = StringBuilder()
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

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

        private const val KEY_RESIZE_MODE = "livetelly_resize_mode"
        private const val KEY_INVERT_UP_DOWN = "livetelly_invert_up_down"
        private val RESIZE_MODES = intArrayOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_FILL,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        )
        private val RESIZE_MODE_LABELS = arrayOf("适配", "拉伸", "裁剪")


        private val CCTV_PLAYER_SCRIPTS = listOf(
            "https://r.img.cctvpic.com/photoAlbum/templet/js/jquery-1.7.2.min.js",
            "https://js.player.cntv.cn/creator/swfobject.js",
            "https://js.player.cntv.cn/creator/liveplayer.js"
        )


        fun start(context: Context) {
            com.btelly.core.common.content.TeenModeTimer.consumeBlockReason()?.let {
                context.toast(it)
                return
            }
            context.startActivity(Intent(context, MarmotLiveActivity::class.java))
        }

        fun extractCctvChannelId(url: String): String? =
            Regex("""tv\.cctv\.com/live/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(url)?.groupValues?.getOrNull(1)
    }

    private val mainHandler = Handler(Looper.getMainLooper())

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
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)


    private var currentVod: Vod? = null
    private var currentCinemaMovie: PublicDomainMovieRepository.ClassicMovie? = null
    private var lastCinemaCategory: PublicDomainMovieRepository.CinemaCategory = PublicDomainMovieRepository.CinemaCategory.CN_CURATED
    private var pendingVodSeekMs: Long = 0L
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
    private var droppedFramesInWindow = 0
    private var lastDropWindowStartMs = 0L
    private var decoderRecoverAttemptsForGen = 0
    private var activeVideoDecoderName: String? = null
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
        if (currentCinemaMovie != null) {
            saveCurrentCinemaProgress()
            currentCinemaMovie = null
        }
        val vod = currentVod ?: return@Runnable
        val cid = extractCctvChannelId(vod.url)
        if (cid != null) {
            AppLog.w(TAG, "CCTV 原生流嗅探超时 (${vod.name})，自动切换纯净系统 WebView 播放官方页")
            fallbackCctvToSystemWebView(cid)
        } else {
            hideBufferingIndicator()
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
        if (vod.isDirectStream && autoSwitchEnabled && recoverDirectStream(vod, reason = "缓冲超时")) {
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

    override fun onCreate(savedInstanceState: Bundle?) {
        configureWindowChrome()
        super.onCreate(savedInstanceState)
        applyFullscreenMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyFullscreenMode()
    }

    private fun configureWindowChrome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
    }

    private fun applyFullscreenMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun initView() {
        initNativePlayer()
        initSnifferWebView()
        setupChannelMenu()
        setupQualityMenu()
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackAction()
            }
        })
        setupMenuDismiss()
    }

    private fun initNativePlayer() {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 4_000,
                /* maxBufferMs = */ 20_000,
                /* bufferForPlaybackMs = */ 800,
                /* bufferForPlaybackAfterRebufferMs = */ 1_500
            )
            .build()

        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)
            .apply {
                if (decoderSoftPreferred) {
                    setMediaCodecSelector(MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                        val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                        all.sortedByDescending { info ->
                            info.softwareOnly || info.name.startsWith("c2.android.", true) || info.name.startsWith("OMX.google.", true)
                        }
                    })
                }
            }
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .build()

        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                activeVideoDecoderName = decoderName
                AppLog.i(TAG, "视频解码器就绪: $decoderName (${initializationDurationMs}ms)")
            }

            override fun onDroppedVideoFrames(
                eventTime: AnalyticsListener.EventTime,
                droppedFrames: Int,
                elapsedMs: Long
            ) {
                val now = System.currentTimeMillis()
                if (now - lastDropWindowStartMs > 6_000L) {
                    lastDropWindowStartMs = now
                    droppedFramesInWindow = 0
                }
                droppedFramesInWindow += droppedFrames
                if (droppedFramesInWindow >= 45 && decoderRecoverAttemptsForGen < 2) {
                    droppedFramesInWindow = 0
                    decoderRecoverAttemptsForGen++
                    AppLog.w(TAG, "检测到视频连续异常丢帧(decoder=$activeVideoDecoderName)，触发自动重建解码器")
                    recoverCorruptedVideoDecoder("连续丢帧异常")
                }
            }

            override fun onVideoCodecError(
                eventTime: AnalyticsListener.EventTime,
                videoCodecError: Exception
            ) {
                AppLog.e(TAG, "视频解码器异常(${activeVideoDecoderName}): ${videoCodecError.message}")
                if (decoderRecoverAttemptsForGen < 2) {
                    decoderRecoverAttemptsForGen++
                    recoverCorruptedVideoDecoder("解码器异常")
                }
            }
        })

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        showBufferingIndicator(currentVod?.name)
                        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                        mainHandler.postDelayed(bufferTimeoutRunnable, BUFFER_TIMEOUT_MS)
                    }
                    Player.STATE_READY -> {
                        mainHandler.removeCallbacks(bufferTimeoutRunnable)
                        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
                        hideBufferingIndicator()
                        hideVideoCover()
                        if (!hasVideoFrame) {
                            mainHandler.postDelayed(noVideoWatchdogRunnable, 5_000L)
                        }
                        lastObservedPositionMs = player.currentPosition
                        consecutiveStallTicks = 0
                        mainHandler.removeCallbacks(stallWatchdogRunnable)
                        mainHandler.postDelayed(stallWatchdogRunnable, 3_000L)
                        if (currentCinemaMovie != null && pendingVodSeekMs > 0L) {
                            val target = pendingVodSeekMs
                            pendingVodSeekMs = 0L
                            player.seekTo(target)
                        }
                        AppLog.i(TAG, "ExoPlayer STATE_READY: ${currentCinemaMovie?.title ?: currentVod?.name} hasVideo=$hasVideoFrame")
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
                hideBufferingIndicator()
                hideVideoCover()
                AppLog.i(TAG, "原生视频首帧渲染完成 (${currentVod?.name})")
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    AppLog.i(TAG, "原生视频分辨率: ${videoSize.width}x${videoSize.height} (${currentVod?.name})")
                    val vod = currentVod
                    if (vod != null && shownBadgeForGen != activePlayGeneration) {
                        shownBadgeForGen = activePlayGeneration
                        lastVideoResBadge = formatResolutionBadge(videoSize.height)
                        val fmt = exoPlayer?.videoFormat
                        val codec = when {
                            fmt?.sampleMimeType?.contains("hevc", true) == true -> "HEVC"
                            fmt?.sampleMimeType?.contains("av01", true) == true -> "AV1"
                            fmt?.sampleMimeType?.contains("avc", true) == true -> "H.264"
                            else -> "硬解"
                        }
                        val fps = fmt?.frameRate?.takeIf { it > 1f }?.let { " · ${it.toInt()}fps" }.orEmpty()
                        lastVideoCodecBadge = "$codec$fps"
                        showCinemaOsd(vod)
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
                hideBufferingIndicator()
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
        nativeSubtitleEnabled = prefs.getInt(KEY_NATIVE_SUBTITLE_ENABLED, 1) != 0
        resizeModeIndex = prefs.getInt(KEY_RESIZE_MODE, 0).coerceIn(0, RESIZE_MODES.lastIndex)
        invertUpDown = prefs.getBoolean(KEY_INVERT_UP_DOWN, false)
        autoSwitchEnabled = prefs.getBoolean("auto_switch_line", true)
        decoderSoftPreferred = prefs.getBoolean("decoder_soft_preferred", false)
        binding.nativePlayerView.resizeMode = RESIZE_MODES[resizeModeIndex]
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
        prefs.edit().putInt(KEY_NATIVE_SUBTITLE_ENABLED, if (nativeSubtitleEnabled) 1 else 0).apply()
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

            // 1.5 秒开本地 M3U/直连快照缓存（0ms 网络等待即可浏览 500+ 频道并恢复上次频道）
            val customM3uUrl = IptvSourceRepository.getCustomM3uUrl(this@MarmotLiveActivity)
            val cachedSnapshot = withContext(Dispatchers.IO) {
                IptvCacheStore.loadFresh(this@MarmotLiveActivity, customM3uUrl)
            }
            if (cachedSnapshot != null) {
                val (cachedDirect, cachedPublic) = cachedSnapshot
                val officialExisting = provinces.toList()
                provinces.clear()
                if (cachedDirect.isNotEmpty()) provinces.addAll(cachedDirect)
                provinces.addAll(officialExisting)
                if (cachedPublic.isNotEmpty()) provinces.addAll(cachedPublic)
                AppLog.i(TAG, "秒开本地频道缓存：直连 ${cachedDirect.size} 组，M3U ${cachedPublic.size} 组")
            }

            syncFavoritesGroup()

            val lastUrl = prefs.getString(KEY_LAST_CHANNEL_URL, null)
            val nonFavGroups = provinces.filter { it.tag != TAG_FAVORITES }
            currentVod = if (!lastUrl.isNullOrEmpty()) {
                nonFavGroups.flatMap { it.vods }.firstOrNull { it.url == lastUrl }
                    ?: nonFavGroups.first().vods.first()
            } else {
                nonFavGroups.first().vods.first()
            }

            playCurrent()

            // 后台静默检查云端频道表更新（不再阻塞冷启动首帧）
            activityScope.launch(Dispatchers.IO) {
                runCatching { MarmotCloudUpdate.checkAndUpdateRes(this@MarmotLiveActivity) }
            }

            // 2. 后台异步拉取官方直连平台（虎牙一起看/二次元/热门）+ 开源公开/自定义 M3U 源并刷新本地缓存
            val (directGroups, publicGroups) = withContext(Dispatchers.IO) {
                val direct = runCatching { LivePlatformRegistry.loadAllDirectGroups(this@MarmotLiveActivity) }
                    .onFailure { AppLog.w(TAG, "加载官方直连平台失败: ${it.message}") }
                    .getOrDefault(emptyList())
                val iptv = runCatching { IptvSourceRepository.loadPublicGroups(this@MarmotLiveActivity) }
                    .onFailure { AppLog.w(TAG, "加载公开 IPTV 源失败: ${it.message}") }
                    .getOrDefault(emptyList())
                if (direct.isNotEmpty() || iptv.isNotEmpty()) {
                    IptvCacheStore.save(this@MarmotLiveActivity, customM3uUrl, direct, iptv)
                }
                direct to iptv
            }
            if ((directGroups.isNotEmpty() || publicGroups.isNotEmpty()) && !isFinishing && !isDestroyed) {
                val officialExisting = provinces.filter {
                    it.tag != TAG_FAVORITES && !it.tag.startsWith("iptv_") && !it.tag.startsWith("platform_")
                }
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
        lastVideoResBadge = ""
        lastVideoCodecBadge = ""
        currentDirectLineIndex = 0
        currentDirectReferer = null
        currentDirectOrigin = null
        currentDirectUserAgent = null
        exitSystemWebFallback()

        showBufferingIndicator(currentVod?.name)
        showCinemaOsd(vod)
        prefs.edit().putString(KEY_LAST_CHANNEL_URL, vod.url).apply()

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
                    hideBufferingIndicator()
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
            val baseUrl = "https://tv.cctv.com/live/$channelId/m/#livetelly-cctv-native"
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
        droppedFramesInWindow = 0
        lastDropWindowStartMs = System.currentTimeMillis()
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        val retryCount = if ((currentVod?.backupUrls?.size ?: 0) > 1) 1 else 2
        val loadErrorPolicy = DefaultLoadErrorHandlingPolicy(retryCount)
        val tsFlags = DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS or
            DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES
        val mediaSource = if (lower.contains(".m3u8") || lower.contains("hls") || lower.contains("/live.php")) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            HlsMediaSource.Factory(dataSourceFactory)
                .setExtractorFactory(DefaultHlsExtractorFactory(tsFlags, /* exposeCea608WhenPresent = */ true))
                .setAllowChunklessPreparation(false)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItemBuilder.build())
        } else {
            val extractorsFactory = DefaultExtractorsFactory().setTsExtractorFlags(tsFlags)
            DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItemBuilder.build())
        }

        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        mainHandler.postDelayed(bufferTimeoutRunnable, BUFFER_TIMEOUT_MS)
        showBufferingIndicator(currentVod?.name)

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
            hideBufferingIndicator()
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
            showBufferingIndicator(currentVod?.name)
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
                    hideBufferingIndicator()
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
        hideBufferingIndicator()
        binding.nativePlayerView.visibility = View.GONE
        binding.webviewWrapper.apply {
            alpha = 1f
            layoutParams = (layoutParams as ViewGroup.LayoutParams).apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = ViewGroup.LayoutParams.MATCH_PARENT
            }
        }
        val baseUrl = "https://tv.cctv.com/live/$channelId/m/#livetelly-cctv-native"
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
              <title>B视机直播 $channelId</title>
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
        binding.drawerChannelHeader.text = "${live.name} · ${live.vods.size}"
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
        hideCinemaOsd()
        binding.drawerGroupHeader.text = "B视机直播 · ${provinces.size} 组"
        binding.bufferingPill.alpha = 0f
        binding.menuContainer.visibility = View.VISIBLE
        currentVod?.let { currentProvinceIndex = it.tagIndex.coerceIn(0, provinces.lastIndex) }
        groupAdapter.currentSelected = currentProvinceIndex
        groupAdapter.submitList(provinces.toList()) {
            binding.groupList.scrollToPosition(currentProvinceIndex)
        }
        if (currentProvinceIndex < provinces.size) {
            val live = provinces[currentProvinceIndex]
            binding.drawerChannelHeader.text = "${live.name} · ${live.vods.size}"
            channelAdapter.currentPlayingUrl = currentVod?.url
            prefetchDrawerEpg(live.vods)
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
        binding.bufferingPill.alpha = 1f
    }

    // ==================== 画质 / 线路选择浮层（菜单键弹出） ====================

    private fun setupQualityMenu() {
        binding.qualityList.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.qualityContainer.setOnClickListener { hideQualityMenu() }
    }

    private fun showQualityMenu() {
        hideCinemaOsd()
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
        val recallItem = if (previousVod != null) {
            HzItem(
                name = "↩ 上一台：${previousVod!!.name.take(8)}",
                action = "__RECALL_PREVIOUS__",
                isCurrent = false,
                level = -101
            )
        } else null
        val decoderItem = HzItem(
            name = if (decoderSoftPreferred) "解码模式：软解兼容" else "解码模式：硬解优先",
            action = "__TOGGLE_DECODER_MODE__",
            isCurrent = decoderSoftPreferred,
            level = -102
        )
        val aspectItem = HzItem(
            name = "画面比例：${RESIZE_MODE_LABELS[resizeModeIndex]}",
            action = "__CYCLE_ASPECT_RATIO__",
            isCurrent = false,
            level = -102
        )
        val invertItem = HzItem(
            name = if (invertUpDown) "切台方向：反转" else "切台方向：正序",
            action = "__TOGGLE_INVERT_UP_DOWN__",
            isCurrent = false,
            level = -103
        )
        val speedTestItem = if (curVod != null && curVod.backupUrls.size > 1) {
            HzItem(
                name = "⚡ 测速优选线路",
                action = "__SPEED_TEST_LINES__",
                isCurrent = false,
                level = -104
            )
        } else null
        val autoSwitchItem = HzItem(
            name = if (autoSwitchEnabled) "卡顿自动切源：开" else "卡顿自动切源：关",
            action = "__TOGGLE_AUTO_SWITCH__",
            isCurrent = autoSwitchEnabled,
            level = -105
        )
        val qrUploadItem = HzItem(
            name = "📱 手机遥控 / 传源",
            action = "__LAN_QR_UPLOAD__",
            isCurrent = false,
            level = -106
        )
        val m3uItem = HzItem(
            name = "频道源订阅 (M3U)",
            action = "__MANAGE_M3U_SOURCE__",
            isCurrent = false,
            level = -108
        )
        val refreshItem = HzItem(
            name = "刷新频道源",
            action = "__REFRESH_PUBLIC_SOURCES__",
            isCurrent = false,
            level = -109
        )
        val cinemaItem = HzItem(
            name = if (currentCinemaMovie != null) "📺 返回电视直播" else "🎬 视界影院",
            action = if (currentCinemaMovie != null) "__EXIT_CINEMA__" else "__OPEN_CINEMA__",
            isCurrent = currentCinemaMovie != null,
            level = -109
        )
        val epgGuideItem = HzItem(
            name = "📅 今日节目单 / 回看",
            action = "__EPG_SCHEDULE__",
            isCurrent = false,
            level = -110
        )
        val groupMgrItem = HzItem(
            name = "📂 分组管理",
            action = "__MANAGE_GROUPS__",
            isCurrent = false,
            level = -111
        )
        val extraItems = buildList {
            if (curVod != null) add(favItem)
            if (speedTestItem != null) add(speedTestItem)
            add(autoSwitchItem)
            if (recallItem != null) add(recallItem)
            add(decoderItem)
            add(aspectItem)
            add(invertItem)
            add(qrUploadItem)
            add(cleanupItem)
            add(subItem)
            add(m3uItem)
            add(refreshItem)
            add(cinemaItem)
            add(epgGuideItem)
            add(groupMgrItem)
        }
        val items = baseItems + extraItems
        val currentIdx = if (baseItems.isNotEmpty()) provider.currentQualityIndex(baseItems) else 0
        isQualityMenuShowing = true
        binding.qualityContainer.visibility = View.VISIBLE
        binding.qualityList.adapter = QualityAdapter(items) { item ->
            when (item.action) {
                "__TOGGLE_FAVORITE__" -> currentVod?.let { toggleFavoriteForVod(it, fromDrawer = false) }
                "__CLEANUP_DEAD_LINKS__" -> runDeadLinkCleanupAsync(forceReprobe = true, silent = false)
                "__RECALL_PREVIOUS__" -> recallPreviousChannel()
                "__TOGGLE_DECODER_MODE__" -> toggleDecoderMode()
                "__CYCLE_ASPECT_RATIO__" -> cycleAspectRatio()
                "__TOGGLE_INVERT_UP_DOWN__" -> toggleInvertUpDown()
                "__TOGGLE_SUBTITLE__" -> toggleNativeSubtitles()
                "__SPEED_TEST_LINES__" -> runSpeedTestForCurrentChannel()
                "__TOGGLE_AUTO_SWITCH__" -> toggleAutoSwitchLine()
                "__LAN_QR_UPLOAD__" -> showLanQrUploadDialog()
                "__MANAGE_M3U_SOURCE__" -> showChannelM3uSourceDialog()
                "__REFRESH_PUBLIC_SOURCES__" -> refreshPublicSourcesAsync()
                "__OPEN_CINEMA__" -> showClassicCinemaDialog()
                "__EXIT_CINEMA__" -> exitCinemaModeToLive()
                "__EPG_SCHEDULE__" -> showEpgScheduleDialog()
                "__MANAGE_GROUPS__" -> showGroupManagerDialog()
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
        showCinemaOsd(next)
        mainHandler.removeCallbacks(switchChannelRunnable)
        mainHandler.postDelayed(switchChannelRunnable, 350)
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
                KeyEvent.KEYCODE_MENU -> { hideChannelMenu(); return true }
            }
            return super.dispatchKeyEvent(event)
        }
        if (isQualityMenuShowing) {
            when (keyCode) {
                KeyEvent.KEYCODE_MENU -> { hideQualityMenu(); return true }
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

        val digit = keyCodeToDigit(keyCode)
        if (digit != null) {
            handleNumberZapDigit(digit)
            return true
        }
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (currentCinemaMovie != null) {
                    val p = exoPlayer
                    if (p != null) {
                        if (p.isPlaying) {
                            p.pause()
                            saveCurrentCinemaProgress()
                            showCinemaVodOsd("已暂停  ·  OK 继续播放  ·  ←→ 快退/快进 15 秒")
                        } else {
                            p.play()
                            showCinemaVodOsd("正在播放  ·  OK 暂停  ·  ←→ 快退/快进 15 秒")
                        }
                    }
                } else if (numberZapBuffer.isNotEmpty()) {
                    commitNumberZap()
                } else {
                    showChannelMenu()
                }
                return true
            }
            KeyEvent.KEYCODE_INFO -> {
                if (currentCinemaMovie != null) {
                    val p = exoPlayer
                    val pos = p?.currentPosition ?: 0L
                    val dur = p?.duration ?: 0L
                    val curStr = VodProgressStore.formatDurationMs(pos)
                    val durStr = if (dur > 0L) VodProgressStore.formatDurationMs(dur) else "--:--"
                    showCinemaVodOsd("进度 $curStr / $durStr  ·  OK 暂停  ·  ←→ 跳转 15 秒")
                } else {
                    currentVod?.let { showCinemaOsd(it) }
                }
                return true
            }
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_SETTINGS -> { showQualityMenu(); return true }
            KeyEvent.KEYCODE_LAST_CHANNEL -> { recallPreviousChannel(); return true }
            KeyEvent.KEYCODE_GUIDE -> { showEpgScheduleDialog(); return true }
            KeyEvent.KEYCODE_BOOKMARK -> {
                currentVod?.let { toggleFavoriteForVod(it, fromDrawer = false) }
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> return goNext(if (invertUpDown) "down" else "up")
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> return goNext(if (invertUpDown) "up" else "down")
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (currentCinemaMovie != null) {
                    seekCinemaVodBy(-15_000L)
                    return true
                }
                return goNext("left")
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (currentCinemaMovie != null) {
                    seekCinemaVodBy(15_000L)
                    return true
                }
                return goNext("right")
            }

        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleBackAction() {
        when {
            isChannelMenuShowing -> hideChannelMenu()
            isQualityMenuShowing -> hideQualityMenu()
            binding.osdBar.visibility == View.VISIBLE -> hideCinemaOsd()
            currentCinemaMovie != null -> exitCinemaModeToLive()
            else -> {
                if (System.currentTimeMillis() - exitTime <= exitInterval) {
                    finish()
                } else {
                    exitTime = System.currentTimeMillis()
                    Toast.makeText(this, "再按一次退出B视机直播", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val hideOsdRunnable = Runnable { hideCinemaOsd() }
    private val commitNumberZapRunnable = Runnable { commitNumberZap() }

    private fun showBufferingIndicator(channelName: String?) {
        binding.bufferingPill.visibility = View.VISIBLE
        binding.progressBar.visibility = View.VISIBLE
        binding.videoCoverText.text = if (!channelName.isNullOrBlank()) "正在连接 $channelName..." else "正在缓冲..."
        binding.videoCoverText.visibility = View.VISIBLE
    }

    private fun hideBufferingIndicator() {
        binding.progressBar.visibility = View.GONE
        binding.videoCoverText.visibility = View.GONE
        binding.bufferingPill.visibility = View.GONE
    }

    private fun showCinemaOsd(vod: Vod) {
        if (isChannelMenuShowing) return
        mainHandler.removeCallbacks(hideOsdRunnable)
        val num = ChannelNumberIndex.numberOf(provinces, vod)
        binding.osdChannelNum.text = ChannelNumberIndex.formatNumber(num)
        binding.osdChannelName.text = vod.name
        val groupName = provinces.getOrNull(vod.tagIndex)?.name ?: "直播频道"
        val favSuffix = if (favoriteUrls.contains(vod.url)) "  ·  ★ 已收藏" else ""
        binding.osdChannelMeta.text = "$groupName$favSuffix"
        binding.osdClock.text = clockFormat.format(Date())

        if (lastVideoResBadge.isNotEmpty()) {
            binding.osdBadgeRes.text = lastVideoResBadge
            binding.osdBadgeRes.visibility = View.VISIBLE
        } else {
            binding.osdBadgeRes.visibility = View.GONE
        }
        if (lastVideoCodecBadge.isNotEmpty()) {
            binding.osdBadgeCodec.text = lastVideoCodecBadge
            binding.osdBadgeCodec.visibility = View.VISIBLE
        } else {
            binding.osdBadgeCodec.visibility = View.GONE
        }
        val totalLines = vod.backupUrls.size
        if (totalLines > 1) {
            binding.osdBadgeLine.text = "线路 ${currentDirectLineIndex + 1}/$totalLines"
            binding.osdBadgeLine.visibility = View.VISIBLE
        } else {
            binding.osdBadgeLine.visibility = View.GONE
        }

        if (binding.osdBar.visibility != View.VISIBLE) {
            binding.osdBar.alpha = 0f
            if (lastTrackedVod != null && lastTrackedVod?.url != vod.url) {
            previousVod = lastTrackedVod
        }
        lastTrackedVod = vod
        binding.osdBar.visibility = View.VISIBLE
        refreshOsdEpg(vod)
            binding.osdBar.animate().alpha(1f).setDuration(180L).start()
        }
        mainHandler.postDelayed(hideOsdRunnable, 3400L)
    }

    private fun hideCinemaOsd() {
        if (binding.osdBar.visibility == View.VISIBLE) {
            binding.osdBar.animate().alpha(0f).setDuration(200L).withEndAction {
                binding.osdBar.visibility = View.GONE
            }.start()
        }
    }

    private fun keyCodeToDigit(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> 0
        KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> 1
        KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> 2
        KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> 3
        KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> 4
        KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> 5
        KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> 6
        KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> 7
        KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> 8
        KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> 9
        else -> null
    }

    private fun handleNumberZapDigit(digit: Int) {
        if (numberZapBuffer.length >= 3) {
            numberZapBuffer.clear()
        }
        numberZapBuffer.append(digit)
        val num = numberZapBuffer.toString().toIntOrNull() ?: 0
        val matched = ChannelNumberIndex.findByNumber(provinces, num)
        binding.numberZapDigits.text = numberZapBuffer.toString().padStart(3, '0')
        binding.numberZapPreview.text = matched?.name ?: "无对应频道"
        binding.numberZapBox.visibility = View.VISIBLE
        mainHandler.removeCallbacks(commitNumberZapRunnable)
        mainHandler.postDelayed(commitNumberZapRunnable, 1400L)
    }

    private fun commitNumberZap() {
        mainHandler.removeCallbacks(commitNumberZapRunnable)
        val num = numberZapBuffer.toString().toIntOrNull() ?: 0
        numberZapBuffer.clear()
        binding.numberZapBox.visibility = View.GONE
        val target = ChannelNumberIndex.findByNumber(provinces, num)
        if (target != null) {
            currentVod = target
            playCurrent()
        } else if (num > 0) {
            Toast.makeText(this, "未找到 $num 号频道", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleInvertUpDown() {
        invertUpDown = !invertUpDown
        prefs.edit().putBoolean(KEY_INVERT_UP_DOWN, invertUpDown).apply()
        showLiveName(if (invertUpDown) "切台方向：反转（上键下一台）" else "切台方向：正序（下键下一台）")
    }

    private fun cycleAspectRatio() {
        resizeModeIndex = (resizeModeIndex + 1) % RESIZE_MODES.size
        binding.nativePlayerView.resizeMode = RESIZE_MODES[resizeModeIndex]
        prefs.edit().putInt(KEY_RESIZE_MODE, resizeModeIndex).apply()
        showLiveName("画面比例：${RESIZE_MODE_LABELS[resizeModeIndex]}")
    }

    /** 频道源订阅（M3U）管理弹窗（适配 Android TV 遥控器焦点的模态弹窗）。 */
    private fun showChannelM3uSourceDialog() {
        val currentUrl = IptvSourceRepository.getCustomM3uUrl(this)
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val textPrimary = Color.parseColor("#F5F7FA")
        val textSecondary = Color.parseColor("#A6B0C3")

        val dialog = AppCompatDialog(this, R.style.DialogTheme)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundResource(R.drawable.dialog_background)
        }

        root.addView(TextView(this).apply {
            text = "频道源订阅 (M3U)"
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "留空则使用内置精选源（央视/卫视/轮播/4K）；也可填入任意 M3U 订阅链接或家庭组播代理地址。"
            setTextColor(textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, dp(14))
        })

        val input = EditText(this).apply {
            setText(currentUrl)
            hint = "https://example.com/playlist.m3u"
            setTextColor(textPrimary)
            setHintTextColor(textSecondary)
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundResource(R.drawable.cell_setting_background)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        root.addView(input)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        }

        val btnDefault = TextView(this).apply {
            text = "恢复默认精选源"
            isFocusable = true
            isClickable = true
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(18), dp(10), dp(18), dp(10))
            setBackgroundResource(R.drawable.bg_menu_button)
            setOnClickListener {
                IptvSourceRepository.setCustomM3uUrl(this@MarmotLiveActivity, "")
                IptvCacheStore.clear(this@MarmotLiveActivity)
                Toast.makeText(this@MarmotLiveActivity, "已切回默认精选源，正在刷新频道...", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                refreshPublicSourcesAsync()
            }
        }
        val btnSave = TextView(this).apply {
            text = "保存并刷新"
            isFocusable = true
            isClickable = true
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(20), dp(10), dp(20), dp(10))
            setBackgroundResource(R.drawable.bg_menu_button)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(12) }
            setOnClickListener {
                val url = input.text?.toString()?.trim().orEmpty()
                if (url.isNotEmpty() && !url.startsWith("http://") && !url.startsWith("https://")) {
                    Toast.makeText(this@MarmotLiveActivity, "请输入以 http:// 或 https:// 开头的 M3U 地址", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                IptvSourceRepository.setCustomM3uUrl(this@MarmotLiveActivity, url)
                IptvCacheStore.clear(this@MarmotLiveActivity)
                val msg = if (url.isEmpty()) "已切回默认精选源，正在刷新..." else "已保存自定义 M3U 订阅，正在刷新..."
                Toast.makeText(this@MarmotLiveActivity, msg, Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                refreshPublicSourcesAsync()
            }
        }
        btnRow.addView(btnDefault)
        btnRow.addView(btnSave)
        root.addView(btnRow)

        dialog.setContentView(root)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setLayout(dp(620), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        dialog.show()
        btnSave.post { btnSave.requestFocus() }
    }

    override fun onPause() {
        super.onPause()
        saveCurrentCinemaProgress()
        mainHandler.removeCallbacks(teenModeTicker)
        mainHandler.removeCallbacks(stallWatchdogRunnable)
        ViewUtils.keepScreenOn(this, false)
        exoPlayer?.pause()
    }

    override fun onResume() {
        super.onResume()
        mainHandler.removeCallbacks(teenModeTicker)
        mainHandler.postDelayed(teenModeTicker, 15_000L)
        ViewUtils.keepScreenOn(this, true)
        exoPlayer?.play()
    }

    override fun onDestroy() {
        lanM3uServer?.stop()
        lanM3uServer = null
        epgFetchJob?.cancel()
        drawerEpgJob?.cancel()
        activityScope.cancel()
        mainHandler.removeCallbacks(switchChannelRunnable)
        mainHandler.removeCallbacks(sniffTimeoutRunnable)
        mainHandler.removeCallbacks(bufferTimeoutRunnable)
        mainHandler.removeCallbacks(noVideoWatchdogRunnable)
        mainHandler.removeCallbacks(stallWatchdogRunnable)
                mainHandler.removeCallbacksAndMessages(null)
        stopSnifferWebView()
        snifferWebView?.destroy()
        snifferWebView = null
        binding.nativePlayerView.player = null
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }

    // ==================== v1.2.0: EPG / 多线测速 / 开机自启 / 局域网扫码传源 ====================

    private fun refreshOsdEpg(vod: Vod) {
        epgFetchJob?.cancel()
        binding.osdEpgContainer.visibility = View.GONE
        val targetUrl = vod.url
        epgFetchJob = lifecycleScope.launch {
            val snap = withContext(Dispatchers.IO) {
                EpgRepository.fetchSnapshotSync(vod.name)
            }
            if (currentVod?.url != targetUrl) return@launch
            if (snap != null) {
                binding.osdEpgNow.text = "正在播出：${snap.current.title} (${snap.current.start}-${snap.current.end})"
                binding.osdEpgNext.text = snap.next?.let { "下一档：${it.title} (${it.start})" } ?: ""
                binding.osdEpgProgress.progress = snap.progressPercent
                binding.osdEpgContainer.visibility = View.VISIBLE
            } else {
                binding.osdEpgContainer.visibility = View.GONE
            }
        }
    }

    private fun toggleAutoSwitchLine() {
        autoSwitchEnabled = !autoSwitchEnabled
        getSharedPreferences("livetelly_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("auto_switch_line", autoSwitchEnabled)
            .apply()
        val label = if (autoSwitchEnabled) "卡顿自动切源：已开启" else "卡顿自动切源：已关闭"
        Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
    }

    private fun runSpeedTestForCurrentChannel() {
        val vod = currentVod ?: return
        val urls = vod.backupUrls
        if (urls.size <= 1) {
            Toast.makeText(this, "当前频道仅有 1 条线路", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "正在并发测速 ${urls.size} 条线路...", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val results = StreamSpeedTester.probeAll(urls, vod.urlUserAgents, vod.urlReferers)
            if (currentVod?.url != vod.url) return@launch
            val best = results.firstOrNull { it.reachable }
            if (best == null) {
                Toast.makeText(this@MarmotLiveActivity, "测速完成：暂未检测到更快可用线路", Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (best.index == currentDirectLineIndex) {
                Toast.makeText(this@MarmotLiveActivity, "当前已是最佳线路：线路 ${best.index + 1}（${best.latencyMs}ms）", Toast.LENGTH_SHORT).show()
            } else {
                currentDirectLineIndex = best.index
                val targetUrl = urls[best.index]
                val ua = vod.urlUserAgents[targetUrl] ?: currentDirectUserAgent
                val ref = vod.urlReferers[targetUrl] ?: currentDirectReferer
                shownBadgeForGen = -1
                Toast.makeText(this@MarmotLiveActivity, "已优选最快线路：线路 ${best.index + 1}（${best.latencyMs}ms）", Toast.LENGTH_SHORT).show()
                playNativeStream(
                    streamUrl = targetUrl,
                    referer = ref,
                    origin = currentDirectOrigin,
                    userAgent = ua
                )
            }
        }
    }

    private fun showLanQrUploadDialog() {
        lanM3uServer?.stop()
        val server = LanM3uServer(
            preferredPort = 8989,
            onUrlSubmitted = { url ->
                runOnUiThread {
                    IptvSourceRepository.setCustomM3uUrl(this, url)
                    Toast.makeText(this, "已收到手机推送的 M3U 订阅，正在刷新...", Toast.LENGTH_SHORT).show()
                    refreshPublicSourcesAsync()
                }
            },
            onM3uContentSubmitted = { rawM3u ->
                runOnUiThread {
                    IptvSourceRepository.saveUploadedM3uContent(this, rawM3u)
                    Toast.makeText(this, "已收到手机上传的 M3U 文件，正在刷新...", Toast.LENGTH_SHORT).show()
                    refreshPublicSourcesAsync()
                }
            },
            onResetRequested = {
                runOnUiThread {
                    IptvSourceRepository.setCustomM3uUrl(this, "")
                    Toast.makeText(this, "已恢复内置精选源，正在刷新...", Toast.LENGTH_SHORT).show()
                    refreshPublicSourcesAsync()
                }
            },
            onSearchChannels = { query ->
                val q = query.trim()
                val all = ChannelNumberIndex.allNumberedChannels(provinces)
                all.mapIndexedNotNull { idx, vod ->
                    val gName = provinces.getOrNull(vod.tagIndex)?.name ?: "直播"
                    if (q.isEmpty() || vod.name.contains(q, ignoreCase = true) || gName.contains(q, ignoreCase = true)) {
                        LanM3uServer.RemoteChannelItem(
                            num = idx + 1,
                            group = gName,
                            name = vod.name,
                            url = vod.url,
                            favorite = favoriteUrls.contains(vod.url)
                        )
                    } else null
                }
            },
            onPlayChannelUrl = { targetUrl ->
                val target = provinces.asSequence().flatMap { it.vods.asSequence() }.firstOrNull { it.url == targetUrl }
                if (target != null) {
                    runOnUiThread {
                        currentVod = target
                        playCurrent()
                    }
                    true
                } else false
            },
            onRemoteAction = { action ->
                when (action) {
                    "up" -> { runOnUiThread { goNext(if (invertUpDown) "down" else "up") }; true }
                    "down" -> { runOnUiThread { goNext(if (invertUpDown) "up" else "down") }; true }
                    "recall" -> { runOnUiThread { recallPreviousChannel() }; true }
                    "fav" -> { runOnUiThread { currentVod?.let { toggleFavoriteForVod(it, fromDrawer = false) } }; true }
                    else -> false
                }
            },
            onListSources = {
                LanM3uServer.RemoteSourcesState(
                    activeUrl = IptvSourceRepository.getCustomM3uUrl(this),
                    sources = IptvSourceRepository.listSavedSources(this)
                )
            },
            onDeleteSource = { delUrl ->
                IptvSourceRepository.removeSavedSource(this, delUrl)
            },
            onListGroups = {
                val hidden = GroupPreferenceStore.getHiddenGroups(this)
                val pinned = GroupPreferenceStore.getPinnedGroups(this)
                provinces.filter { it.tag != "btelly_favorites" }.map { g ->
                    LanM3uServer.RemoteGroupItem(
                        name = g.name,
                        count = g.vods.size,
                        hidden = hidden.contains(g.name),
                        pinned = pinned.contains(g.name)
                    )
                }
            },
            onToggleGroupAction = { action, gName ->
                when (action) {
                    "hide" -> { GroupPreferenceStore.toggleHiddenGroup(this, gName); runOnUiThread { applyGroupPrefsAndRefreshDrawer() }; true }
                    "pin" -> { GroupPreferenceStore.togglePinnedGroup(this, gName); runOnUiThread { applyGroupPrefsAndRefreshDrawer() }; true }
                    else -> false
                }
            },
            onExportBackup = { AppConfigBackup.exportJson(this) },
            onImportBackup = { json ->
                val ok = AppConfigBackup.importJson(this, json)
                if (ok) {
                    runOnUiThread {
                        Toast.makeText(this, "配置已从手机恢复，正在刷新...", Toast.LENGTH_SHORT).show()
                        refreshPublicSourcesAsync()
                    }
                }
                ok
            }
        )
        val port = runCatching { server.start() }.getOrDefault(-1)
        if (port <= 0) {
            Toast.makeText(this, "局域网服务启动失败", Toast.LENGTH_SHORT).show()
            return
        }
        lanM3uServer = server
        val lanIp = LanM3uServer.findLanIpv4()
        val accessUrl = "http://$lanIp:$port"

        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(48, 36, 48, 24)
        }
        val qrBitmap = QrCodeGenerator.createBitmap(accessUrl, 360)
        if (qrBitmap != null) {
            val iv = android.widget.ImageView(this).apply {
                setImageBitmap(qrBitmap)
                layoutParams = android.widget.LinearLayout.LayoutParams(360, 360)
            }
            container.addView(iv)
        }
        val urlTv = android.widget.TextView(this).apply {
            text = accessUrl
            textSize = 18f
            setTextColor(android.graphics.Color.parseColor("#38BDF8"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 24, 0, 8)
        }
        val hintTv = android.widget.TextView(this).apply {
            text = "手机与电视连接同一 Wi-Fi，扫码或浏览器打开上方地址即可推送 M3U 链接或上传本地 .m3u 文件"
            textSize = 13f
            setTextColor(android.graphics.Color.parseColor("#CBD5E1"))
            gravity = android.view.Gravity.CENTER
        }
        container.addView(urlTv)
        container.addView(hintTv)

        val dlg = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("📱 手机控制台（搜台 / 遥控 / 传源）")
            .setView(container)
            .setNegativeButton("关闭") { d, _ -> d.dismiss() }
            .create()
        dlg.setOnDismissListener {
            lanM3uServer?.stop()
            lanM3uServer = null
        }
        dlg.show()
    }

    private fun prefetchDrawerEpg(vods: List<Vod>) {
        drawerEpgJob?.cancel()
        val targets = vods.take(15).map { it.name }.distinct()
        if (targets.isEmpty()) return
        drawerEpgJob = lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                for (name in targets) {
                    if (EpgRepository.getCachedSnapshotNow(name) == null) {
                        EpgRepository.fetchSnapshotSync(name)
                    }
                }
            }
            if (isChannelMenuShowing) {
                channelAdapter.refreshEpgBadges()
            }
        }
    }

    private fun recallPreviousChannel() {
        val target = previousVod
        if (target == null) {
            Toast.makeText(this, "暂无上一个观看频道", Toast.LENGTH_SHORT).show()
            return
        }
        currentVod = target
        playCurrent()
    }

    private fun recoverCorruptedVideoDecoder(reason: String) {
        val vod = currentVod ?: return
        if (!decoderSoftPreferred && decoderRecoverAttemptsForGen >= 1) {
            decoderSoftPreferred = true
            Toast.makeText(this, "检测到硬件解码异常（$reason），已自动切换软解兼容模式", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "正在重置视频解码器（$reason）...", Toast.LENGTH_SHORT).show()
        }
        exoPlayer?.release()
        exoPlayer = null
        initNativePlayer()
        if (vod.isDirectStream) {
            val url = vod.backupUrls.getOrNull(currentDirectLineIndex) ?: vod.url
            playNativeStream(
                streamUrl = url,
                referer = vod.urlReferers[url] ?: currentDirectReferer,
                origin = currentDirectOrigin,
                userAgent = vod.urlUserAgents[url] ?: currentDirectUserAgent
            )
        } else {
            playCurrent()
        }
    }

    private fun toggleDecoderMode() {
        decoderSoftPreferred = !decoderSoftPreferred
        getSharedPreferences("livetelly_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("decoder_soft_preferred", decoderSoftPreferred)
            .apply()
        val label = if (decoderSoftPreferred) "已切换：软解兼容模式（正在重建播放器）" else "已切换：硬解优先模式（正在重建播放器）"
        Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
        exoPlayer?.release()
        exoPlayer = null
        initNativePlayer()
        currentVod?.let { playCurrent() }
    }

    // ==================== v1.5.0: 今日节目单与回看 / 分组隐藏置顶管理 ====================

    private fun showEpgScheduleDialog() {
        val vod = currentVod
        if (vod == null) {
            Toast.makeText(this, "当前未播放频道", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "正在获取 ${vod.name} 今日节目单...", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val programs = withContext(Dispatchers.IO) {
                EpgRepository.fetchDayProgramsSync(vod.name)
            }
            if (programs.isEmpty()) {
                Toast.makeText(this@MarmotLiveActivity, "${vod.name} 暂无今日 EPG 节目单", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val nowSnap = EpgRepository.getCachedSnapshotNow(vod.name)
            val labels = programs.map { p ->
                val isNow = nowSnap != null && p.start == nowSnap.current.start && p.title == nowSnap.current.title
                val prefix = if (isNow) "▶ [正在播出] " else "    "
                "$prefix${p.start}-${p.end}  ${p.title}"
            }.toTypedArray()

            val canCatchup = CatchupProtocol.supportsCatchup(vod)
            val titleSuffix = if (canCatchup) "（支持点击回看）" else "（仅预览）"
            androidx.appcompat.app.AlertDialog.Builder(this@MarmotLiveActivity)
                .setTitle("📅 ${vod.name} 今日节目单$titleSuffix")
                .setItems(labels) { _, which ->
                    val chosen = programs.getOrNull(which) ?: return@setItems
                    if (!canCatchup) {
                        Toast.makeText(this@MarmotLiveActivity, "当前直播源未提供 catchup 回看协议", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }
                    val baseUrl = vod.backupUrls.getOrNull(currentDirectLineIndex) ?: vod.url
                    val catchupUrl = CatchupProtocol.buildCatchupUrl(
                        baseUrl = baseUrl,
                        catchupMode = vod.catchupMode,
                        catchupSource = vod.catchupSource,
                        dateYmd = CatchupProtocol.todayYmd(),
                        startHhmm = chosen.start,
                        endHhmm = chosen.end
                    )
                    if (catchupUrl != null) {
                        Toast.makeText(this@MarmotLiveActivity, "正在回看：${chosen.title} (${chosen.start})", Toast.LENGTH_SHORT).show()
                        playNativeStream(
                            streamUrl = catchupUrl,
                            referer = vod.urlReferers[baseUrl] ?: currentDirectReferer,
                            origin = currentDirectOrigin,
                            userAgent = vod.urlUserAgents[baseUrl] ?: currentDirectUserAgent
                        )
                    }
                }
                .setNegativeButton("关闭", null)
                .show()
        }
    }

    private fun showGroupManagerDialog() {
        val nonFav = provinces.filter { it.tag != "btelly_favorites" }
        if (nonFav.isEmpty()) {
            Toast.makeText(this, "暂无可管理的频道分组", Toast.LENGTH_SHORT).show()
            return
        }
        val hidden = GroupPreferenceStore.getHiddenGroups(this)
        val pinned = GroupPreferenceStore.getPinnedGroups(this)
        val items = nonFav.map { g ->
            val flags = buildList {
                if (pinned.contains(g.name)) add("置顶")
                if (hidden.contains(g.name)) add("已隐藏")
            }.joinToString("/")
            if (flags.isNotEmpty()) "${g.name}（${g.vods.size}） [$flags]" else "${g.name}（${g.vods.size}）"
        }.toTypedArray()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("📂 频道分组管理（点击切换置顶/隐藏）")
            .setItems(items) { _, idx ->
                val g = nonFav.getOrNull(idx) ?: return@setItems
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(g.name)
                    .setItems(arrayOf(
                        if (pinned.contains(g.name)) "取消置顶" else "置顶该分组",
                        if (hidden.contains(g.name)) "取消隐藏" else "隐藏该分组"
                    )) { _, act ->
                        if (act == 0) {
                            val nowPin = GroupPreferenceStore.togglePinnedGroup(this, g.name)
                            Toast.makeText(this, if (nowPin) "已置顶：${g.name}" else "已取消置顶：${g.name}", Toast.LENGTH_SHORT).show()
                        } else {
                            val nowHide = GroupPreferenceStore.toggleHiddenGroup(this, g.name)
                            Toast.makeText(this, if (nowHide) "已隐藏：${g.name}" else "已恢复显示：${g.name}", Toast.LENGTH_SHORT).show()
                        }
                        applyGroupPrefsAndRefreshDrawer()
                    }
                    .setNegativeButton("取消", null)
                    .show()
            }
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun applyGroupPrefsAndRefreshDrawer() {
        val hidden = GroupPreferenceStore.getHiddenGroups(this)
        val pinned = GroupPreferenceStore.getPinnedGroups(this)
        val reordered = GroupPreferenceStore.applyPreferences(provinces.toList(), hidden, pinned)
        if (reordered.isNotEmpty()) {
            provinces.clear()
            provinces.addAll(reordered)
            provinces.forEachIndexed { gIdx, live ->
                live.index = gIdx
                live.vods.forEachIndexed { vIdx, vod ->
                    vod.tagIndex = gIdx
                    vod.detailIndex = vIdx
                }
            }
            groupAdapter.submitList(provinces.toList())
        }
    }

    // ==================== v1.6.0: 视界影院（公版经典电影点播） ====================

    private fun showClassicCinemaDialog(
        category: PublicDomainMovieRepository.CinemaCategory = lastCinemaCategory,
        searchKeyword: String = ""
    ) {
        lastCinemaCategory = category
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 20)
        }

        val catRow = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val catInner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        var activeDialog: androidx.appcompat.app.AlertDialog? = null

        PublicDomainMovieRepository.CinemaCategory.entries.forEach { cat ->
            val btn = android.widget.Button(this).apply {
                text = if (cat == category && searchKeyword.isBlank()) "● ${cat.label}" else cat.label
                isAllCaps = false
                textSize = 14f
                setOnClickListener {
                    activeDialog?.dismiss()
                    showClassicCinemaDialog(cat, "")
                }
            }
            catInner.addView(btn)
        }
        val searchBtn = android.widget.Button(this).apply {
            text = "🔍 搜片"
            isAllCaps = false
            textSize = 14f
            setOnClickListener {
                activeDialog?.dismiss()
                showCinemaSearchInputDialog()
            }
        }
        catInner.addView(searchBtn)
        catRow.addView(catInner)
        container.addView(catRow)

        val statusView = TextView(this).apply {
            text = if (searchKeyword.isNotBlank()) "正在检索公版影库：$searchKeyword ..." else "正在加载「${category.label}」公版经典片单..."
            setTextColor(Color.parseColor("#B0BEC5"))
            textSize = 13f
            setPadding(4, 14, 4, 10)
        }
        container.addView(statusView)

        val listView = android.widget.ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.52f).toInt()
            )
        }
        container.addView(listView)

        val titleText = if (searchKeyword.isNotBlank()) {
            "🎬 视界影院 · 搜索「$searchKeyword」"
        } else {
            "🎬 视界影院 · ${category.label}（公版免费经典）"
        }

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(titleText)
            .setView(container)
            .setNeutralButton("公开影视轮播源") { _, _ ->
                showPublicMovieM3uPresetDialog()
            }
            .setNegativeButton("关闭", null)
            .create()
        activeDialog = dialog
        dialog.show()

        lifecycleScope.launch {
            val movies = withContext(Dispatchers.IO) {
                PublicDomainMovieRepository.fetchCategoryMoviesSync(category, searchKeyword)
            }
            if (isFinishing || isDestroyed) return@launch
            if (movies.isEmpty()) {
                statusView.text = "未找到匹配影片，可切换其他分类或换个英文片名搜索"
                return@launch
            }
            statusView.text = "共 ${movies.size} 项内容（OK 直接点播/选集 · 播放中 ←→ 快退/快进 15 秒）"
            val labels = movies.map { m ->
                val yr = if (m.year.isNotBlank()) " (${m.year})" else ""
                val resumeMs = VodProgressStore.load(this@MarmotLiveActivity, m.identifier)
                val resumeTag = if (resumeMs > 0L) "  [续播 ${VodProgressStore.formatDurationMs(resumeMs)}]" else ""
                "🎬 ${m.title}$yr$resumeTag"
            }
            listView.adapter = android.widget.ArrayAdapter(
                this@MarmotLiveActivity,
                android.R.layout.simple_list_item_1,
                labels
            )
            listView.setOnItemClickListener { _, _, pos, _ ->
                val chosen = movies.getOrNull(pos) ?: return@setOnItemClickListener
                dialog.dismiss()
                if (chosen.sourceType == PublicDomainMovieRepository.SOURCE_CNTV_ALBUM) {
                    showCntvAlbumEpisodesDialog(chosen)
                } else {
                    playClassicCinemaMovie(chosen)
                }
            }
            listView.requestFocus()
        }
    }

    private fun showCinemaSearchInputDialog() {
        val input = EditText(this).apply {
            hint = "输入英文片名关键词，如 Chaplin / Holmes / SciFi"
            isSingleLine = true
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🔍 搜索视界影院（支持中文片名 / 纪录片 / 电视剧）")
            .setView(input)
            .setPositiveButton("搜索") { _, _ ->
                val kw = input.text?.toString()?.trim().orEmpty()
                if (kw.isNotEmpty()) {
                    showClassicCinemaDialog(PublicDomainMovieRepository.CinemaCategory.CN_MOVIE, kw)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showPublicMovieM3uPresetDialog() {
        val presets = listOf(
            "🎬 iptv-org 公开电影频道 (movies.m3u)" to "https://iptv-org.github.io/iptv/categories/movies.m3u",
            "🎞️ iptv-org 经典怀旧频道 (classic.m3u)" to "https://iptv-org.github.io/iptv/categories/classic.m3u",
            "🌍 iptv-org 纪录片频道 (documentary.m3u)" to "https://iptv-org.github.io/iptv/categories/documentary.m3u",
            "✨ iptv-org 动画频道 (animation.m3u)" to "https://iptv-org.github.io/iptv/categories/animation.m3u"
        )
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("一键订阅合法公开影视轮播源")
            .setItems(presets.map { it.first }.toTypedArray()) { _, which ->
                val (label, url) = presets[which]
                IptvSourceRepository.setCustomM3uUrl(this, url)
                Toast.makeText(this, "已订阅 $label，正在刷新频道...", Toast.LENGTH_SHORT).show()
                refreshPublicSourcesAsync()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showCntvAlbumEpisodesDialog(album: PublicDomainMovieRepository.ClassicMovie) {
        Toast.makeText(this, "正在加载《${album.title}》选集...", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val episodes = withContext(Dispatchers.IO) {
                PublicDomainMovieRepository.fetchCntvAlbumEpisodesSync(album.identifier)
            }
            if (isFinishing || isDestroyed) return@launch
            if (episodes.isEmpty()) {
                Toast.makeText(this@MarmotLiveActivity, "暂未获取到该剧集的分集列表，请换一部", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val labels = episodes.map { ep ->
                val dur = if (ep.runtime.isNotBlank()) "  [${ep.runtime}]" else ""
                "▶ ${ep.title}$dur"
            }.toTypedArray()
            androidx.appcompat.app.AlertDialog.Builder(this@MarmotLiveActivity)
                .setTitle("🎬 ${album.title}（共 ${episodes.size} 集）")
                .setItems(labels) { _, which ->
                    playClassicCinemaMovie(episodes[which])
                }
                .setNegativeButton("返回片库") { _, _ -> showClassicCinemaDialog(PublicDomainMovieRepository.CinemaCategory.CN_DRAMA) }
                .show()
        }
    }

    private fun playClassicCinemaMovie(movie: PublicDomainMovieRepository.ClassicMovie) {
        val isArchive = movie.sourceType == PublicDomainMovieRepository.SOURCE_ARCHIVE
        Toast.makeText(this, "正在解析片源：${movie.title} ...", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val streamUrl = withContext(Dispatchers.IO) {
                PublicDomainMovieRepository.resolvePlayableMp4UrlSync(movie)
            }
            if (isFinishing || isDestroyed) return@launch
            if (streamUrl.isNullOrBlank()) {
                val msg = if (isArchive) {
                    "海外公版片源连接超时，国内网络请切换「国内精选 / 央视热剧 / 纪录片库」"
                } else {
                    "该影片暂未解析到可播地址，请换一部"
                }
                Toast.makeText(this@MarmotLiveActivity, msg, Toast.LENGTH_LONG).show()
                return@launch
            }
            currentCinemaMovie = movie
            pendingVodSeekMs = VodProgressStore.load(this@MarmotLiveActivity, movie.identifier)
            activePlayGeneration++
            decoderRecoverAttemptsForGen = 0
            hideChannelMenu()
            hideQualityMenu()
            playNativeStream(
                streamUrl = streamUrl,
                referer = if (isArchive) "https://archive.org/" else "https://tv.cctv.com/",
                origin = if (isArchive) "https://archive.org" else "https://tv.cctv.com",
                userAgent = "Mozilla/5.0 (Linux; Android TV) BTelly/4.0.28"
            )
            val resumeHint = if (pendingVodSeekMs > 0L) {
                "已从 ${VodProgressStore.formatDurationMs(pendingVodSeekMs)} 续播"
            } else {
                "视界影院点播  ·  ←→ 快退/快进 15 秒  ·  OK 暂停"
            }
            showCinemaVodOsd(resumeHint)
        }
    }

    private fun seekCinemaVodBy(deltaMs: Long) {
        val p = exoPlayer ?: return
        val dur = p.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val next = (p.currentPosition + deltaMs).coerceIn(0L, dur)
        p.seekTo(next)
        saveCurrentCinemaProgress()
        val curStr = VodProgressStore.formatDurationMs(next)
        val durStr = if (p.duration > 0L) VodProgressStore.formatDurationMs(p.duration) else "--:--"
        showCinemaVodOsd("进度 $curStr / $durStr  ·  ←→ 每次跳转 15 秒")
    }

    private fun showCinemaVodOsd(subtitle: String) {
        val movie = currentCinemaMovie ?: return
        binding.osdChannelNum.text = "VOD"
        binding.osdChannelName.text = movie.title
        binding.osdChannelMeta.text = if (movie.year.isNotBlank()) "视界影院 · ${movie.year}" else "视界影院"
        binding.osdClock.text = clockFormat.format(Date())
        binding.osdBadgeRes.text = lastVideoResBadge.ifBlank { "MP4" }
        binding.osdBadgeRes.visibility = View.VISIBLE
        binding.osdBadgeCodec.text = lastVideoCodecBadge.ifBlank { "官方高清" }
        binding.osdBadgeCodec.visibility = View.VISIBLE
        binding.osdBadgeLine.visibility = View.GONE
        binding.osdEpgNow.text = subtitle
        binding.osdEpgNext.text = "按 BACK 返回电视直播  ·  按 MENU 切换影片"
        val p = exoPlayer
        if (p != null && p.duration > 0L) {
            val pct = ((p.currentPosition * 100L) / p.duration).toInt().coerceIn(0, 100)
            binding.osdEpgProgress.progress = pct
            binding.osdEpgProgress.visibility = View.VISIBLE
        } else {
            binding.osdEpgProgress.progress = 0
        }
        binding.osdEpgContainer.visibility = View.VISIBLE
        binding.osdBar.alpha = 1f
        binding.osdBar.visibility = View.VISIBLE
        mainHandler.removeCallbacks(hideOsdRunnable)
        mainHandler.postDelayed(hideOsdRunnable, 4_500L)
    }

    private fun saveCurrentCinemaProgress() {
        val movie = currentCinemaMovie ?: return
        val p = exoPlayer ?: return
        VodProgressStore.save(this, movie.identifier, p.currentPosition, p.duration)
    }

    private fun exitCinemaModeToLive() {
        saveCurrentCinemaProgress()
        currentCinemaMovie = null
        Toast.makeText(this, "已退出视界影院，返回电视直播", Toast.LENGTH_SHORT).show()
        if (currentVod != null) {
            playCurrent()
        }
    }
}
