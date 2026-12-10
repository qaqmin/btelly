// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.settings

import com.btelly.core.ui.motion.applyMinWindowAnim
import com.btelly.core.ui.motion.dismissWithMinAnim
import com.btelly.core.ui.motion.playMinContentEnter
import com.btelly.core.ui.motion.UiMinStyle
import com.btelly.core.common.format.NumberUtils
import com.btelly.core.ui.theme.AppIconManager
import com.btelly.core.ui.theme.resolveThemeColor
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.btelly.BuildConfig
import com.btelly.R
import com.btelly.core.common.media.VideoCodecSupport
import com.btelly.core.common.update.ApkUpdater
import com.btelly.databinding.FragmentSettingsBinding
import com.btelly.model.SettingModel
import com.btelly.model.SettingType
import com.btelly.ui.adapter.SettingAdapter
import com.btelly.ui.adapter.SettingSelectionDialogAdapter
import com.btelly.core.ui.base.BaseFragment
import com.btelly.core.ui.base.ScaledTextView
import com.btelly.core.ui.base.UiCardSize
import com.btelly.core.ui.base.UiDisplayMode
import com.btelly.core.ui.base.UiTextScale
import com.btelly.core.ui.decoration.LinearSpacingItemDecoration
import com.btelly.core.common.log.AppLog
import com.btelly.core.common.BrandGene
import com.btelly.core.common.cache.FileCacheManager
import com.btelly.core.common.settings.AppSettingsDataStore
import com.btelly.core.ui.image.ImageLoader
import com.btelly.core.ui.navigation.navigateBackFromUi
import com.btelly.core.ui.system.ScreenUtils
import com.btelly.feature.player.PlayerInstancePool
import com.btelly.feature.player.VideoPlayerViewModel
import com.btelly.feature.player.cache.PlayerMediaCache
import com.btelly.feature.player.sponsor.SponsorBlockRepository
import com.btelly.core.common.ext.normalizeDanmakuSmartFilterValue
import com.btelly.network.cookie.CookieManager
import com.btelly.ui.activity.MainActivity
import com.btelly.ui.activity.GaiaVgateActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.util.Locale

@Suppress("SpellCheckingInspection")
class SettingsFragment : BaseFragment<FragmentSettingsBinding>() {

    companion object {
        fun newInstance() = SettingsFragment()
        const val CATEGORY_COMMON = 0
        const val CATEGORY_PLAY = 1
        const val CATEGORY_DM = 2
        const val CATEGORY_DEVICE = 3
        const val CATEGORY_UI = 4
        const val CATEGORY_TEEN = 5

        private const val DEVICE_POSITION_VERSION = 0
        private const val DEVICE_POSITION_CHECK_UPDATE = 1
        private const val DEVICE_POSITION_DEVICE_MODEL = 2
        private const val DEVICE_POSITION_SYSTEM_VERSION = 3
        private const val DEVICE_POSITION_SDK_VERSION = 4
        private const val DEVICE_POSITION_CPU_ABI = 5
        private const val DEVICE_POSITION_SCREEN = 6
        private const val DEVICE_POSITION_CODEC = 7

        // 界面分类（P1-4 从通用设置拆出）：主题 / UI文字 / 卡片大小 / 显示模式 / Min化
        private const val UI_POSITION_THEME = 0
        private const val UI_POSITION_APP_ICON = 1
        private const val UI_POSITION_TEXT_SCALE = 2
        private const val UI_POSITION_CARD_SIZE = 3
        private const val UI_POSITION_DISPLAY_MODE = 4
        private const val UI_POSITION_MIN_STYLE = 5

        // 播放分类尾部（P1-4 电视直播合入）：CCTV 开关 + X5 内核替换
        private const val PLAYER_POSITION_HARDWARE_COMPAT = 16
        private const val PLAYER_POSITION_CCTV = 17
        private const val PLAYER_POSITION_CHANNEL_SOURCE = 18
        private const val PLAYER_POSITION_X5 = 19

        private const val KEY_CACHE_LIMIT = "cache_limit"
        private const val KEY_DEFAULT_START_PAGE = "default_start_page"
        private const val KEY_IMAGE_QUALITY = "image_quality"
        private const val KEY_THEME = "theme"
        private const val KEY_LIVE_ENTRY = "live_entry"
        private const val KEY_CCTV_LIVE_ENTRY = "cctv_live_entry"
        private const val KEY_MINOR_PROTECTION = "minor_protection"
        private const val KEY_WATCH_TIME_LIMIT = "teen_watch_limit_min"
        private const val KEY_REST_TIME_LIMIT = "teen_rest_limit_min"
        private const val KEY_PSAS_ENABLED = "teen_psas_enabled"
        private const val KEY_PSAS_INTERVAL = "teen_psas_interval_min"
        private const val KEY_DEFAULT_VIDEO_QUALITY = "default_video_quality"
        private const val KEY_DEFAULT_AUDIO_TRACK = "default_audio_track"
        private const val KEY_DEFAULT_PLAY_SPEED = "default_play_speed"
        private const val KEY_AFTER_PLAY = "after_play"
        private const val KEY_PLAY_FINISH_EXIT_PLAYER = "play_finish_exit_player"
        private const val KEY_VIDEO_CODEC = "video_codec"
        private const val KEY_SHOW_SUBTITLE_DEFAULT = "show_subtitle_default"
        private const val KEY_SUBTITLE_TEXT_SIZE = "subtitle_text_size"
        private const val KEY_SHOW_DEBUG = "show_debug"
        private const val KEY_SHOW_VIDEO_DETAIL = "show_video_detail"
        private const val KEY_SHOW_BOTTOM_PROGRESS_BAR = "show_bottom_progress_bar"
        private const val KEY_GIVE_COIN_NUMBER = "give_coin_number"
        private const val KEY_SHOW_NEXT_PREVIOUS = "show_next_previous"
        private const val KEY_SHOW_DM_SWITCH = "show_dm_switch"
        private const val KEY_DM_SWITCH = "dm_enable"
        private const val KEY_DM_ALPHA = "dm_alpha"
        private const val KEY_DM_TEXT_SIZE = "dm_text_size"
        private const val KEY_DM_SCREEN_AREA = "dm_area"
        private const val KEY_DM_SPEED = "dm_speed"
        private const val KEY_DM_TRACK_SPACING = "dm_track_spacing"
        private const val KEY_DM_ALLOW_TOP = "dm_allow_top"
        private const val KEY_DM_ALLOW_BOTTOM = "dm_allow_bottom"
        private const val KEY_DM_FILTER_WEIGHT = "dm_filter_weight"
        private const val KEY_DM_ALLOW_VIP_COLORFUL_DM = "dm_allow_vip_colorful_dm"
        private const val KEY_DM_MERGE_DUPLICATE = "dm_merge_duplicate"
        private const val KEY_DM_SMART_SHIELD = "dm_smart_shield"
        private const val KEY_GAIA_VGATE_V_VOUCHER = "gaia_vgate_v_voucher"
        private const val KEY_GAIA_VGATE_V_VOUCHER_SAVED_AT_MS = "gaia_vgate_v_voucher_saved_at_ms"
        private const val KEY_IPV4_ONLY = "ipv4_only"
        private const val KEY_DOUYIN_MODE = "douyin_mode"
        private const val KEY_RESUME_PLAYBACK = "resume_playback"
        private const val KEY_SPONSOR_BLOCK_ENABLED = "sponsor_block_enabled"
        private const val KEY_AUDIO_NORMALIZE = "audio_normalize"
        private const val KEY_SEAMLESS_QUALITY_SWITCH = "seamless_quality_switch"
        private const val COMMON_POSITION_RISK_CONTROL = 5
        private val DM_SMART_FILTER_OPTIONS = arrayOf("关", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10")

        /**
         * 青少年模式-单次观看时长/休息时长选项：0=不限制，1 分钟为测试用，之后步进 10 分钟，最长 120 分钟。
         * 1 分钟仅供功能自测，正式使用从 10 分钟起。
         */
        private val TEEN_TIME_OPTIONS = arrayOf("0", "1") + (10..120 step 10).map { it.toString() }
        private val TEEN_TIME_DISPLAY = TEEN_TIME_OPTIONS.copyOf().also { it[0] = "不限制" }

        // 顺序必须与 HomeFragmentStateAdapter.titles 一致（推荐/热门/排行榜/番剧/影视），
        // 下标即 getHomeDefaultStartPageIndex 的映射结果
        private val HOME_START_PAGE_OPTIONS = arrayOf("推荐", "热门", "排行榜", "番剧", "影视", "动态")
        private val DISPLAY_MODE_OPTIONS = arrayOf("电视", "车机")
    }

    private lateinit var commonSettings: MutableList<SettingModel>
    private lateinit var playerSettings: MutableList<SettingModel>
    private lateinit var dmSettings: MutableList<SettingModel>
    private lateinit var teenSettings: MutableList<SettingModel>
    private lateinit var uiSettings: MutableList<SettingModel>
    private val deviceSettings = mutableListOf<SettingModel>()
    private val appSettings: AppSettingsDataStore by inject()
    private val cookieManager: CookieManager by inject()

    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    private var downloadJob: Job? = null

    private sealed interface UpdateCheckState {
        data object Idle : UpdateCheckState
        data object Checking : UpdateCheckState
        data class Latest(val latestVersion: String) : UpdateCheckState
        data class UpdateAvailable(val latestVersion: String) : UpdateCheckState
        data class Error(val message: String) : UpdateCheckState
    }

    private lateinit var adapter: SettingAdapter
    private var currentCategory = -1
    private var categorySwitchVersion = 0
    private var shouldRequestInitialCategoryFocus = false

    private val gaiaVgateLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val gaiaVtoken = result.data?.getStringExtra(GaiaVgateActivity.EXTRA_GAIA_VTOKEN)
            if (!gaiaVtoken.isNullOrBlank()) {
                onGaiaVgateResult(gaiaVtoken)
            }
        }
    }

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentSettingsBinding {
        return FragmentSettingsBinding.inflate(inflater, container, false)
    }

    override fun initView() {
        binding.tvTitle.text = getString(R.string.setting)
        val showBack = UiDisplayMode.isCarMode
        binding.buttonBack.visibility = if (showBack) View.VISIBLE else View.GONE
        binding.buttonBack.isFocusable = showBack
        binding.buttonBack.setOnClickListener {
            navigateBackFromUi()
        }
        initSettings()
        setupRecyclerView()
        setupCategoryButtons()
        refreshInspectorDeviceStatus()
    }

    override fun initData() {
        shouldRequestInitialCategoryFocus = true
        showCategory(CATEGORY_COMMON)
        requestInitialCategoryFocus()
    }

    override fun onResume() {
        super.onResume()
        requestInitialCategoryFocus()
        updateRiskControlStatus()
    }

    private fun initSettings() {
        commonSettings = mutableListOf(
            SettingModel(getString(R.string.clear_cache), "0.0kb", SettingType.ACTION),
            SettingModel(getString(R.string.cache_limit), "200 MB", SettingType.CHOICE),
            SettingModel(getString(R.string.default_start_page), "热门", SettingType.CHOICE),
            SettingModel(getString(R.string.image_quality), "中尺寸", SettingType.CHOICE),
            SettingModel(getString(R.string.live_entry), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.risk_control_verify), "无", SettingType.CHOICE),
            SettingModel(getString(R.string.show_video_detail_page), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.give_coin_number), "2", SettingType.CHOICE),
            SettingModel(getString(R.string.ipv4_only), "开", SettingType.TOGGLE),
            SettingModel(getString(R.string.douyin_mode), "关", SettingType.TOGGLE)
        )

        // 界面分类（P1-4 从通用设置拆出）：主题 / UI文字大小 / 视频卡片大小 / 显示模式 / Min化
        uiSettings = mutableListOf(
            SettingModel(getString(R.string.theme), "黑色", SettingType.CHOICE),
            SettingModel(getString(R.string.app_icon), AppIconManager.currentStyle(requireContext()).displayName, SettingType.CHOICE),
            SettingModel(getString(R.string.ui_text_size), "标准", SettingType.CHOICE),
            SettingModel(getString(R.string.ui_card_size), "标准", SettingType.CHOICE),
            SettingModel(getString(R.string.display_mode), "电视", SettingType.CHOICE),
            SettingModel(
                getString(R.string.min_style),
                appSettings.getCachedString(UiMinStyle.KEY_MIN_STYLE, UiMinStyle.VALUE_ON)
                    ?: UiMinStyle.VALUE_ON
            , SettingType.CHOICE)
        )

        // 青少年模式分类：青少年保护开关 + 单次观看时长 + 休息时长 + 公益广告开关 + 公益广告间隔
        teenSettings = mutableListOf(
            SettingModel(getString(R.string.minor_protection), "开", SettingType.TOGGLE),
            SettingModel(getString(R.string.watch_time_limit), "不限制", SettingType.CHOICE),
            SettingModel(getString(R.string.rest_time_limit), "不限制", SettingType.CHOICE),
            SettingModel(getString(R.string.psas_enabled), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.psas_interval), "20分钟", SettingType.CHOICE)
        )

        playerSettings = mutableListOf(
            SettingModel(getString(R.string.default_video_quality), "1080P", SettingType.CHOICE),
            SettingModel(getString(R.string.default_audio_track), "192kbps", SettingType.CHOICE),
            SettingModel(getString(R.string.default_play_speed), "1.0", SettingType.CHOICE),
            SettingModel(getString(R.string.after_play), "播推荐视频", SettingType.CHOICE),
            SettingModel(getString(R.string.play_finish_exit_player), "开", SettingType.TOGGLE),
            SettingModel(getString(R.string.video_codec), "HEVC", SettingType.CHOICE),
            SettingModel(getString(R.string.show_subtitle_default), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.subtitle_text_size), "45", SettingType.CHOICE),
            SettingModel(getString(R.string.show_debug), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.show_bottom_progress_bar), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.show_next_previous), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.resume_playback), "开", SettingType.TOGGLE),
            SettingModel("空降助手", "关", SettingType.TOGGLE),
            SettingModel("音量均衡", "关", SettingType.TOGGLE),
            SettingModel("无缝切换清晰度", "关", SettingType.TOGGLE),
            SettingModel("播放器内核", "ExoPlayer", SettingType.CHOICE),
            SettingModel(
                "硬件兼容模式",
                com.btelly.core.common.media.DeviceHardwareProfile.formatSettingSummary(
                    com.btelly.core.common.media.HardwareCompatMode.AUTO
                ),
                SettingType.CHOICE
            ),
            // 电视直播合入播放分类（P1-4）：CCTV 开关 + X5 内核替换
            SettingModel(getString(R.string.cctv_live), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.channel_m3u_source), com.btelly.feature.marmot.iptv.IptvSourceRepository.formatSettingSummary(requireContext()), SettingType.CHOICE),
            SettingModel("X5内核替换", "未安装", SettingType.ACTION)
        )

        dmSettings = mutableListOf(
            SettingModel(getString(R.string.dm_switch), "开", SettingType.TOGGLE),
            SettingModel(getString(R.string.dm_alpha), "1.0", SettingType.CHOICE),
            SettingModel(getString(R.string.dm_text_size), "40", SettingType.CHOICE),
            SettingModel(getString(R.string.dm_screen_area), "1/2", SettingType.CHOICE),
            SettingModel(getString(R.string.dm_speed), "4", SettingType.CHOICE),
            SettingModel(getString(R.string.dm_track_spacing), "标准", SettingType.CHOICE),
            SettingModel(getString(R.string.dm_allow_top), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.dm_allow_bottom), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.dm_filter_weight), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.allow_vip_colorful_dm), "开", SettingType.TOGGLE),
            SettingModel(getString(R.string.dm_merge_duplicate), "开", SettingType.TOGGLE),
            SettingModel(getString(R.string.dm_smart_shield), "关", SettingType.TOGGLE),
            SettingModel(getString(R.string.show_dm_switch), "关", SettingType.TOGGLE),
            SettingModel("OpenGL 弹幕加速", "自动", SettingType.CHOICE)
        )

        deviceSettings.add(DEVICE_POSITION_VERSION, SettingModel("应用版本", BuildConfig.VERSION_NAME, SettingType.INFO))
        deviceSettings.add(DEVICE_POSITION_CHECK_UPDATE, SettingModel("检查更新", "点击检查", SettingType.ACTION))
        deviceSettings.add(DEVICE_POSITION_DEVICE_MODEL, SettingModel("设备型号", Build.MODEL, SettingType.INFO))
        deviceSettings.add(DEVICE_POSITION_SYSTEM_VERSION, SettingModel("系统版本", "Android ${Build.VERSION.RELEASE}", SettingType.INFO))
        deviceSettings.add(DEVICE_POSITION_SDK_VERSION, SettingModel("SDK版本", Build.VERSION.SDK_INT.toString(), SettingType.INFO))
        deviceSettings.add(DEVICE_POSITION_CPU_ABI, SettingModel("CPU架构", Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown", SettingType.INFO))
        deviceSettings.add(DEVICE_POSITION_SCREEN, SettingModel("屏幕分辨率", ScreenUtils.getRealScreenInfo(requireContext()).toString(), SettingType.INFO))
        deviceSettings.add(DEVICE_POSITION_CODEC, SettingModel("硬解支持", "", SettingType.INFO))

        // 作者与开源仓库：显眼位署名（B视机 by QAQMin / min09577），值取自 BrandGene 单一事实来源
        deviceSettings.add(
            SettingModel(
                "作者",
                "${BrandGene.AUTHOR_NAME} (${BrandGene.AUTHOR_ID})"
            , SettingType.INFO)
        )
        deviceSettings.add(SettingModel("开源仓库", BrandGene.REPO_URL.removePrefix("https://"), SettingType.INFO))

        commonSettings.add(SettingModel("日志记录", if (AppLog.isEnabled) "开" else "关", SettingType.TOGGLE))
        commonSettings.add(SettingModel("调试日志", "", SettingType.NAV))

        restoreSavedSettings()
        updateCacheSizeAsync()
        updateCodecSupportAsync()
    }

    private fun setupRecyclerView() {
        adapter = SettingAdapter(
            onItemClick = { position, item ->
                onSettingItemClick(position, item)
                updateInspectorForItem(item)
                refreshInspectorDeviceStatus()
            },
            onItemFocused = { _, item ->
                updateInspectorForItem(item)
            }
        )
        val layoutManager = createExtraSpaceLayoutManager(
            resources.getDimensionPixelSize(R.dimen.px200)
        )
        binding.recyclerViewSetting.layoutManager = layoutManager
        binding.recyclerViewSetting.adapter = adapter
        binding.recyclerViewSetting.itemAnimator = null
    }

    private fun updateInspectorForItem(item: SettingModel) {
        if (!isAdded || view == null) return
        binding.inspectorSettingTitle.text = item.title
        val currentVal = item.info.takeIf { it.isNotBlank() }?.let { "当前值：$it\n\n" }.orEmpty()
        val hint = when {
            item.title.contains("硬件兼容") -> "自动识别芯片平台与解码策略；弱板电视推荐保持「自动」以防止硬解丢帧。"
            item.title.contains("OpenGL") -> "高带宽设备启用 OpenGL 纹理图集单次绘制零 CPU 负担；弱板设备自动走优化版双层 Canvas 保护视频解码带宽。"
            item.title.contains("皮肤") || item.title.contains("主题") -> "支持 7 套影院深浅色主题，切换后全站玻璃浮层、聚焦发光环与氛围光自动同步。"
            item.title.contains("应用图标") -> "内置 6 款黑曜石影院自适应图标与 16:9 电视横幅，完美适配方形与圆形桌面，应用内徽标即时生效。"
            item.title.contains("显示模式") -> "电视模式隐藏手机风格返回键并优化遥控焦点；车机模式自动放大触控热区并保留触控返回。"
            item.title.contains("画质") || item.title.contains("编码") -> "设置默认视频分辨率与编码优先级（HEVC / AV1 / AVC），兼顾清晰度与硬件流畅度。"
            item.title.contains("弹幕") -> "实时调节弹幕密度、字号、速度、透明度与渲染引擎，不影响正在播放的视频流。"
            item.title.contains("青少年") -> "开启后可设置观看时长与内容过滤规则，保护未成年人观影健康。"
            else -> "按遥控器确认键可切换或调整此项设置，更改立即生效。"
        }
        binding.inspectorSettingDesc.text = currentVal + hint
    }

    private fun refreshInspectorDeviceStatus() {
        if (!isAdded || view == null) return
        val compatMode = com.btelly.core.common.media.HardwareCompatMode.fromSettingValue(
            appSettings.getCachedString("hardware_compat_mode", null)
        )
        val glPref = appSettings.getCachedString("dm_gl_accel", "自动")
        val hwLabel = com.btelly.core.common.media.DeviceHardwareProfile.formatSettingSummary(compatMode)
        val dmLabel = com.btelly.core.common.media.DeviceHardwareProfile.formatGlDanmakuSummary(glPref, compatMode)
        binding.inspectorDeviceStatus.text = "硬件分级：$hwLabel\n弹幕引擎：$dmLabel\n版本：v${BuildConfig.VERSION_NAME}"
    }

    private fun setupCategoryButtons() {
        binding.buttonSettingCommon.setOnClickListener { showCategory(CATEGORY_COMMON) }
        binding.buttonSettingPlay.setOnClickListener { showCategory(CATEGORY_PLAY) }
        binding.buttonSettingDm.setOnClickListener { showCategory(CATEGORY_DM) }
        binding.buttonSettingTeen.setOnClickListener { showCategory(CATEGORY_TEEN) }
        binding.buttonSettingDevice.setOnClickListener { showCategory(CATEGORY_DEVICE) }
        binding.buttonSettingUi.setOnClickListener { showCategory(CATEGORY_UI) }
    }

    private fun showCategory(category: Int) {
        if (currentCategory == category) {
            return
        }
        val previousCategory = currentCategory
        val animate = previousCategory != -1
        currentCategory = category
        updateCategorySelection(category)

        when (category) {
            CATEGORY_COMMON -> {
                showListCategory(commonSettings, animate)
            }
            CATEGORY_PLAY -> {
                showListCategory(playerSettings, animate)
            }
            CATEGORY_DM -> {
                showListCategory(dmSettings, animate)
            }
            CATEGORY_TEEN -> {
                showListCategory(teenSettings, animate)
            }
            CATEGORY_DEVICE -> {
                showListCategory(deviceSettings, animate)
            }
            CATEGORY_UI -> {
                showListCategory(uiSettings, animate)
            }
        }
    }

    private fun updateCategorySelection(category: Int) {
        binding.buttonSettingCommon.isSelected = category == CATEGORY_COMMON
        binding.buttonSettingPlay.isSelected = category == CATEGORY_PLAY
        binding.buttonSettingDm.isSelected = category == CATEGORY_DM
        binding.buttonSettingTeen.isSelected = category == CATEGORY_TEEN
        binding.buttonSettingDevice.isSelected = category == CATEGORY_DEVICE
        binding.buttonSettingUi.isSelected = category == CATEGORY_UI
        val buttons = listOf(
            binding.buttonSettingCommon,
            binding.buttonSettingPlay,
            binding.buttonSettingDm,
            binding.buttonSettingTeen,
            binding.buttonSettingDevice,
            binding.buttonSettingUi
        )
        buttons.forEach { button ->
            val selected = button.isSelected
            button.animate().cancel()
            button.animate()
                .scaleX(if (selected) 1.02f else 1f)
                .scaleY(if (selected) 1.02f else 1f)
                .setDuration(120L)
                .start()
        }
    }

    private fun onSettingItemClick(position: Int, item: SettingModel) {
        when (currentCategory) {
            CATEGORY_COMMON -> handleCommonSettingClick(position, item)
            CATEGORY_PLAY -> handlePlayerSettingClick(position, item)
            CATEGORY_DM -> handleDmSettingClick(position, item)
            CATEGORY_TEEN -> handleTeenSettingClick(position, item)
            CATEGORY_DEVICE -> handleDeviceSettingClick(position)
            CATEGORY_UI -> handleUiSettingClick(position)
        }
    }

    /**
     * 界面分类点击处理（P1-4 从通用设置拆出）：主题 / UI文字大小 / 视频卡片大小 / 显示模式 / Min化。
     */
    private fun handleUiSettingClick(position: Int) {
        when (position) {
            UI_POSITION_THEME -> showCommonChoiceDialog(
                uiSettings,
                position,
                KEY_THEME,
                resources.getStringArray(R.array.themes).drop(1).toTypedArray()
            )
            UI_POSITION_APP_ICON -> showAppIconPickerDialog()
            UI_POSITION_TEXT_SCALE -> showUiTextScaleDialog()
            UI_POSITION_CARD_SIZE -> showCardSizeChoiceDialog()
            UI_POSITION_DISPLAY_MODE -> showDisplayModeDialog()
            UI_POSITION_MIN_STYLE -> showMinStyleDialog()
        }
    }

    /** v4.0.6 内置 6 款自适应应用图标与 16:9 电视横幅可视化选择弹窗（2×3 网格，全遥控器方向键导航）。 */
    private fun showAppIconPickerDialog() {
        val ctx = requireContext()
        val current = AppIconManager.currentStyle(ctx)
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val textPrimary = ctx.resolveThemeColor(R.attr.tvTextPrimary)
        val textSecondary = ctx.resolveThemeColor(R.attr.tvTextSecondary)
        val accentColor = ctx.resolveThemeColor(R.attr.tvAccent)

        val dialog = AppCompatDialog(ctx, R.style.DialogTheme)
        val root = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundResource(R.drawable.dialog_background)
        }

        val titleView = android.widget.TextView(ctx).apply {
            text = "选择应用图标"
            setTextColor(textPrimary)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val subtitleView = android.widget.TextView(ctx).apply {
            text = "适配方形/圆形桌面与 16:9 电视横幅 · 应用内徽标即时生效，桌面图标稍后刷新"
            setTextColor(textSecondary)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, dp(4), 0, dp(16))
        }
        root.addView(titleView)
        root.addView(subtitleView)

        val styles = AppIconManager.AppIconStyle.entries
        val cols = 3
        var initialFocusView: View? = null

        for (rowIdx in 0 until ((styles.size + cols - 1) / cols)) {
            val row = android.widget.LinearLayout(ctx).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (rowIdx > 0) topMargin = dp(12)
                }
            }
            for (colIdx in 0 until cols) {
                val idx = rowIdx * cols + colIdx
                if (idx >= styles.size) break
                val style = styles[idx]
                val isSelected = (style == current)

                val card = android.widget.LinearLayout(ctx).apply {
                    orientation = android.widget.LinearLayout.VERTICAL
                    gravity = android.view.Gravity.CENTER_HORIZONTAL
                    isFocusable = true
                    isClickable = true
                    setPadding(dp(14), dp(14), dp(14), dp(12))
                    setBackgroundResource(R.drawable.cell_setting_background)
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        0,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        if (colIdx > 0) marginStart = dp(12)
                    }
                }

                val iconView = android.widget.ImageView(ctx).apply {
                    setImageResource(style.previewDrawableRes)
                    scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                    clipToOutline = true
                    outlineProvider = object : android.view.ViewOutlineProvider() {
                        override fun getOutline(v: View, outline: android.graphics.Outline) {
                            outline.setRoundRect(0, 0, v.width, v.height, dp(14).toFloat())
                        }
                    }
                    layoutParams = android.widget.LinearLayout.LayoutParams(dp(64), dp(64))
                }
                val nameView = android.widget.TextView(ctx).apply {
                    text = if (isSelected) "✓ ${style.displayName}" else style.displayName
                    setTextColor(if (isSelected) accentColor else textPrimary)
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    gravity = android.view.Gravity.CENTER
                    setPadding(0, dp(10), 0, dp(2))
                }
                val descView = android.widget.TextView(ctx).apply {
                    text = style.subtitle
                    setTextColor(textSecondary)
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    gravity = android.view.Gravity.CENTER
                    maxLines = 1
                }

                card.addView(iconView)
                card.addView(nameView)
                card.addView(descView)
                card.setOnClickListener {
                    if (style != AppIconManager.currentStyle(ctx)) {
                        val ok = AppIconManager.apply(ctx, style)
                        if (ok) {
                            updateSetting(uiSettings, UI_POSITION_APP_ICON, style.displayName)
                            Toast.makeText(ctx, "已切换为「${style.displayName}」，桌面图标稍后刷新", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(ctx, "切换图标失败，请稍后重试", Toast.LENGTH_SHORT).show()
                        }
                    }
                    dialog.dismiss()
                }
                if (isSelected) initialFocusView = card
                row.addView(card)
            }
            root.addView(row)
        }

        dialog.setContentView(root)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            setLayout(dp(640), android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        dialog.show()
        initialFocusView?.post { initialFocusView?.requestFocus() }
    }

    /** Min化 动画总开关：默认开；关闭后全站动效零动画直出。 */
    private fun showMinStyleDialog() {
        val saved = appSettings.getCachedString(UiMinStyle.KEY_MIN_STYLE, UiMinStyle.VALUE_ON)
            ?: UiMinStyle.VALUE_ON
        showChoiceDialog(
            uiSettings[UI_POSITION_MIN_STYLE].title,
            saved,
            arrayOf(UiMinStyle.VALUE_ON, UiMinStyle.VALUE_OFF)
        ) { value ->
            updateSetting(uiSettings, UI_POSITION_MIN_STYLE, value)
            appSettings.putStringAsync(UiMinStyle.KEY_MIN_STYLE, value)
            activity?.recreate()
        }
    }

    /** v4.0.13 频道源订阅（M3U）管理弹窗：支持切换默认精选源或填入任意自定义 M3U 订阅链接。 */
    private fun showChannelM3uSourceDialog() {
        val ctx = requireContext()
        val repo = com.btelly.feature.marmot.iptv.IptvSourceRepository
        val currentUrl = repo.getCustomM3uUrl(ctx)
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val textPrimary = ctx.resolveThemeColor(R.attr.tvTextPrimary)
        val textSecondary = ctx.resolveThemeColor(R.attr.tvTextSecondary)

        val dialog = AppCompatDialog(ctx, R.style.DialogTheme)
        val root = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundResource(R.drawable.dialog_background)
        }

        root.addView(android.widget.TextView(ctx).apply {
            text = "频道源订阅 (M3U)"
            setTextColor(textPrimary)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        root.addView(android.widget.TextView(ctx).apply {
            text = "留空则使用内置精选源（动画/电影轮播 + 纯 IPv4 频道）；也可填入任意 M3U 订阅链接或家庭组播代理地址。"
            setTextColor(textSecondary)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, dp(14))
        })

        val input = android.widget.EditText(ctx).apply {
            setText(currentUrl)
            hint = "https://example.com/playlist.m3u"
            setTextColor(textPrimary)
            setHintTextColor(textSecondary)
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundResource(R.drawable.cell_setting_background)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        root.addView(input)

        val btnRow = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.END
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        }

        val btnDefault = android.widget.TextView(ctx).apply {
            text = "恢复默认精选源"
            isFocusable = true
            isClickable = true
            setTextColor(textPrimary)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(18), dp(10), dp(18), dp(10))
            setBackgroundResource(R.drawable.bg_menu_button)
            setOnClickListener {
                repo.setCustomM3uUrl(ctx, "")
                updateSetting(playerSettings, PLAYER_POSITION_CHANNEL_SOURCE, repo.formatSettingSummary(ctx))
                Toast.makeText(ctx, "已切回默认精选源，下次进入「频道」自动刷新", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        val btnSave = android.widget.TextView(ctx).apply {
            text = "保存订阅"
            isFocusable = true
            isClickable = true
            setTextColor(textPrimary)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(20), dp(10), dp(20), dp(10))
            setBackgroundResource(R.drawable.bg_menu_button)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(12) }
            setOnClickListener {
                val url = input.text?.toString()?.trim().orEmpty()
                if (url.isNotEmpty() && !url.startsWith("http://") && !url.startsWith("https://")) {
                    Toast.makeText(ctx, "请输入以 http:// 或 https:// 开头的 M3U 地址", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                repo.setCustomM3uUrl(ctx, url)
                updateSetting(playerSettings, PLAYER_POSITION_CHANNEL_SOURCE, repo.formatSettingSummary(ctx))
                val msg = if (url.isEmpty()) "已切回默认精选源" else "已保存自定义 M3U 订阅，进入「频道」立即生效"
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        btnRow.addView(btnDefault)
        btnRow.addView(btnSave)
        root.addView(btnRow)

        dialog.setContentView(root)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            setLayout(dp(620), android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        dialog.show()
        btnSave.post { btnSave.requestFocus() }
    }

    /** 触发 X5 TBS 内核下载安装（复刻 APP 升级同款下载弹窗）。 */
    @android.annotation.SuppressLint("InflateParams")
    private fun startXdDownload() {
        val activity = activity ?: return
        val x5 = com.btelly.feature.marmot.x5.X5TbsDownloader

        // 已加载或已安装 → 无需重复操作
        if (x5.isX5Loaded(activity) || x5.isInstalled(activity)) {
            Toast.makeText(activity, "X5 内核已安装", Toast.LENGTH_SHORT).show()
            return
        }
        // 正在处理 → 提示等待
        if (x5.isBusy()) {
            Toast.makeText(activity, "正在处理中，请稍候...", Toast.LENGTH_SHORT).show()
            return
        }

        // —— 复刻 APP 升级下载弹窗（AppCompatDialog + ProgressBar + 进度文字 + 取消按钮）——
        val px40 = resources.getDimensionPixelSize(R.dimen.px40)
        val px35 = resources.getDimensionPixelSize(R.dimen.px35)
        val px20 = resources.getDimensionPixelSize(R.dimen.px20)
        val px18 = resources.getDimensionPixelSize(R.dimen.px18)
        val px14 = resources.getDimensionPixelSize(R.dimen.px14)
        val textColor = requireContext().resolveThemeColor(R.attr.tvTextPrimary)

        val dialog = androidx.appcompat.app.AppCompatDialog(requireContext(), R.style.DialogTheme)
        dialog.applyMinWindowAnim() // Min化：对话框弹簧呈现（电视模式零动画）
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        val root = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.dialog_background)
        }
        val titleView = ScaledTextView(requireContext()).apply {
            text = "正在下载 X5 内核"
            setTextColor(textColor); textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(px40, px35, px40, px20) }
        }
        root.addView(titleView)
        root.addView(android.view.View(requireContext()).apply {
            setBackgroundColor(0x1FFFFFFF)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                resources.getDimensionPixelSize(R.dimen.px2)
            ).apply { setMargins(px18, 0, px18, 0) }
        })
        val progressBar = android.widget.ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                resources.getDimensionPixelSize(R.dimen.px20)
            ).apply { setMargins(px40, px20, px40, 0) }
        }
        root.addView(progressBar)
        val progressText = ScaledTextView(requireContext()).apply {
            text = "连接中…"
            setTextColor(textColor); textSize = 11f
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(px40, px14, px40, 0) }
        }
        root.addView(progressText)
        val cancelButton = ScaledTextView(requireContext()).apply {
            text = "取消"; setTextColor(textColor); textSize = 12f
            setPadding(resources.getDimensionPixelSize(R.dimen.px16), px14, resources.getDimensionPixelSize(R.dimen.px16), px14)
            isClickable = true; isFocusable = true
            setBackgroundResource(R.drawable.bg_dialog_button)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(px18, px20, px18, px18); gravity = android.view.Gravity.END }
        }
        root.addView(cancelButton)
        dialog.setContentView(root)
        dialog.show()
        dialog.window?.setLayout(resources.getDimensionPixelSize(R.dimen.px800), ViewGroup.LayoutParams.WRAP_CONTENT)

        updateX5StatusItem("下载中...")

        // 启动下载（X5TbsDownloader 回调已切主线程）
        x5.download(activity, object : com.btelly.feature.marmot.x5.X5TbsDownloader.Callback {
            override fun onProgress(hint: String) {
                if (!isAdded) return
                progressText.text = hint
                // 解析百分比更新进度条
                Regex("(\\d+)%").find(hint)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { p ->
                    progressBar.isIndeterminate = false
                    progressBar.progress = p
                }
                updateX5StatusItem(hint)
            }
            override fun onComplete(success: Boolean, message: String) {
                if (!isAdded) return
                dialog.dismiss()
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
                updateX5StatusItem(if (success) "✓ 已安装（重启中）" else "安装失败，点击重试")
            }
        })

        cancelButton.setOnClickListener {
            dialog.dismiss()
            updateX5StatusItem("已取消")
        }
    }

    /** 更新 X5 设置项的子标题（显示状态/进度）。 */
    private fun updateX5StatusItem(status: String) {
        playerSettings.getOrNull(PLAYER_POSITION_X5)?.let { item ->
            item.info = status
            if (view != null && currentCategory == CATEGORY_PLAY) {
                binding.recyclerViewSetting.adapter?.notifyItemChanged(PLAYER_POSITION_X5)
            }
        }
    }

    /** 恢复 X5 设置项状态（进设置页时刷新）。 */
    private fun updateX5Status() {
        val activity = activity ?: return
        val x5 = com.btelly.feature.marmot.x5.X5TbsDownloader
        // 已安装 → 直播用 X5（installLocalTbsCore 成功后直接 new X5 WebView，不查 canLoadX5）
        val status = when {
            x5.isInstalled(activity) -> "✓ 已安装（直播用 X5 内核）"
            x5.isDownloaded(activity) -> "已下载，点击安装"
            else -> "未安装"
        }
        updateX5StatusItem(status)
    }

    private fun handleCommonSettingClick(position: Int, @Suppress("UNUSED_PARAMETER") item: SettingModel) {
        when (position) {
            0 -> clearCache()
            1 -> showCacheLimitDialog()
            2 -> showCommonChoiceDialog(commonSettings, position, KEY_DEFAULT_START_PAGE, HOME_START_PAGE_OPTIONS)
            3 -> showCommonChoiceDialog(commonSettings, position, KEY_IMAGE_QUALITY, arrayOf("低尺寸", "中尺寸", "高尺寸"))
            4 -> toggleSetting(commonSettings, 4, KEY_LIVE_ENTRY) { value ->
                appSettings.putStringAsync(KEY_LIVE_ENTRY, value)
                val activity = activity as? MainActivity
                activity?.applyLiveEntryVisibility()
            }
            5 -> showRiskControlDialog()
            6 -> toggleSetting(commonSettings, 6, KEY_SHOW_VIDEO_DETAIL)
            7 -> showCommonChoiceDialog(commonSettings, position, KEY_GIVE_COIN_NUMBER, arrayOf("1", "2"))
            8 -> toggleSetting(commonSettings, 8, KEY_IPV4_ONLY)
            9 -> toggleSetting(commonSettings, 9, KEY_DOUYIN_MODE)
            commonSettings.lastIndex - 1 -> {
                val newValue = if (AppLog.isEnabled) "关" else "开"
                AppLog.setEnabled(newValue == "开")
                updateSetting(commonSettings, position, newValue)
                Toast.makeText(requireContext(), "日志记录：$newValue", Toast.LENGTH_SHORT).show()
            }
            commonSettings.lastIndex -> {
                if (item.title == "调试日志") {
                    val activity = activity as? MainActivity
                    activity?.openOverlayFragment(DebugLogFragment.newInstance(), "debug_log")
                }
            }
        }
    }

    private fun handlePlayerSettingClick(position: Int, @Suppress("UNUSED_PARAMETER") item: SettingModel) {
        when (position) {
            0 -> showPlayerChoiceDialog(position, KEY_DEFAULT_VIDEO_QUALITY, arrayOf("自动", "8K", "杜比视界", "HDR Vivid", "HDR", "4K", "1080P60", "1080P+", "智能修复", "1080P", "720P60", "720P", "480P", "360P", "240P"))
            1 -> showPlayerChoiceDialog(position, KEY_DEFAULT_AUDIO_TRACK, arrayOf("192kbps", "132kbps", "64kbps", "杜比全景声", "Hi-Res无损"))
            2 -> showPlayerChoiceDialog(position, KEY_DEFAULT_PLAY_SPEED, arrayOf("0.25", "0.5", "0.75", "1.0", "1.25", "1.5", "2.0"))
            3 -> showPlayerChoiceDialog(position, KEY_AFTER_PLAY, arrayOf("什么都不做", "播推荐视频", "播列表中的下一个", "播放合集中的下一个"))
            4 -> toggleSetting(playerSettings, 4, KEY_PLAY_FINISH_EXIT_PLAYER)
            5 -> showPlayerChoiceDialog(position, KEY_VIDEO_CODEC, arrayOf("AVC", "HEVC", "AV1"))
            6 -> toggleSetting(playerSettings, 6, KEY_SHOW_SUBTITLE_DEFAULT)
            7 -> showPlayerChoiceDialog(position, KEY_SUBTITLE_TEXT_SIZE, arrayOf("35", "40", "45", "50", "55", "60"))
            8 -> toggleSetting(playerSettings, 8, KEY_SHOW_DEBUG)
            9 -> toggleSetting(playerSettings, 9, KEY_SHOW_BOTTOM_PROGRESS_BAR)
            10 -> toggleSetting(playerSettings, 10, KEY_SHOW_NEXT_PREVIOUS)
            11 -> toggleSetting(playerSettings, 11, KEY_RESUME_PLAYBACK)
            12 -> toggleSponsorBlock()
            13 -> toggleSetting(playerSettings, 13, KEY_AUDIO_NORMALIZE)
            14 -> toggleSetting(playerSettings, 14, KEY_SEAMLESS_QUALITY_SWITCH)
            15 -> showPlayerChoiceDialog(
                position,
                com.btelly.feature.player.engine.PlayerEngineKind.KEY_PLAYER_ENGINE,
                arrayOf("ExoPlayer", "IjkPlayer")
            )
            PLAYER_POSITION_HARDWARE_COMPAT -> {
                val currentMode = com.btelly.core.common.media.HardwareCompatMode.fromSettingValue(
                    appSettings.getCachedString(com.btelly.core.common.media.HardwareCompatMode.KEY_HARDWARE_COMPAT_MODE)
                )
                showChoiceDialog(
                    playerSettings[PLAYER_POSITION_HARDWARE_COMPAT].title,
                    currentMode.settingValue,
                    com.btelly.core.common.media.HardwareCompatMode.CHOICE_VALUES
                ) { value ->
                    val selectedMode = com.btelly.core.common.media.HardwareCompatMode.fromSettingValue(value)
                    com.btelly.feature.player.settings.PlayerSettingsStore.saveHardwareCompatMode(selectedMode)
                    updateSetting(
                        playerSettings,
                        PLAYER_POSITION_HARDWARE_COMPAT,
                        com.btelly.core.common.media.DeviceHardwareProfile.formatSettingSummary(selectedMode)
                    )
                    // 同步刷新弹幕分类中「OpenGL 弹幕加速」的自动联动副标题
                    val glPref = appSettings.getCachedString(com.btelly.feature.player.danmaku.DanmakuView.KEY_DM_GL_RENDERER)
                    dmSettings.getOrNull(13)?.info =
                        com.btelly.core.common.media.DeviceHardwareProfile.formatGlDanmakuSummary(glPref, selectedMode)
                }
            }
            // 电视直播合入播放分类（P1-4）
            PLAYER_POSITION_CCTV -> toggleSetting(playerSettings, PLAYER_POSITION_CCTV, KEY_CCTV_LIVE_ENTRY) { value ->
                appSettings.putStringAsync(KEY_CCTV_LIVE_ENTRY, value)
                val activity = activity as? MainActivity
                activity?.applyCctvLiveEntryVisibility()
            }
            PLAYER_POSITION_CHANNEL_SOURCE -> showChannelM3uSourceDialog()
            PLAYER_POSITION_X5 -> startXdDownload()
        }
    }

    private fun handleDmSettingClick(position: Int, @Suppress("UNUSED_PARAMETER") item: SettingModel) {
        when (position) {
            0 -> toggleSetting(dmSettings, 0, KEY_DM_SWITCH) { value ->
                appSettings.putStringAsync(KEY_DM_SWITCH, value)
            }
            1 -> showDmChoiceDialog(position, KEY_DM_ALPHA, arrayOf("0.1", "0.2", "0.3", "0.4", "0.5", "0.6", "0.7", "0.8", "0.9", "1.0"))
            2 -> showDmChoiceDialog(position, KEY_DM_TEXT_SIZE, Array(71) { (30 + it).toString() })
            3 -> showDmChoiceDialog(position, KEY_DM_SCREEN_AREA, arrayOf("1/8", "1/6", "1/4", "1/2", "3/4", "全屏"))
            4 -> showDmChoiceDialog(position, KEY_DM_SPEED, arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9"))
            5 -> showDmChoiceDialog(position, KEY_DM_TRACK_SPACING, arrayOf("紧凑", "标准", "宽松", "特宽"))
            6 -> toggleSetting(dmSettings, 6, KEY_DM_ALLOW_TOP) { value ->
                appSettings.putStringAsync(KEY_DM_ALLOW_TOP, value)
            }
            7 -> toggleSetting(dmSettings, 7, KEY_DM_ALLOW_BOTTOM) { value ->
                appSettings.putStringAsync(KEY_DM_ALLOW_BOTTOM, value)
            }
            8 -> showDmChoiceDialog(position, KEY_DM_FILTER_WEIGHT, DM_SMART_FILTER_OPTIONS)
            9 -> toggleSetting(dmSettings, 9, KEY_DM_ALLOW_VIP_COLORFUL_DM) { value ->
                appSettings.putStringAsync(KEY_DM_ALLOW_VIP_COLORFUL_DM, value)
            }
            10 -> toggleSetting(dmSettings, 10, KEY_DM_MERGE_DUPLICATE) { value ->
                appSettings.putStringAsync(KEY_DM_MERGE_DUPLICATE, value)
            }
            11 -> toggleSetting(dmSettings, 11, KEY_DM_SMART_SHIELD) { value ->
                appSettings.putStringAsync(KEY_DM_SMART_SHIELD, value)
            }
            12 -> toggleSetting(dmSettings, 12, KEY_SHOW_DM_SWITCH)
            13 -> {
                val glKey = com.btelly.feature.player.danmaku.DanmakuView.KEY_DM_GL_RENDERER
                val currentNorm = com.btelly.core.common.media.DeviceHardwareProfile.normalizeGlDanmakuPref(
                    appSettings.getCachedString(glKey)
                )
                showChoiceDialog(
                    dmSettings[13].title,
                    currentNorm,
                    arrayOf("自动", "开", "关")
                ) { value ->
                    appSettings.putStringAsync(glKey, value)
                    val compatMode = com.btelly.core.common.media.HardwareCompatMode.fromSettingValue(
                        appSettings.getCachedString(com.btelly.core.common.media.HardwareCompatMode.KEY_HARDWARE_COMPAT_MODE)
                    )
                    updateSetting(
                        dmSettings,
                        13,
                        com.btelly.core.common.media.DeviceHardwareProfile.formatGlDanmakuSummary(value, compatMode)
                    )
                }
            }
        }
    }

    private fun handleDeviceSettingClick(position: Int) {
        when (position) {
            DEVICE_POSITION_CHECK_UPDATE -> checkForUpdate()
        }
    }

    /**
     * 青少年模式分类点击处理。
     *
     * 2026-09-24 起改为直接操作、不再有验证门：本应用用户群体以会折腾的年轻人为主，
     * 青少年模式本质是合规摆设，原验证彩蛋（魂斗罗秘籍）既无识别度又形同虚设，已移除。
     * 开关/时长/间隔全部即点即生效（toggleSetting 直改，无二次确认）。
     */
    private fun handleTeenSettingClick(position: Int, @Suppress("UNUSED_PARAMETER") item: SettingModel) {
        when (position) {
            // 0: 青少年保护开关（从通用设置迁移）
            0 -> toggleSetting(teenSettings, 0, KEY_MINOR_PROTECTION) { value ->
                appSettings.putStringAsync(KEY_MINOR_PROTECTION, value)
                val activity = activity as? MainActivity
                activity?.applyCategoryEntryVisibility()
            }
            // 1: 单次观看时长（0=不限制，步进10分钟）
            1 -> showTeenTimeChoiceDialog(position, KEY_WATCH_TIME_LIMIT)
            // 2: 休息时长（0=不限制，步进10分钟；为0则整个时间限制关闭）
            2 -> showTeenTimeChoiceDialog(position, KEY_REST_TIME_LIMIT)
            // 3: 公益广告开关
            3 -> toggleSetting(teenSettings, 3, KEY_PSAS_ENABLED) { value ->
                appSettings.putStringAsync(KEY_PSAS_ENABLED, value)
                com.btelly.core.common.content.TeenModeTimer.resetForLimitChange()
            }
            // 4: 公益广告间隔（步进10分钟，必须 < 观看上限）
            4 -> showPsasIntervalChoiceDialog(position)
        }
    }

    /** 公益广告间隔选择：与休息计时独立，间隔可任意设置（0=不播）。 */
    private fun showPsasIntervalChoiceDialog(position: Int) {
        showChoiceDialog(
            title = teenSettings[position].title,
            currentValue = teenSettings[position].info,
            options = TEEN_TIME_DISPLAY
        ) { selected ->
            val index = TEEN_TIME_DISPLAY.indexOf(selected).coerceAtLeast(0)
            val rawValue = TEEN_TIME_OPTIONS[index]
            updateSetting(teenSettings, position, selected)
            appSettings.putStringAsync(KEY_PSAS_INTERVAL, rawValue)
            com.btelly.core.common.content.TeenModeTimer.resetForLimitChange()
            Toast.makeText(requireContext(), "${teenSettings[position].title}：$selected", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showTeenTimeChoiceDialog(position: Int, key: String) {
        showChoiceDialog(
            title = teenSettings[position].title,
            currentValue = teenSettings[position].info,
            options = TEEN_TIME_DISPLAY
        ) { selected ->
            // 把显示值映射回数字字符串存储（"不限制" → "0"）
            val index = TEEN_TIME_DISPLAY.indexOf(selected).coerceAtLeast(0)
            val rawValue = TEEN_TIME_OPTIONS[index]
            updateSetting(teenSettings, position, selected)
            appSettings.putStringAsync(key, rawValue)
            // 改时长设置：清掉累计观看时长与休息戳，避免脏状态
            com.btelly.core.common.content.TeenModeTimer.resetForLimitChange()
            Toast.makeText(
                requireContext(),
                "${teenSettings[position].title}：$selected",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /** 恢复青少年模式时长选项显示（数字 → "不限制"/"X 分钟"）。 */
    private fun restoreTeenTimeLimits() {
        val watchRaw = appSettings.getCachedString(KEY_WATCH_TIME_LIMIT)
        val restRaw = appSettings.getCachedString(KEY_REST_TIME_LIMIT)
        teenSettings.getOrNull(1)?.info = formatTeenTimeDisplay(watchRaw)
        teenSettings.getOrNull(2)?.info = formatTeenTimeDisplay(restRaw)
        // 公益广告开关 + 间隔
        teenSettings.getOrNull(3)?.info = appSettings.getCachedString(KEY_PSAS_ENABLED) ?: "关"
        teenSettings.getOrNull(4)?.info = formatTeenTimeDisplay(
            appSettings.getCachedString(KEY_PSAS_INTERVAL) ?: "20"
        )
    }

    private fun formatTeenTimeDisplay(raw: String?): String {
        val idx = TEEN_TIME_OPTIONS.indexOf(raw?.trim())
        if (idx < 0) return "不限制"
        val value = TEEN_TIME_OPTIONS[idx].toIntOrNull() ?: 0
        return if (value == 0) "不限制" else "${value}分钟"
    }

    private var cachedReleaseInfo: ApkUpdater.ReleaseInfo? = null

    private fun checkForUpdate() {
        val cooldown = ApkUpdater.cooldownLeftMs()
        if (cooldown > 0) {
            Toast.makeText(requireContext(), "请稍后再试", Toast.LENGTH_SHORT).show()
            return
        }
        ApkUpdater.markStarted()
        updateCheckState.value = UpdateCheckState.Checking
        updateUpdateEntry()

        updateScope.launch {
            try {
                val releaseInfo = ApkUpdater.fetchLatestRelease()
                cachedReleaseInfo = releaseInfo
                if (ApkUpdater.isRemoteNewer(releaseInfo.versionName)) {
                    updateCheckState.value = UpdateCheckState.UpdateAvailable(releaseInfo.versionName)
                    updateUpdateEntry()
                    showUpdateConfirmDialog(releaseInfo)
                } else {
                    updateCheckState.value = UpdateCheckState.Latest(releaseInfo.versionName)
                    updateUpdateEntry()
                }
            } catch (e: Exception) {
                AppLog.e("SettingsFragment", "check update failed", e)
                val msg = e.message ?: "未知错误"
                updateCheckState.value = UpdateCheckState.Error(msg)
                updateUpdateEntry()
                Toast.makeText(requireContext(), "检查失败：$msg", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateUpdateEntry() {
        if (!isAdded) return
        val info = when (val state = updateCheckState.value) {
            is UpdateCheckState.Idle -> "点击检查"
            is UpdateCheckState.Checking -> "检查中…"
            is UpdateCheckState.Latest -> "已是最新版（${state.latestVersion}）"
            is UpdateCheckState.UpdateAvailable -> "新版本 ${state.latestVersion}"
            is UpdateCheckState.Error -> "检查失败"
        }
        deviceSettings.getOrNull(DEVICE_POSITION_CHECK_UPDATE)?.info = info
        if (currentCategory == CATEGORY_DEVICE) {
            adapter.notifyItemChanged(DEVICE_POSITION_CHECK_UPDATE)
        }
    }

    private fun showUpdateConfirmDialog(releaseInfo: ApkUpdater.ReleaseInfo) {
        val px40 = resources.getDimensionPixelSize(R.dimen.px40)
        val px35 = resources.getDimensionPixelSize(R.dimen.px35)
        val px20 = resources.getDimensionPixelSize(R.dimen.px20)
        val px18 = resources.getDimensionPixelSize(R.dimen.px18)
        val px16 = resources.getDimensionPixelSize(R.dimen.px16)
        val px14 = resources.getDimensionPixelSize(R.dimen.px14)
        val px10 = resources.getDimensionPixelSize(R.dimen.px10)
        val textColor = requireContext().resolveThemeColor(R.attr.tvTextPrimary)

        val dialog = AppCompatDialog(requireContext(), R.style.DialogTheme)
        dialog.applyMinWindowAnim() // Min化：对话框弹簧呈现（电视模式零动画）
        dialog.setCanceledOnTouchOutside(true)

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.dialog_background)
            isClickable = true
            isFocusable = false
            isFocusableInTouchMode = false
            setOnClickListener { dialog.dismiss() }
        }

        root.addView(ScaledTextView(requireContext()).apply {
            text = "发现新版本"
            setTextColor(textColor)
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px35, px40, px20)
            layoutParams = lp
        })

        root.addView(View(requireContext()).apply {
            setBackgroundColor(0x1FFFFFFF)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.px2))
            lp.setMargins(px18, 0, px18, 0)
            layoutParams = lp
        })

        root.addView(ScaledTextView(requireContext()).apply {
            text = "更新渠道：${releaseInfo.channel.label}（GitHub / Codeberg 双通道检测，取最新版）"
            setTextColor(textColor)
            textSize = 12f
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px18, px40, px10)
            layoutParams = lp
        })

        root.addView(ScaledTextView(requireContext()).apply {
            val notes = if (releaseInfo.releaseNotes.isNotBlank()) {
                getString(R.string.update_release_notes_format, releaseInfo.releaseNotes.take(300))
            } else ""
            text = getString(
                R.string.update_confirm_message_format,
                BuildConfig.VERSION_NAME,
                releaseInfo.versionName,
                notes
            )
            setTextColor(textColor)
            textSize = 12f
            setLineSpacing(resources.getDimension(R.dimen.px6), 1f)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px20, px40, 0)
            layoutParams = lp
        })

        val actionContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px18, px20, px18, px18)
            layoutParams = lp
        }

        listOf("取消" to { dialog.dismiss() }, "下载更新" to {
            dialog.dismiss()
            val urls = cachedReleaseInfo?.allCandidateApkUrls.orEmpty()
            if (urls.isNotEmpty()) startDownloadApk(urls)
        }).forEach { (text, action) ->
            actionContainer.addView(ScaledTextView(requireContext()).apply {
                this.text = text
                setTextColor(textColor)
                textSize = 12f
                setPadding(px16, px14, px16, px14)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
                setBackgroundResource(R.drawable.bg_dialog_button)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(px10, 0, px10, 0)
            })
        }

        root.addView(actionContainer)
        dialog.setContentView(root)
        dialog.show()
        dialog.window?.setLayout(
            resources.getDimensionPixelSize(R.dimen.px800),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun startDownloadApk(apkUrls: List<String>) {
        val px40 = resources.getDimensionPixelSize(R.dimen.px40)
        val px35 = resources.getDimensionPixelSize(R.dimen.px35)
        val px20 = resources.getDimensionPixelSize(R.dimen.px20)
        val px18 = resources.getDimensionPixelSize(R.dimen.px18)
        val px14 = resources.getDimensionPixelSize(R.dimen.px14)
        val textColor = requireContext().resolveThemeColor(R.attr.tvTextPrimary)

        val dialog = AppCompatDialog(requireContext(), R.style.DialogTheme)
        dialog.applyMinWindowAnim() // Min化：对话框弹簧呈现（电视模式零动画）
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.dialog_background)
        }

        val titleView = ScaledTextView(requireContext()).apply {
            text = "正在下载更新"
            setTextColor(textColor)
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px35, px40, px20)
            layoutParams = lp
        }
        root.addView(titleView)

        root.addView(View(requireContext()).apply {
            setBackgroundColor(0x1FFFFFFF)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.px2))
            lp.setMargins(px18, 0, px18, 0)
            layoutParams = lp
        })

        val progressBar = ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.px20))
            lp.setMargins(px40, px20, px40, 0)
            layoutParams = lp
        }
        root.addView(progressBar)

        val progressText = ScaledTextView(requireContext()).apply {
            text = "连接中…"
            setTextColor(textColor)
            textSize = 11f
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px14, px40, 0)
            layoutParams = lp
        }
        root.addView(progressText)

        val cancelButton = ScaledTextView(requireContext()).apply {
            text = "取消"
            setTextColor(textColor)
            textSize = 12f
            setPadding(resources.getDimensionPixelSize(R.dimen.px16), px14, resources.getDimensionPixelSize(R.dimen.px16), px14)
            isClickable = true
            isFocusable = true
            setBackgroundResource(R.drawable.bg_dialog_button)
            setOnClickListener {
                downloadJob?.cancel()
                dialog.dismiss()
                updateCheckState.value = UpdateCheckState.Idle
                updateUpdateEntry()
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px18, px20, px18, px18)
            lp.gravity = Gravity.END
            layoutParams = lp
        }
        root.addView(cancelButton)

        dialog.setContentView(root)
        dialog.show()
        dialog.window?.setLayout(
            resources.getDimensionPixelSize(R.dimen.px800),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        downloadJob = updateScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) {
                    ApkUpdater.downloadApkToCache(requireContext(), apkUrls) { progress ->
                        view?.post {
                            if (!isAdded) return@post
                            when (progress) {
                                is ApkUpdater.Progress.Connecting -> {
                                    progressText.text = "连接中…"
                                    progressBar.isIndeterminate = true
                                }
                                is ApkUpdater.Progress.Downloading -> {
                                    progressBar.isIndeterminate = false
                                    progress.percent?.let { progressBar.progress = it }
                                    progressText.text = progress.hint
                                }
                                is ApkUpdater.Progress.Done -> {}
                                is ApkUpdater.Progress.Retrying -> {
                                    progressText.text = "连接失败，正在重试（${progress.attempt}/${progress.maxAttempts}）…"
                                    progressBar.isIndeterminate = true
                                }
                                is ApkUpdater.Progress.SwitchingChannel -> {
                                    progressText.text = "当前源较慢或受限，切换 ${progress.channelLabel} 备用源…"
                                    progressBar.isIndeterminate = true
                                }
                            }
                        }
                    }
                }
                dialog.dismiss()
                ApkUpdater.installApk(requireContext(), apkFile)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) return@launch
                dialog.dismiss()
                AppLog.e("SettingsFragment", "download apk failed", e)
                val hint = when (e) {
                    is java.net.SocketTimeoutException -> "网络连接超时，请检查网络后重试"
                    is java.net.UnknownHostException -> "网络不可用，请检查网络连接"
                    is java.io.IOException -> "网络异常，请稍后重试"
                    else -> "下载失败，请稍后重试"
                }
                Toast.makeText(requireContext(), hint, Toast.LENGTH_LONG).show()
                updateCheckState.value = UpdateCheckState.Idle
                updateUpdateEntry()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        downloadJob?.cancel()
        updateScope.cancel()
    }

    private fun clearCache() {
        try {
            val context = requireContext()
            PlayerMediaCache.clear(context)
            // 关键：播放缓存被 release 后，VideoPlayerViewModel 缓存的 MediaSource
            // 仍攥着已失效的 SimpleCache 引用，player 上挂的旧源同理。
            // 必须同步失效这两处，否则 2 分钟内重播同一视频会走暖路径 prepare()
            // 旧源，触发 SimpleCache.getContentMetadata checkState 崩溃。
            VideoPlayerViewModel.clearCachedPlayback()
            PlayerInstancePool.clearAttachedSource()
            FileCacheManager.clear()
            runCatching { ImageLoader.clearMemory(context) }
            ImageLoader.clearDiskCache(context)
            deleteDir(context.cacheDir)
            context.externalCacheDir?.let { deleteDir(it) }
            commonSettings[0].info = NumberUtils.formatBytes(getCurrentCacheSize())
            adapter.notifyItemChanged(0)
            Toast.makeText(requireContext(), "缓存已清除", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            AppLog.e("SettingsFragment", "clearCache failed", e)
        }
    }

    private fun showCacheLimitDialog() {
        showChoiceDialog(
            title = commonSettings[1].title,
            currentValue = commonSettings[1].info,
            options = arrayOf("不限制", "200 MB", "500 MB", "1 GB")
        ) { value ->
            updateSetting(commonSettings, 1, value)
            appSettings.putStringAsync(KEY_CACHE_LIMIT, value)
            FileCacheManager.trimToLimit()
            // SimpleCache 创建后上限不可改，必须释放对象让下次播放按新上限重建。
            // 同步失效暖复用快照与挂载源，否则 2 分钟内重播同视频会撞已 release 的 cache。
            PlayerMediaCache.reset(requireContext())
            VideoPlayerViewModel.clearCachedPlayback()
            PlayerInstancePool.clearAttachedSource()
            commonSettings[0].info = NumberUtils.formatBytes(getCurrentCacheSize())
            adapter.notifyItemChanged(0)
        }
    }

    private fun updateCacheSizeAsync() {
        updateScope.launch {
            val size = withContext(Dispatchers.IO) { getCurrentCacheSize() }
            if (!isAdded) return@launch
            commonSettings[0].info = NumberUtils.formatBytes(size)
            if (currentCategory == CATEGORY_COMMON) {
                adapter.notifyItemChanged(0)
            }
        }
    }

    private fun updateCodecSupportAsync() {
        updateScope.launch {
            val text = withContext(Dispatchers.Default) { buildCodecSupportText() }
            if (!isAdded) return@launch
            deviceSettings.getOrNull(DEVICE_POSITION_CODEC)?.info = text
            if (currentCategory == CATEGORY_DEVICE) {
                adapter.notifyItemChanged(DEVICE_POSITION_CODEC)
            }
        }
    }

    private fun getFolderSize(folder: java.io.File): Long {
        var size: Long = 0
        val files = folder.listFiles()
        if (files != null) {
            for (file in files) {
                size += if (file.isDirectory) {
                    getFolderSize(file)
                } else {
                    file.length()
                }
            }
        }
        return size
    }

    private fun deleteDir(folder: java.io.File) {
        val files = folder.listFiles()
        if (files != null) {
            for (file in files) {
                if (file.isDirectory) {
                    deleteDir(file)
                } else {
                    file.delete()
                }
            }
        }
    }

    private fun restoreSavedSettings() {
        applySavedValue(commonSettings, 1, KEY_CACHE_LIMIT)
        val defaultStartPage = appSettings.getCachedInt("defaultStartPage", -1)
        if (defaultStartPage >= 0) {
            commonSettings[2].info = HOME_START_PAGE_OPTIONS
                .getOrNull(defaultStartPage)
                ?: HOME_START_PAGE_OPTIONS.first()
        } else {
            applySavedValue(commonSettings, 2, KEY_DEFAULT_START_PAGE)
        }
        if (commonSettings[2].info !in HOME_START_PAGE_OPTIONS) {
            commonSettings[2].info = HOME_START_PAGE_OPTIONS.first()
        }
        applySavedValue(commonSettings, 3, KEY_IMAGE_QUALITY)
        // 常规分类：直播入口(4) / 风控(5, updateRiskControlStatus) / 详情页(6) / 投币(7) / IPv4(8) / 抖音(9)
        applySavedValue(commonSettings, 4, KEY_LIVE_ENTRY)
        updateRiskControlStatus()
        applySavedValue(commonSettings, 6, KEY_SHOW_VIDEO_DETAIL)
        applySavedValue(commonSettings, 7, KEY_GIVE_COIN_NUMBER)
        applySavedValue(commonSettings, 8, KEY_IPV4_ONLY)
        applySavedValue(commonSettings, 9, KEY_DOUYIN_MODE)

        // 界面分类（P1-4）：主题 / 文字 / 卡片 / 显示模式
        uiSettings[UI_POSITION_THEME].info =
            appSettings.getCachedInt("theme", 1).toThemeName()
        uiSettings[UI_POSITION_APP_ICON].info =
            AppIconManager.currentStyle(requireContext()).displayName
        uiSettings[UI_POSITION_TEXT_SCALE].info = UiTextScale.nameOf(
            appSettings.getCachedString(UiTextScale.KEY_UI_TEXT_SCALE)?.toIntOrNull()
                ?: UiTextScale.DEFAULT_PERCENT
        )
        uiSettings[UI_POSITION_CARD_SIZE].info = UiCardSize.nameOf(
            appSettings.getCachedString(UiCardSize.KEY_UI_CARD_SIZE)?.toIntOrNull() ?: 0
        )
        uiSettings[UI_POSITION_DISPLAY_MODE].info = displayModeName(
            appSettings.getCachedInt(UiDisplayMode.KEY_DISPLAY_MODE, UiDisplayMode.MODE_TV)
        )

        // 青少年模式分类：保护开关 + 观看时长 + 休息时长
        applySavedValue(teenSettings, 0, KEY_MINOR_PROTECTION)
        restoreTeenTimeLimits()

        // 播放分类尾部：CCTV 开关（电视直播合入）+ X5 状态
        applySavedValue(playerSettings, PLAYER_POSITION_CCTV, KEY_CCTV_LIVE_ENTRY)
        playerSettings.getOrNull(PLAYER_POSITION_CHANNEL_SOURCE)?.info = com.btelly.feature.marmot.iptv.IptvSourceRepository.formatSettingSummary(requireContext())
        updateX5Status()

        applySavedValue(playerSettings, 0, KEY_DEFAULT_VIDEO_QUALITY)
        applySavedValue(playerSettings, 1, KEY_DEFAULT_AUDIO_TRACK)
        applySavedValue(playerSettings, 2, KEY_DEFAULT_PLAY_SPEED)
        applySavedValue(playerSettings, 3, KEY_AFTER_PLAY)
        applySavedValue(playerSettings, 4, KEY_PLAY_FINISH_EXIT_PLAYER)
        applySavedValue(playerSettings, 5, KEY_VIDEO_CODEC)
        applySavedValue(playerSettings, 6, KEY_SHOW_SUBTITLE_DEFAULT)
        applySavedValue(playerSettings, 7, KEY_SUBTITLE_TEXT_SIZE)
        applySavedValue(playerSettings, 8, KEY_SHOW_DEBUG)
        applySavedValue(playerSettings, 9, KEY_SHOW_BOTTOM_PROGRESS_BAR)
        applySavedValue(playerSettings, 10, KEY_SHOW_NEXT_PREVIOUS)
        applySavedValue(playerSettings, 11, KEY_RESUME_PLAYBACK)
        applySavedValue(playerSettings, 12, KEY_SPONSOR_BLOCK_ENABLED)
        applySavedValue(playerSettings, 13, KEY_AUDIO_NORMALIZE)
        applySavedValue(playerSettings, 14, KEY_SEAMLESS_QUALITY_SWITCH)
        applySavedValue(playerSettings, 15, com.btelly.feature.player.engine.PlayerEngineKind.KEY_PLAYER_ENGINE)
        run {
            val savedCompatMode = com.btelly.core.common.media.HardwareCompatMode.fromSettingValue(
                appSettings.getCachedString(com.btelly.core.common.media.HardwareCompatMode.KEY_HARDWARE_COMPAT_MODE)
            )
            playerSettings[PLAYER_POSITION_HARDWARE_COMPAT].info =
                com.btelly.core.common.media.DeviceHardwareProfile.formatSettingSummary(savedCompatMode)
        }

        applySavedValue(dmSettings, 0, KEY_DM_SWITCH)
        applySavedValue(dmSettings, 1, KEY_DM_ALPHA)
        applySavedValue(dmSettings, 2, KEY_DM_TEXT_SIZE)
        applySavedValue(dmSettings, 3, KEY_DM_SCREEN_AREA)
        applySavedValue(dmSettings, 4, KEY_DM_SPEED)
        applySavedValue(dmSettings, 5, KEY_DM_TRACK_SPACING)
        applySavedValue(dmSettings, 6, KEY_DM_ALLOW_TOP)
        applySavedValue(dmSettings, 7, KEY_DM_ALLOW_BOTTOM)
        dmSettings[8].info = normalizeDanmakuSmartFilterValue(
            appSettings.getCachedString(KEY_DM_FILTER_WEIGHT) ?: dmSettings[8].info
        )
        applySavedValue(dmSettings, 9, KEY_DM_ALLOW_VIP_COLORFUL_DM)
        applySavedValue(dmSettings, 10, KEY_DM_MERGE_DUPLICATE)
        applySavedValue(dmSettings, 11, KEY_DM_SMART_SHIELD)
        applySavedValue(dmSettings, 12, KEY_SHOW_DM_SWITCH)
        run {
            val compatMode = com.btelly.core.common.media.HardwareCompatMode.fromSettingValue(
                appSettings.getCachedString(com.btelly.core.common.media.HardwareCompatMode.KEY_HARDWARE_COMPAT_MODE)
            )
            val glPref = appSettings.getCachedString(com.btelly.feature.player.danmaku.DanmakuView.KEY_DM_GL_RENDERER)
            dmSettings[13].info =
                com.btelly.core.common.media.DeviceHardwareProfile.formatGlDanmakuSummary(glPref, compatMode)
        }
    }

    private fun applySavedValue(target: MutableList<SettingModel>, index: Int, key: String) {
        appSettings.getCachedString(key)?.let { saved ->
            target.getOrNull(index)?.info = saved
        }
    }

    private fun Int.toThemeName(): String {
        return when (this) {
            1 -> "黑色"
            2 -> "白色"
            3 -> "经典主题"
            4 -> "粉色"
            5 -> "蓝色"
            6 -> "紫色"
            7 -> "红色"
            else -> "黑色"
        }
    }

    private fun showCommonChoiceDialog(
        target: MutableList<SettingModel>,
        position: Int,
        key: String,
        options: Array<String>
    ) {
        showChoiceDialog(target[position].title, target[position].info, options) { value ->
            updateSetting(target, position, value)
            appSettings.putStringAsync(key, value)
            when (key) {
                KEY_DEFAULT_START_PAGE -> {
                    appSettings.putIntAsync("defaultStartPage", HOME_START_PAGE_OPTIONS.indexOf(value).coerceAtLeast(0))
                }
                KEY_IMAGE_QUALITY -> {
                    val qualityLevel = when (value) {
                        "低尺寸" -> 0
                        "高尺寸" -> 2
                        else -> 1
                    }
                    appSettings.putIntAsync("imageQualityLevel", qualityLevel)
                    ImageLoader.invalidateImageQualityCache()
                }
                KEY_THEME -> {
                    appSettings.putIntAsync("theme", value.toLegacyTheme())
                    activity?.recreate()
                }
            }
        }
    }

    private fun String.toLegacyTheme(): Int {
        return when (this) {
            "黑色" -> 1
            "白色" -> 2
            "经典主题" -> 3
            "粉色" -> 4
            "蓝色" -> 5
            "紫色" -> 6
            "红色" -> 7
            "自动" -> if ((resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                1
            } else {
                2
            }
            else -> 1
        }
    }

    private fun showPlayerChoiceDialog(position: Int, key: String, options: Array<String>) {
        showChoiceDialog(playerSettings[position].title, playerSettings[position].info, options) { value ->
            updateSetting(playerSettings, position, value)
            appSettings.putStringAsync(key, value)
        }
    }

    /** UI 文字大小：档位选择 + 底部实时预览，确认后 recreate 让全界面生效。 */
    private fun showUiTextScaleDialog() {
        val dialog = AppCompatDialog(requireContext(), R.style.DialogTheme)
        dialog.applyMinWindowAnim() // Min化：对话框弹簧呈现（电视模式零动画）
        dialog.setContentView(R.layout.dialog_ui_text_scale)
        dialog.setCanceledOnTouchOutside(true)
        dialog.findViewById<View>(R.id.dialog_root)?.setOnClickListener { dialog.dismiss() }

        val titleView = dialog.findViewById<TextView>(R.id.top_title)
        val recyclerView = dialog.findViewById<RecyclerView>(R.id.recyclerView)
        titleView?.text = uiSettings[UI_POSITION_TEXT_SCALE].title

        // 预览文字按选中档位精确渲染：豁免 UI 缩放，由这里全权控制字号
        val preview = dialog.findViewById<TextView>(R.id.preview_text)
        ScaledTextView.exempt(preview)

        val percents = UiTextScale.PERCENTS
        val applyPreview: (Int) -> Unit = { index ->
            preview?.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                resources.getDimension(R.dimen.px32) * percents[index] / 100f
            )
        }

        val savedPercent = appSettings.getCachedString(UiTextScale.KEY_UI_TEXT_SCALE)
            ?.toIntOrNull() ?: UiTextScale.DEFAULT_PERCENT
        val selectedIndex = UiTextScale.indexOf(savedPercent)
        val options = UiTextScale.NAMES.mapIndexed { i, name -> "$name ${percents[i]}%" }

        val choiceAdapter = SettingSelectionDialogAdapter(
            options = options,
            selectedIndex = selectedIndex,
            onFocused = applyPreview
        ) { index ->
            val percent = percents[index]
            updateSetting(uiSettings, UI_POSITION_TEXT_SCALE, options[index])
            appSettings.putStringAsync(UiTextScale.KEY_UI_TEXT_SCALE, percent.toString())
            activity?.recreate()
            dialog.dismiss()
        }

        val dialogLayoutManager = createExtraSpaceLayoutManager(
            resources.getDimensionPixelSize(R.dimen.px100)
        )
        recyclerView?.layoutManager = dialogLayoutManager
        recyclerView?.adapter = choiceAdapter
        // 弹窗列表不需要 itemAnimator：选项是静态的，进出场由弹窗整体动画负责。
        // 开着它会在弹窗入场的同时对每个 item 跑一次 fade，叠加出可见的顿挫
        // （实测隔离测量 32 帧里 10 帧 janky，30%+）。主列表同样已置 null。
        recyclerView?.itemAnimator = null
        if (recyclerView != null && recyclerView.itemDecorationCount == 0) {
            recyclerView.addItemDecoration(
                LinearSpacingItemDecoration(
                    resources.getDimensionPixelSize(R.dimen.px2),
                    includeBottom = true
                )
            )
        }
        applyPreview(selectedIndex)

        dialog.setOnShowListener {
            // 焦点请求延后到入场动画之后：旧实现里它和窗口缩放同时进行，
            // 两个动画叠在一起就是卡顿感的主要来源。
            recyclerView?.postDelayed({ choiceAdapter.requestInitialFocus(recyclerView) }, 200L)
        }
        dialog.show()
        dialog.playMinContentEnter()
    }

    /** 视频卡片大小：选完 recreate，所有视频网格经 adaptiveSpanCount 统一生效。 */
    private fun showCardSizeChoiceDialog() {
        val savedOffset = appSettings.getCachedString(UiCardSize.KEY_UI_CARD_SIZE)
            ?.toIntOrNull() ?: 0
        showChoiceDialog(
            uiSettings[UI_POSITION_CARD_SIZE].title,
            UiCardSize.nameOf(savedOffset),
            UiCardSize.NAMES
        ) { value ->
            val offset = UiCardSize.offsetAt(UiCardSize.NAMES.indexOf(value))
            updateSetting(uiSettings, UI_POSITION_CARD_SIZE, value)
            appSettings.putStringAsync(UiCardSize.KEY_UI_CARD_SIZE, offset.toString())
            activity?.recreate()
        }
    }

    /** 显示模式：电视 / 车机。车机放大自绘卡片文字，选完 recreate 生效。 */
    private fun showDisplayModeDialog() {
        val saved = appSettings.getCachedInt(UiDisplayMode.KEY_DISPLAY_MODE, UiDisplayMode.MODE_TV)
        showChoiceDialog(
            uiSettings[UI_POSITION_DISPLAY_MODE].title,
            displayModeName(saved),
            DISPLAY_MODE_OPTIONS
        ) { value ->
            val mode = if (value == DISPLAY_MODE_OPTIONS[UiDisplayMode.MODE_CAR]) {
                UiDisplayMode.MODE_CAR
            } else {
                UiDisplayMode.MODE_TV
            }
            updateSetting(uiSettings, UI_POSITION_DISPLAY_MODE, value)
            appSettings.putIntAsync(UiDisplayMode.KEY_DISPLAY_MODE, mode)
            activity?.recreate()
        }
    }

    private fun displayModeName(mode: Int): String =
        if (mode == UiDisplayMode.MODE_CAR) DISPLAY_MODE_OPTIONS[UiDisplayMode.MODE_CAR]
        else DISPLAY_MODE_OPTIONS[UiDisplayMode.MODE_TV]

    private fun getCurrentCacheSize(): Long {
        // 统计口径与"缓存限制"一致：只算受该设置管辖的两个目录
        // （JSON 数据缓存 + 播放器媒体缓存）。图片/HTTP 缓存与升级包
        // 不归这个设置管，不计入，避免显示值永远超限。
        val mediaCacheDir = PlayerMediaCache.getCacheDir(requireContext())
        return getFolderSize(FileCacheManager.cacheDir) + getFolderSize(mediaCacheDir)
    }

    private fun showDmChoiceDialog(position: Int, key: String, options: Array<String>) {
        showChoiceDialog(dmSettings[position].title, dmSettings[position].info, options) { value ->
            updateSetting(dmSettings, position, value)
            persistDmSetting(key, value)
        }
    }

    private fun showChoiceDialog(
        title: String,
        currentValue: String,
        options: Array<String>,
        onSelected: (String) -> Unit
    ) {
        val dialog = AppCompatDialog(requireContext(), R.style.DialogTheme)
        // 只关窗口动画；入场动画改为内容视图实现，见 show() 后的 playMinContentEnter()。
        // 窗口级动画会让 SurfaceFlinger 缩放整个 800x615 图层，弱板电视上掉帧明显。
        dialog.applyMinWindowAnim()
        dialog.setContentView(R.layout.dialog_setting_choice)
        dialog.setCanceledOnTouchOutside(true)
        dialog.findViewById<View>(R.id.dialog_root)?.setOnClickListener { dialog.dismissWithMinAnim() }

        val titleView = dialog.findViewById<TextView>(R.id.top_title)
        val recyclerView = dialog.findViewById<RecyclerView>(R.id.recyclerView)
        titleView?.text = title

        val choiceAdapter = SettingSelectionDialogAdapter(
            options = options.toList(),
            selectedIndex = options.indexOf(currentValue).coerceAtLeast(0)
        ) { selectedIndex ->
            options.getOrNull(selectedIndex)?.let(onSelected)
            dialog.dismissWithMinAnim()
        }

        val dialogLayoutManager = createExtraSpaceLayoutManager(
            resources.getDimensionPixelSize(R.dimen.px100)
        )
        recyclerView?.layoutManager = dialogLayoutManager
        recyclerView?.adapter = choiceAdapter
        if (recyclerView != null && recyclerView.itemDecorationCount == 0) {
            recyclerView.addItemDecoration(
                LinearSpacingItemDecoration(
                    resources.getDimensionPixelSize(R.dimen.px2),
                    includeBottom = true
                )
            )
        }

        dialog.setOnShowListener {
            // 焦点请求延后到入场动画之后：旧实现里它和窗口缩放同时进行，
            // 两个动画叠在一起就是卡顿感的主要来源。
            recyclerView?.postDelayed({ choiceAdapter.requestInitialFocus(recyclerView) }, 200L)
        }
        dialog.show()
        dialog.playMinContentEnter()
    }

    private fun showListCategory(settings: MutableList<SettingModel>, animate: Boolean) {
        swapPanels(animate = animate)
        updateSettingsList(settings, animate)
    }

    private fun swapPanels(animate: Boolean) {
        val recyclerView = binding.recyclerViewSetting
        if (recyclerView.visibility == View.VISIBLE) {
            return
        }
        recyclerView.animate().cancel()
        if (!animate) {
            recyclerView.visibility = View.VISIBLE
            recyclerView.alpha = 1f
            recyclerView.translationX = 0f
            return
        }
        val offset = resources.getDimension(R.dimen.px20)
        recyclerView.visibility = View.VISIBLE
        recyclerView.alpha = 0f
        recyclerView.translationX = offset
        recyclerView.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(150L)
            .start()
    }

    private fun updateSettingsList(settings: MutableList<SettingModel>, animate: Boolean) {
        val recyclerView = binding.recyclerViewSetting
        val switchVersion = ++categorySwitchVersion
        recyclerView.animate().cancel()
        if (!animate) {
            adapter.setData(settings)
            recyclerView.alpha = 1f
            recyclerView.translationY = 0f
            recyclerView.scrollToPosition(0)
            return
        }
        val offset = resources.getDimension(R.dimen.px8)
        recyclerView.animate()
            .alpha(0.55f)
            .translationY(offset)
            .setDuration(90L)
            .withEndAction {
                if (switchVersion != categorySwitchVersion) {
                    return@withEndAction
                }
                adapter.setData(settings)
                recyclerView.scrollToPosition(0)
                recyclerView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(140L)
                    .start()
            }
            .start()
    }

    private fun updateSetting(target: MutableList<SettingModel>, position: Int, value: String) {
        target.getOrNull(position)?.info = value
        if (isCurrentCategoryList(target)) {
            adapter.notifyItemChanged(position)
        }
    }

    private fun isCurrentCategoryList(target: MutableList<SettingModel>): Boolean {
        return when (currentCategory) {
            CATEGORY_COMMON -> target === commonSettings
            CATEGORY_PLAY -> target === playerSettings
            CATEGORY_DM -> target === dmSettings
            CATEGORY_TEEN -> target === teenSettings
            CATEGORY_UI -> target === uiSettings
            else -> false
        }
    }

    private fun persistDmSetting(key: String, value: String) {
        val persistedValue = if (key == KEY_DM_FILTER_WEIGHT) {
            normalizeDanmakuSmartFilterValue(value)
        } else {
            value
        }
        appSettings.putStringAsync(key, persistedValue)
    }

    private fun requestInitialCategoryFocus() {
        if (!shouldRequestInitialCategoryFocus) {
            return
        }
        binding.buttonSettingCommon.post {
            if (!isAdded || !shouldRequestInitialCategoryFocus) {
                return@post
            }
            binding.buttonSettingCommon.requestFocus()
            shouldRequestInitialCategoryFocus = false
        }
    }

    private fun toggleSetting(
        target: MutableList<SettingModel>,
        position: Int,
        key: String,
        persist: (String) -> Unit = { appSettings.putStringAsync(key, it) }
    ) {
        val setting = target.getOrNull(position) ?: return
        val newValue = if (setting.info == "开") "关" else "开"
        updateSetting(target, position, newValue)
        persist(newValue)
        Toast.makeText(requireContext(), "${setting.title}：$newValue", Toast.LENGTH_SHORT).show()
    }

    private fun toggleSponsorBlock() {
        val setting = playerSettings.getOrNull(12) ?: return
        val currentValue = setting.info
        val newValue = if (currentValue == "开") "关" else "开"
        updateSetting(playerSettings, 12, newValue)
        appSettings.putStringAsync(KEY_SPONSOR_BLOCK_ENABLED, newValue)

        if (newValue == "关") {
            Toast.makeText(requireContext(), "空降助手：关", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(requireContext(), "空降助手：开，正在测试…", Toast.LENGTH_SHORT).show()
        updateScope.launch {
            val connError = SponsorBlockRepository.testConnection()
            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext
                if (connError != null) {
                    Toast.makeText(requireContext(), connError, Toast.LENGTH_LONG).show()
                    return@withContext
                }
            }
            val fetchResult = SponsorBlockRepository.testFetch()
            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext
                Toast.makeText(requireContext(), fetchResult, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun getRiskControlStatus(): String {
        val now = System.currentTimeMillis()
        val tokenCookie = cookieManager.getCookie("x-bili-gaia-vtoken")
        val tokenOk = tokenCookie != null && tokenCookie.expiresAt > now
        val voucherOk = !appSettings.getCachedString(KEY_GAIA_VGATE_V_VOUCHER).isNullOrBlank()
        return when {
            tokenOk -> "已通过"
            voucherOk -> "待验证"
            else -> "无"
        }
    }

    private fun updateRiskControlStatus() {
        val status = getRiskControlStatus()
        commonSettings.getOrNull(COMMON_POSITION_RISK_CONTROL)?.info = status
        if (currentCategory == CATEGORY_COMMON) {
            adapter.notifyItemChanged(COMMON_POSITION_RISK_CONTROL)
        }
    }

    private fun onGaiaVgateResult(gaiaVtoken: String) {
        val expiresAt = System.currentTimeMillis() + 12 * 60 * 60 * 1000L
        cookieManager.saveCookies(
            listOf(
                "x-bili-gaia-vtoken=$gaiaVtoken; domain=bilibili.com; path=/; secure; expires=$expiresAt"
            )
        )
        appSettings.putStringAsync(KEY_GAIA_VGATE_V_VOUCHER, null)
        appSettings.putStringAsync(KEY_GAIA_VGATE_V_VOUCHER_SAVED_AT_MS, null)
        updateRiskControlStatus()
        Toast.makeText(requireContext(), "验证成功", Toast.LENGTH_SHORT).show()
    }

    private fun showRiskControlDialog() {
        val now = System.currentTimeMillis()
        val tokenCookie = cookieManager.getCookie("x-bili-gaia-vtoken")
        val tokenOk = tokenCookie != null && tokenCookie.expiresAt > now
        val expiresAt = tokenCookie?.expiresAt ?: -1L

        val vVoucher = appSettings.getCachedString(KEY_GAIA_VGATE_V_VOUCHER).orEmpty().trim()
        val hasVoucher = vVoucher.isNotBlank()
        val savedAt = appSettings.getCachedString(KEY_GAIA_VGATE_V_VOUCHER_SAVED_AT_MS)?.toLongOrNull() ?: -1L

        val msg = buildString {
            append("当账号被B站风控时，播放视频会触发人机验证。")
            append("\n\n")
            append("验证状态：")
            append(if (tokenOk) "已通过" else "未验证")
            if (tokenOk && expiresAt > 0L) {
                append("\n")
                append("到期时间：").append(DateFormat.format("yyyy-MM-dd HH:mm", expiresAt))
            }
            append("\n\n")
            append("验证凭证：")
            append(if (hasVoucher) "已保存" else "暂无")
            if (hasVoucher && savedAt > 0L) {
                append("\n")
                append("保存时间：").append(DateFormat.format("yyyy-MM-dd HH:mm", savedAt))
            }
            append("\n\n")
            append("提示：点赞/投币/三连等操作被拦截时，需到B站官方App或网页端完成验证。")
        }

        val px40 = resources.getDimensionPixelSize(R.dimen.px40)
        val px35 = resources.getDimensionPixelSize(R.dimen.px35)
        val px20 = resources.getDimensionPixelSize(R.dimen.px20)
        val px18 = resources.getDimensionPixelSize(R.dimen.px18)
        val px16 = resources.getDimensionPixelSize(R.dimen.px16)
        val px14 = resources.getDimensionPixelSize(R.dimen.px14)
        val px10 = resources.getDimensionPixelSize(R.dimen.px10)
        val textColor = requireContext().resolveThemeColor(R.attr.tvTextPrimary)

        val dialog = AppCompatDialog(requireContext(), R.style.DialogTheme)
        dialog.applyMinWindowAnim() // Min化：对话框弹簧呈现（电视模式零动画）
        dialog.setCanceledOnTouchOutside(true)

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.dialog_background)
            isClickable = true
            isFocusable = false
            isFocusableInTouchMode = false
            setOnClickListener { dialog.dismiss() }
        }

        root.addView(ScaledTextView(requireContext()).apply {
            text = "风控验证"
            setTextColor(textColor)
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px35, px40, px20)
            layoutParams = lp
        })

        root.addView(View(requireContext()).apply {
            setBackgroundColor(0x1FFFFFFF)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.px2))
            lp.setMargins(px18, 0, px18, 0)
            layoutParams = lp
        })

        root.addView(ScaledTextView(requireContext()).apply {
            text = msg
            setTextColor(textColor)
            textSize = 12f
            setLineSpacing(resources.getDimension(R.dimen.px6), 1f)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px20, px40, 0)
            layoutParams = lp
        })

        val actionContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px18, px20, px18, px18)
            layoutParams = lp
        }

        val actions = listOf("关闭", "编辑凭证", if (hasVoucher) "开始验证" else "填写凭证")

        actions.forEachIndexed { index, actionText ->
            actionContainer.addView(ScaledTextView(requireContext()).apply {
                text = actionText
                setTextColor(textColor)
                textSize = 12f
                setPadding(px16, px14, px16, px14)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    dialog.dismiss()
                    when (index) {
                        1 -> showGaiaVgateVoucherDialog()
                        2 -> {
                            if (hasVoucher) {
                                gaiaVgateLauncher.launch(
                                    Intent(requireContext(), GaiaVgateActivity::class.java)
                                        .putExtra(GaiaVgateActivity.EXTRA_V_VOUCHER, vVoucher)
                                )
                            } else {
                                showGaiaVgateVoucherDialog()
                            }
                        }
                    }
                }
                setBackgroundResource(R.drawable.bg_dialog_button)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(px10, 0, px10, 0)
            })
        }

        root.addView(actionContainer)
        dialog.setContentView(root)
        dialog.show()
        actionContainer.getChildAt(0)?.requestFocus()
    }

    private fun showGaiaVgateVoucherDialog() {
        val initial = appSettings.getCachedString(KEY_GAIA_VGATE_V_VOUCHER).orEmpty()

        val px40 = resources.getDimensionPixelSize(R.dimen.px40)
        val px35 = resources.getDimensionPixelSize(R.dimen.px35)
        val px20 = resources.getDimensionPixelSize(R.dimen.px20)
        val px18 = resources.getDimensionPixelSize(R.dimen.px18)
        val px16 = resources.getDimensionPixelSize(R.dimen.px16)
        val px14 = resources.getDimensionPixelSize(R.dimen.px14)
        val px10 = resources.getDimensionPixelSize(R.dimen.px10)
        val textColor = requireContext().resolveThemeColor(R.attr.tvTextPrimary)

        val dialog = AppCompatDialog(requireContext(), R.style.DialogTheme)
        dialog.applyMinWindowAnim() // Min化：对话框弹簧呈现（电视模式零动画）
        dialog.setCanceledOnTouchOutside(true)

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.dialog_background)
        }

        root.addView(ScaledTextView(requireContext()).apply {
            text = "编辑验证凭证"
            setTextColor(textColor)
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px40, px35, px40, px20)
            layoutParams = lp
        })

        root.addView(View(requireContext()).apply {
            setBackgroundColor(0x1FFFFFFF)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.px2))
            lp.setMargins(px18, 0, px18, 0)
            layoutParams = lp
        })

        val editTextId = View.generateViewId()
        val firstActionId = View.generateViewId()
        val editText = EditText(requireContext()).apply {
            id = editTextId
            hint = "请粘贴验证凭证"
            inputType = EditorInfo.TYPE_CLASS_TEXT
            setText(initial)
            setTextColor(textColor)
            setHintTextColor(0x80FFFFFF.toInt())
            setPadding(px16, px16, px16, px16)
            setBackgroundResource(R.drawable.bg_search_input)
            nextFocusDownId = firstActionId
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.px150))
            lp.setMargins(px40, px20, px40, 0)
            layoutParams = lp
        }
        root.addView(editText)

        val actionContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(px18, px20, px18, px18)
            layoutParams = lp
        }

        fun clearVoucher() {
            appSettings.putStringAsync(KEY_GAIA_VGATE_V_VOUCHER, null)
            appSettings.putStringAsync(KEY_GAIA_VGATE_V_VOUCHER_SAVED_AT_MS, null)
            updateRiskControlStatus()
            Toast.makeText(requireContext(), "凭证已清除", Toast.LENGTH_SHORT).show()
        }

        fun saveVoucher() {
            val v = editText.text?.toString()?.trim().orEmpty()
            if (v.isNotBlank()) {
                appSettings.putStringAsync(KEY_GAIA_VGATE_V_VOUCHER, v)
                appSettings.putStringAsync(KEY_GAIA_VGATE_V_VOUCHER_SAVED_AT_MS, System.currentTimeMillis().toString())
                updateRiskControlStatus()
                Toast.makeText(requireContext(), "凭证已保存", Toast.LENGTH_SHORT).show()
            } else {
                clearVoucher()
            }
            dialog.dismiss()
        }

        listOf("清除" to { clearVoucher(); dialog.dismiss() },
               "取消" to { dialog.dismiss() },
               "保存" to { saveVoucher() }).forEachIndexed { index, (text, action) ->
            actionContainer.addView(ScaledTextView(requireContext()).apply {
                this.text = text
                setTextColor(textColor)
                textSize = 12f
                setPadding(px16, px14, px16, px14)
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
                setBackgroundResource(R.drawable.bg_dialog_button)
                if (index == 0) {
                    id = firstActionId
                    nextFocusUpId = editTextId
                }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(px10, 0, px10, 0)
            })
        }

        editText.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && event.action == KeyEvent.ACTION_DOWN) {
                actionContainer.getChildAt(0)?.requestFocus()
                true
            } else {
                false
            }
        }

        root.addView(actionContainer)
        dialog.setContentView(root)
        dialog.setOnShowListener { editText.requestFocus() }
        dialog.show()
    }


    private fun buildCodecSupportText(): String {
        return VideoCodecSupport.buildSupportSummary(
            VideoCodecSupport.getHardwareSupportedCodecs()
        )
    }

    private fun createExtraSpaceLayoutManager(extraLayoutSpacePx: Int): LinearLayoutManager {
        return object : LinearLayoutManager(requireContext()) {
            override fun calculateExtraLayoutSpace(
                state: RecyclerView.State,
                extraLayoutSpace: IntArray
            ) {
                extraLayoutSpace[0] = extraLayoutSpacePx
                extraLayoutSpace[1] = extraLayoutSpacePx
            }

            // 列表首尾按上/下键时焦点留在原地，不回退到全局搜索甩到列表外
            override fun onInterceptFocusSearch(focused: View, direction: Int): View? {
                val position = itemLayoutPosition(focused)
                if (position != RecyclerView.NO_POSITION) {
                    if (direction == View.FOCUS_UP && position == 0) {
                        return focused
                    }
                    if (direction == View.FOCUS_DOWN && position == itemCount - 1) {
                        return focused
                    }
                }
                return super.onInterceptFocusSearch(focused, direction)
            }

            /** 焦点可能在 item 内部的 click_view 上，向上找到 RecyclerView 的直接 child 再取位置。 */
            private fun itemLayoutPosition(focused: View): Int {
                var target: View = focused
                var parent = target.parent
                while (parent is ViewGroup && parent !is RecyclerView) {
                    target = parent
                    parent = target.parent
                }
                if (parent !is RecyclerView) {
                    return RecyclerView.NO_POSITION
                }
                return getPosition(target)
            }
        }
    }

}
