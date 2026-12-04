package com.btelly.feature.live

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.btelly.R
import com.btelly.databinding.FragmentLiveBaseListBinding
import com.btelly.model.live.LiveListWrapper
import com.btelly.model.live.LiveRecommendSection
import com.btelly.ui.activity.LivePlayerActivity
import com.btelly.core.ui.base.BaseFragment
import com.btelly.core.ui.base.adaptiveSpanCount
import com.btelly.ui.fragment.main.MainNavigationViewModel
import com.btelly.core.common.content.ContentFilter
import com.btelly.core.ui.focus.SpatialFocusNavigator
import com.btelly.core.ui.focus.TabContentFocusHelper
import com.btelly.core.ui.refresh.SwipeRefreshHelper
import com.btelly.core.common.ext.toast
import com.btelly.core.common.log.AppLog
import com.btelly.core.common.log.PagePerfLogger
import com.btelly.core.ui.render.FirstScreenRenderer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class LiveRecommendFragment : BaseFragment<FragmentLiveBaseListBinding>(), LiveTabPage {
    companion object {
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
        private const val INITIAL_SECTION_BATCH_SIZE = 5
        // 服务端下发的关注模块标题(xlive index/getList 的 module_info.title)
        private const val FOLLOW_SECTION_TITLE = LiveRecommendAdapter.FOLLOW_SECTION_TITLE

        fun newInstance(): LiveRecommendFragment = LiveRecommendFragment()
    }

    private val viewModel: LiveRecommendViewModel by viewModel()
    private val mainNavigationViewModel: MainNavigationViewModel by activityViewModels()
    private lateinit var adapter: LiveRecommendAdapter
    private var swipeRefreshLayout: androidx.swiperefreshlayout.widget.SwipeRefreshLayout? = null
    private var capturedRoomId: Long? = null
    private var hasLoadedData = false
    private var currentOpenStartMs = 0L

    override fun getViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentLiveBaseListBinding {
        return FragmentLiveBaseListBinding.inflate(inflater, container ?: android.widget.FrameLayout(inflater.context))
    }

    override fun initView() {
        adapter = LiveRecommendAdapter(
            onRoomClick = ::onRoomClick,
            onTopEdgeUp = ::focusTopTab,
            onLeftEdge = ::focusLeftNav,
            onSectionTitleClick = ::onSectionTitleClick
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
        binding.recyclerView.itemAnimator = null
        swipeRefreshLayout = SwipeRefreshHelper.wrapRecyclerView(binding.recyclerView) {
            onExplicitRefresh()
        }
        binding.recyclerView.setHasFixedSize(true)
    }

    override fun initData() {
        currentOpenStartMs = PagePerfLogger.now()
        PagePerfLogger.markNow("LiveRecommend", "initData_start")
        AppLog.d("LivePerf", "LiveRecommendFragment.initData: 触发加载最新推荐")
        viewModel.loadData(forceRefresh = true)
    }

    override fun initObserver() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.recommendData.collect { data ->
                    swipeRefreshLayout?.isRefreshing = false
                    if (data == null) {
                        PagePerfLogger.markNow(
                            "LiveRecommend",
                            "skip_empty_initial",
                            "hasContent=${adapter.itemCount > 0}"
                        )
                        return@collect
                    }
                    val t0 = System.currentTimeMillis()
                    val collectStartMs = PagePerfLogger.now()
                    PagePerfLogger.mark(
                        "LiveRecommend",
                        "data_collected",
                        currentOpenStartMs,
                        "data=true"
                    )
                    AppLog.d("LivePerf", "LiveRecommendFragment: 推荐数据到达UI, data=true")
                    val sections = buildSections(data)
                    if (sections.isEmpty()) return@collect
                    hasLoadedData = true
                    PagePerfLogger.mark(
                        "LiveRecommend",
                        "build_sections_end",
                        collectStartMs,
                        "sections=${sections.size}"
                    )
                    AppLog.d("LivePerf", "LiveRecommendFragment: buildSections完成, section数=${sections.size}, 耗时=${System.currentTimeMillis() - t0}ms")

                    applySections(sections)
                    AppLog.d("LivePerf", "LiveRecommendFragment: setData完成, 耗时=${System.currentTimeMillis() - t0}ms")
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.error.collectLatest { error ->
                    if (!error.isNullOrBlank()) {
                        requireContext().toast(error)
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainNavigationViewModel.events.collectLatest { event ->
                    if (isHidden || !isVisible) {
                        return@collectLatest
                    }
                    if (event is MainNavigationViewModel.Event.SecondaryTabReselected &&
                        event.host == MainNavigationViewModel.SecondaryTabHost.LIVE &&
                        event.position == 0 &&
                        !viewModel.loading.value
                    ) {
                        onExplicitRefresh()
                    }
                }
            }
        }
    }

    override fun scrollToTop() {
        binding.recyclerView.smoothScrollToPosition(0)
    }

    override fun focusPrimaryContent(): Boolean {
        if (!isAdded || view == null || adapter.itemCount == 0) {
            return false
        }
        val result = TabContentFocusHelper.requestRecyclerPrimaryFocus(
            recyclerView = binding.recyclerView,
            itemCount = adapter.itemCount,
            focusRequester = { holder ->
                (holder as? LiveRecommendAdapter.ViewHolder)?.requestPrimaryFocus() == true
            }
        )
        return result.resolved
    }

    override fun focusPrimaryContent(anchorView: View?, preferSpatialEntry: Boolean): Boolean {
        if (preferSpatialEntry) {
            val handled = SpatialFocusNavigator.requestBestDescendant(
                anchorView = anchorView,
                root = binding.recyclerView,
                direction = View.FOCUS_RIGHT,
                fallback = null
            )
            if (handled) {
                return true
            }
        }
        return focusPrimaryContent()
    }

    override fun onReselected() {
        scrollToTop()
    }

    override fun onExplicitRefresh() {
        currentOpenStartMs = PagePerfLogger.now()
        PagePerfLogger.markNow("LiveRecommend", "refresh_start", "hasContent=${adapter.itemCount > 0}")
        capturedRoomId = null
        swipeRefreshLayout?.isRefreshing = true
        viewModel.loadData(forceRefresh = true)
    }

    override fun onTabSelected() {
        if (!isAdded || view == null || viewModel.loading.value) {
            return
        }
        if (adapter.itemCount == 0 || viewModel.shouldRefresh(CACHE_TTL_MS)) {
            currentOpenStartMs = PagePerfLogger.now()
            PagePerfLogger.markNow("LiveRecommend", "tab_selected_refresh", "hasContent=${adapter.itemCount > 0}")
            viewModel.loadData()
        } else {
            currentOpenStartMs = PagePerfLogger.now()
            PagePerfLogger.markNow("LiveRecommend", "tab_selected_cached", "sections=${adapter.itemCount}")
            logLiveRecommendFirstDraw(adapter.itemCount)
        }
    }

    private fun logLiveRecommendFirstDraw(itemCount: Int) {
        val startMs = currentOpenStartMs
        if (startMs <= 0L || itemCount <= 0) return
        FirstScreenRenderer.logFirstFrame(
            recyclerView = binding.recyclerView,
            page = "LiveRecommend",
            event = "first_sections_draw",
            startMs = startMs,
            itemCount = itemCount,
            source = "cache"
        )
        currentOpenStartMs = 0L
    }

    private fun applySections(sections: List<LiveRecommendSection>) {
        val applyStartMs = PagePerfLogger.now()
        // 估算列数须与 LiveRecommendAdapter.ViewHolder 中 lane 的 adaptiveSpanCount() 一致
        val laneHeight = FirstScreenRenderer.estimateVideoCardHeight(
            binding.recyclerView,
            spanCount = resources.adaptiveSpanCount()
        ) +
            resources.getDimensionPixelSize(R.dimen.px70)
        FirstScreenRenderer.render(
            recyclerView = binding.recyclerView,
            page = "LiveRecommend",
            items = sections,
            startMs = currentOpenStartMs,
            source = "first_screen",
            event = "first_sections_draw",
            spanCount = 1,
            itemHeightPx = laneHeight,
            minRows = 2,
            extraBufferRows = 1,
            maxRows = INITIAL_SECTION_BATCH_SIZE,
            setItems = { firstBatch, onCommitted ->
                adapter.setData(firstBatch, onCommitted)
            },
            appendItems = { remaining ->
                adapter.addData(remaining)
            },
            onFirstBatchCommitted = {
                PagePerfLogger.mark(
                    "LiveRecommend",
                    "adapter_apply",
                    applyStartMs,
                    "sections=${adapter.itemCount}"
                )
                currentOpenStartMs = 0L
            }
        )
    }

    private fun onRoomClick(room: com.btelly.model.live.LiveRoomItem) {
        LivePlayerActivity.start(requireContext(), room.roomId)
    }

    /** 「我的关注」分区标题 OK 键：打开关注主播列表页（正在直播/未开播分组）。 */
    private fun openFollowPage() {
        (activity as? com.btelly.ui.activity.MainActivity)
            ?.openInHostContainer(FollowLiveListFragment.newInstance())
            ?: requireContext().toast("页面打开失败")
    }

    /**
     * 分区标题 OK 键：「我的关注」走关注主播列表页；其余分区解析 module_info.link
     * （area-tags?parentAreaId=X&areaId=Y 或 /all）打开该分区的全量房间列表。
     */
    private fun onSectionTitleClick(section: LiveRecommendSection) {
        if (section.title.contains(FOLLOW_SECTION_TITLE)) {
            openFollowPage()
            return
        }
        val host = activity as? com.btelly.ui.activity.MainActivity
        if (host == null) {
            requireContext().toast("页面打开失败")
            return
        }
        val parentAreaId = Regex("parentAreaId=(\\d+)").find(section.link)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val areaId = Regex("areaId=(\\d+)").find(section.link)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        host.openInHostContainer(
            LiveListFragment.newAreaInstance(areaId, parentAreaId, section.title)
        )
    }

    private fun focusTopTab(): Boolean {
        return (parentFragment as? LiveFragment)?.focusCurrentTab() == true
    }

    private fun focusLeftNav(): Boolean {
        return (activity as? com.btelly.ui.activity.MainActivity)?.focusLeftFunctionArea() == true
    }

    override fun onPause() {
        captureFocus()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        restoreFocus()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            restoreFocus()
        }
    }

    override fun onDestroyView() {
        capturedRoomId = null
        super.onDestroyView()
    }

    private fun captureFocus() {
        val focused = activity?.currentFocus ?: return
        capturedRoomId = findFocusedRoomId(focused)
    }

    private fun findFocusedRoomId(focused: View): Long? {
        var view: View? = focused
        while (view != null) {
            val parent = view.parent
            if (parent is RecyclerView) {
                val holder = parent.findContainingViewHolder(view)
                if (holder != null && parent.adapter is LiveRoomAdapter) {
                    val position = holder.bindingAdapterPosition
                    if (position != RecyclerView.NO_POSITION) {
                        return (parent.adapter as LiveRoomAdapter)
                            .currentList.getOrNull(position)?.roomId
                    }
                }
            }
            view = parent as? View
        }
        return null
    }

    private fun restoreFocus() {
        val roomId = capturedRoomId ?: return
        capturedRoomId = null
        if (!isAdded || view == null) return

        val sections = adapter.currentList
        for ((sectionIndex, section) in sections.withIndex()) {
            val roomIndex = section.rooms.indexOfFirst { it.roomId == roomId }
            if (roomIndex >= 0) {
                binding.recyclerView.post {
                    scrollToSectionAndFocusRoom(sectionIndex, roomIndex)
                }
                return
            }
        }
    }

    private fun scrollToSectionAndFocusRoom(sectionIndex: Int, roomIndex: Int) {
        if (!isAdded || view == null) return
        val sectionHolder = binding.recyclerView.findViewHolderForAdapterPosition(sectionIndex)
        if (sectionHolder is LiveRecommendAdapter.ViewHolder) {
            sectionHolder.focusRoomAt(roomIndex)
            return
        }
        binding.recyclerView.scrollToPosition(sectionIndex)
        binding.recyclerView.post {
            if (!isAdded || view == null) return@post
            val holder = binding.recyclerView.findViewHolderForAdapterPosition(sectionIndex)
            if (holder is LiveRecommendAdapter.ViewHolder) {
                holder.focusRoomAt(roomIndex)
            }
        }
    }

    private fun buildSections(data: LiveListWrapper?): List<LiveRecommendSection> {
        if (data == null) {
            return emptyList()
        }

        val sections = mutableListOf<LiveRecommendSection>()
        val moduleSections = data.roomList.orEmpty()
            .mapNotNull { wrapper ->
                val title = wrapper.moduleInfo?.title.orEmpty()
                val isFollow = title.contains(FOLLOW_SECTION_TITLE)
                val rawRooms = wrapper.list.orEmpty()
                // 「我的关注」为用户主动关注的主播，不经过青少年/泛关键词过滤，与「我的关注」详情页保持一致
                val rooms = if (isFollow) rawRooms else ContentFilter.filterLiveRooms(requireContext(), rawRooms)
                if (rooms.isEmpty() && !isFollow) {
                    null
                } else {
                    LiveRecommendSection(
                        title = title,
                        rooms = rooms,
                        link = wrapper.moduleInfo?.link.orEmpty().ifBlank { if (isFollow) "follow" else "" }
                    )
                }
            }
        // 我的关注模块提到最顶,其余模块保持接口原始顺序
        sections += moduleSections.filter { it.title.contains(FOLLOW_SECTION_TITLE) }
        val hotRooms = ContentFilter.filterLiveRooms(requireContext(), data.recommendRoomList.orEmpty())
        if (hotRooms.isNotEmpty()) {
            sections += LiveRecommendSection(
                title = getString(R.string.hot_live),
                rooms = hotRooms,
                // 热门直播即「推荐直播」模块，全量页走 /all（parentAreaId=0&areaId=0）
                link = "https://live.bilibili.com/all"
            )
        }
        sections += moduleSections.filter { !it.title.contains(FOLLOW_SECTION_TITLE) }
        return sections
    }

}
